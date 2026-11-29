package de.adv990de.obd2.map

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

class HttpRangeSourceTest {

    private lateinit var server: HttpServer
    private val data = ByteArray(10_000) { (it * 31 % 251).toByte() }
    private val requests = AtomicInteger(0)
    private val seenHeaders = CopyOnWriteArrayList<Map<String, String>>()
    private var handler: (HttpExchange, Int) -> Unit = { ex, _ -> serveRange(ex) }
    private val sleeps = CopyOnWriteArrayList<Long>()

    @Before fun setUp() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.executor = Executors.newFixedThreadPool(4)
        server.createContext("/planet.pmtiles") { ex ->
            val n = requests.incrementAndGet()
            seenHeaders += ex.requestHeaders.entries.associate { it.key.lowercase() to it.value.joinToString(",") }
            try { handler(ex, n) } finally { ex.close() }
        }
        server.start()
    }

    @After fun tearDown() {
        server.stop(0)
        (server.executor as java.util.concurrent.ExecutorService).shutdownNow()
    }

    private val url get() = "http://127.0.0.1:${server.address.port}/planet.pmtiles"

    private fun source(delays: List<Long> = listOf(1_000, 4_000, 16_000)) =
        HttpRangeSource(url, "OBDDashboard/9.9", retryDelaysMs = delays, sleep = { sleeps += it }, readTimeoutMs = 3_000)

    private fun range(ex: HttpExchange): Pair<Int, Int> {
        val m = Regex("bytes=(\\d+)-(\\d+)").matchEntire(ex.requestHeaders.getFirst("Range") ?: "")!!
        return m.groupValues[1].toInt() to m.groupValues[2].toInt()
    }

    private fun serveRange(ex: HttpExchange, shift: Int = 0, truncate: Int = 0) {
        val (from, to) = range(ex)
        val body = data.copyOfRange(from, to + 1)
        ex.responseHeaders.add("Content-Range", "bytes ${from + shift}-${to + shift}/${data.size}")
        ex.sendResponseHeaders(206, body.size.toLong())
        ex.responseBody.write(body, 0, body.size - truncate)
    }

    @Test
    fun `it reads exactly the requested range with an honest user agent`() {
        val bytes = runBlocking { source().read(1234, 500) }
        assertArrayEquals(data.copyOfRange(1234, 1734), bytes)
        val h = seenHeaders.single()
        assertEquals("bytes=1234-1733", h["range"])
        assertEquals("OBDDashboard/9.9", h["user-agent"])
        assertEquals("identity", h["accept-encoding"])
        assertEquals(1, requests.get())
    }

    @Test
    fun `a length of zero needs no request`() {
        assertEquals(0, runBlocking { source().read(10, 0) }!!.size)
        assertEquals(0, requests.get())
    }

    @Test
    fun `a server that ignores Range is refused at once and without retries`() {
        handler = { ex, _ ->
            ex.sendResponseHeaders(200, data.size.toLong())
            ex.responseBody.write(data)
        }
        assertNull(runBlocking { source().read(0, 100) })
        assertEquals(1, requests.get())
        assertTrue(sleeps.isEmpty())
    }

    @Test
    fun `a short body is retried and the second try can succeed`() {
        handler = { ex, n -> if (n == 1) serveRange(ex, truncate = 50) else serveRange(ex) }
        assertArrayEquals(data.copyOfRange(0, 200), runBlocking { source().read(0, 200) })
        assertEquals(2, requests.get())
        assertEquals(listOf(1_000L), sleeps.toList())
    }

    @Test
    fun `a wrong start in Content-Range is a failure that is retried`() {
        handler = { ex, n -> if (n == 1) serveRange(ex, shift = 7) else serveRange(ex) }
        assertArrayEquals(data.copyOfRange(100, 150), runBlocking { source().read(100, 50) })
        assertEquals(2, requests.get())
    }

    @Test
    fun `a server error is retried with growing waits and then given up`() {
        handler = { ex, _ -> ex.sendResponseHeaders(500, -1) }
        assertNull(runBlocking { source().read(0, 10) })
        assertEquals(4, requests.get()) // der erste Versuch und drei Wiederholungen
        assertEquals(listOf(1_000L, 4_000L, 16_000L), sleeps.toList())
    }

    @Test
    fun `Retry-After is respected up to a minute and a longer wish gives up`() {
        handler = { ex, n ->
            if (n == 1) { ex.responseHeaders.add("Retry-After", "2"); ex.sendResponseHeaders(429, -1) } else serveRange(ex)
        }
        assertArrayEquals(data.copyOfRange(0, 20), runBlocking { source().read(0, 20) })
        assertEquals(listOf(2_000L), sleeps.toList())

        requests.set(0)
        sleeps.clear()
        handler = { ex, _ -> ex.responseHeaders.add("Retry-After", "120"); ex.sendResponseHeaders(503, -1) }
        assertNull(runBlocking { source().read(0, 20) })
        assertEquals(1, requests.get())
        assertTrue(sleeps.isEmpty())
    }

    @Test
    fun `a range outside the file or a client error is final`() {
        handler = { ex, _ -> ex.sendResponseHeaders(416, -1) }
        assertNull(runBlocking { source().read(99_999, 10) })
        assertEquals(1, requests.get())
        requests.set(0)
        handler = { ex, _ -> ex.sendResponseHeaders(403, -1) }
        assertNull(runBlocking { source().read(0, 10) })
        assertEquals(1, requests.get())
    }

    @Test
    fun `an unreachable server is retried and then null`() {
        server.stop(0)
        val s = HttpRangeSource(url, "x", retryDelaysMs = listOf(1, 2), sleep = { sleeps += it }, connectTimeoutMs = 500)
        assertNull(runBlocking { s.read(0, 10) })
        assertEquals(listOf(1L, 2L), sleeps.toList())
    }

    @Test
    fun `a cancellation closes the socket of a request that the server does not answer`() {
        // Ein roher Server: liest die Anfrage, antwortet nie und merkt, wann der Client die Verbindung schliesst.
        val raw = java.net.ServerSocket(0, 5, java.net.InetAddress.getLoopbackAddress())
        val requestSeen = java.util.concurrent.CountDownLatch(1)
        val clientClosed = java.util.concurrent.CountDownLatch(1)
        val acceptor = Thread {
            try {
                raw.accept().use { socket ->
                    val input = socket.getInputStream()
                    val seen = StringBuilder()
                    while (!seen.endsWith("\r\n\r\n")) seen.append(input.read().also { if (it < 0) return@Thread }.toChar())
                    requestSeen.countDown()
                    if (input.read() < 0) clientClosed.countDown() // blockiert, bis der Client schliesst
                }
            } catch (_: java.io.IOException) {
                clientClosed.countDown()
            }
        }.also { it.isDaemon = true; it.start() }
        try {
            val s = HttpRangeSource("http://127.0.0.1:${raw.localPort}/x", "x", retryDelaysMs = emptyList(), readTimeoutMs = 30_000)
            runBlocking {
                val job = launch(Dispatchers.Default) { s.read(0, 10) }
                assertTrue("request reached the server", requestSeen.await(5, java.util.concurrent.TimeUnit.SECONDS))
                job.cancel()
                job.join()
                assertTrue(job.isCancelled)
            }
            // Die Verbindung wird sofort geschlossen, nicht erst nach dem Lese-Zeitlimit von 30 s.
            assertTrue("socket closed after the cancel", clientClosed.await(2, java.util.concurrent.TimeUnit.SECONDS))
        } finally {
            raw.close()
            acceptor.interrupt()
        }
    }
}
