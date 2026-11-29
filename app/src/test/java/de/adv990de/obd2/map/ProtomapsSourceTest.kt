package de.adv990de.obd2.map

import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.net.InetSocketAddress
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

class ProtomapsSourceTest {

    private lateinit var server: HttpServer
    private var body = "[]"
    private var status = 200
    private val hits = AtomicInteger(0)
    private var clock = 1_000_000L
    private var lastUserAgent: String? = null

    @Before fun setUp() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.executor = Executors.newFixedThreadPool(2)
        server.createContext("/builds.json") { ex ->
            hits.incrementAndGet()
            lastUserAgent = ex.requestHeaders.getFirst("User-Agent")
            val bytes = body.toByteArray()
            ex.sendResponseHeaders(status, if (status == 200) bytes.size.toLong() else -1)
            if (status == 200) ex.responseBody.write(bytes)
            ex.close()
        }
        server.start()
    }

    @After fun tearDown() {
        server.stop(0)
        (server.executor as java.util.concurrent.ExecutorService).shutdownNow()
    }

    private fun source() = ProtomapsSource("OBDDashboard/9.9", "http://127.0.0.1:${server.address.port}/builds.json", "https://example.test/", now = { clock })

    private fun builds(vararg pairs: Pair<String, String>) =
        pairs.joinToString(prefix = "[", postfix = "]") { (k, v) -> """{"key":"$k","size":1,"uploaded":"x","version":"$v"}""" }

    @Test
    fun `the newest compatible build wins and its url is the base plus the key`() {
        body = builds("20261127.pmtiles" to "4.15.2", "20261129.pmtiles" to "4.15.2", "20261128.pmtiles" to "4.15.2")
        val r = runBlocking { source().latest() } as ProtomapsBuild.Found
        assertEquals("20261129.pmtiles", r.key)
        assertEquals("https://example.test/20261129.pmtiles", r.url)
        assertEquals("4.15.2", r.version)
        assertEquals("OBDDashboard/9.9", lastUserAgent)
    }

    @Test
    fun `a newer build with another schema is skipped for the newest one with ours`() {
        body = builds("20261128.pmtiles" to "4.15.2", "20261129.pmtiles" to "5.0.0")
        assertEquals("20261128.pmtiles", (runBlocking { source().latest() } as ProtomapsBuild.Found).key)
    }

    @Test
    fun `without a compatible build there is none`() {
        body = builds("20261128.pmtiles" to "5.0.0", "20261129.pmtiles" to "3.9.9")
        assertEquals(ProtomapsBuild.Incompatible, runBlocking { source().latest() })
    }

    @Test
    fun `entries with a strange key are ignored`() {
        body = builds("../evil.pmtiles" to "4.1.0", "latest" to "4.1.0", "20261001.pmtiles" to "4.1.0")
        assertEquals("20261001.pmtiles", (runBlocking { source().latest() } as ProtomapsBuild.Found).key)
    }

    @Test
    fun `an error or rubbish is unreachable and is not remembered`() {
        status = 500
        val s = source()
        assertEquals(ProtomapsBuild.Unreachable, runBlocking { s.latest() })
        status = 200
        body = "not json"
        assertEquals(ProtomapsBuild.Unreachable, runBlocking { s.latest() })
        body = "[]"
        assertEquals(ProtomapsBuild.Unreachable, runBlocking { s.latest() })
        body = "[".repeat(50_000)
        assertEquals(ProtomapsBuild.Unreachable, runBlocking { s.latest() })
        body = builds("20261129.pmtiles" to "4.15.2")
        assertTrue(runBlocking { s.latest() } is ProtomapsBuild.Found)
        assertEquals(5, hits.get())
    }

    @Test
    fun `a build is remembered for a day`() {
        body = builds("20261129.pmtiles" to "4.15.2")
        val s = source()
        runBlocking { s.latest() }
        clock += 23L * 60 * 60 * 1000
        body = builds("20261130.pmtiles" to "4.15.2")
        assertEquals("20261129.pmtiles", (runBlocking { s.latest() } as ProtomapsBuild.Found).key)
        assertEquals(1, hits.get())
        clock += 2L * 60 * 60 * 1000
        assertEquals("20261130.pmtiles", (runBlocking { s.latest() } as ProtomapsBuild.Found).key)
        assertEquals(2, hits.get())
    }

    @Test
    fun `an unreachable server is unreachable`() {
        val s = source()
        server.stop(0)
        assertEquals(ProtomapsBuild.Unreachable, runBlocking { s.latest() })
    }
}
