package de.adv990de.obd2.track

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.kxml2.io.KXmlParser
import org.xmlpull.v1.XmlPullParser
import java.io.StringWriter
import java.util.Locale

class GpxWriterTest {

    private var savedLocale: Locale? = null

    @Before
    fun germanLocale() {
        savedLocale = Locale.getDefault()
        Locale.setDefault(Locale.GERMANY)
    }

    @After
    fun restoreLocale() {
        savedLocale?.let { Locale.setDefault(it) }
    }

    private fun write(name: String, points: List<TrackPoint>): String = StringWriter().also { writeGpx(it, name, points) }.toString()

    private fun p(lat: Double, lon: Double, ele: Float? = null, timeMs: Long? = null) = TrackPoint(timeMs, lat, lon, ele, null, null)

    @Test
    fun `the file is gpx 1_1 with the app as creator`() {
        val xml = write("T", listOf(p(1.0, 2.0)))
        assertTrue(xml.startsWith("<?xml version=\"1.0\" encoding=\"UTF-8\"?>"))
        assertTrue(xml.contains("<gpx version=\"1.1\" creator=\"OBD Dashboard\" xmlns=\"http://www.topografix.com/GPX/1/1\">"))
        assertTrue(xml.trimEnd().endsWith("</gpx>"))
    }

    @Test
    fun `numbers have a dot even on a german device`() {
        assertEquals("de", Locale.getDefault().language)
        val xml = write("T", listOf(p(48.1234567, 11.7654321, ele = 523.4f)))
        assertTrue(xml, xml.contains("lat=\"48.1234567\" lon=\"11.7654321\""))
        assertTrue(xml, xml.contains("<ele>523.4</ele>"))
        assertFalse(xml.contains(","))
    }

    @Test
    fun `negative coordinates and trailing zeros`() {
        val xml = write("T", listOf(p(-33.5, -70.0)))
        assertTrue(xml, xml.contains("lat=\"-33.5000000\" lon=\"-70.0000000\""))
    }

    @Test
    fun `the time is written in utc with milliseconds when there are some`() {
        val xml = write("T", listOf(p(1.0, 2.0, timeMs = 1_794_909_600_000L), p(1.0, 2.1, timeMs = 1_794_909_600_123L)))
        assertTrue(xml, xml.contains("<time>2026-11-17T10:00:00Z</time>"))
        assertTrue(xml, xml.contains("<time>2026-11-17T10:00:00.123Z</time>"))
    }

    @Test
    fun `a point without elevation or time has neither element`() {
        val xml = write("T", listOf(p(1.0, 2.0)))
        assertFalse(xml.contains("<ele>"))
        assertFalse(xml.contains("<time>"))
    }

    @Test
    fun `an elevation that is not finite is left out`() {
        val xml = write("T", listOf(p(1.0, 2.0, ele = Float.NaN), p(1.0, 2.1, ele = Float.POSITIVE_INFINITY)))
        assertFalse(xml.contains("<ele>"))
    }

    @Test
    fun `a time outside the years 0 to 9999 is left out`() {
        val xml = write("T", listOf(p(1.0, 2.0, timeMs = -1L), p(1.0, 2.1, timeMs = 253_402_300_800_000L)))
        assertFalse(xml.contains("<time>"))
    }

    @Test
    fun `the name is escaped`() {
        val xml = write("a<b>&\"c'", listOf(p(1.0, 2.0)))
        assertTrue(xml, xml.contains("<name>a&lt;b&gt;&amp;&quot;c&apos;</name>"))
    }

    @Test
    fun `characters that xml forbids are dropped from the name`() {
        val xml = write("a\u0000b\u0001c\ud800d￾e", listOf(p(1.0, 2.0)))
        assertTrue(xml, xml.contains("<name>abcde</name>"))
    }

    @Test
    fun `umlauts and emoji in the name survive`() {
        val xml = write("München 🏍", listOf(p(1.0, 2.0)))
        assertTrue(xml, xml.contains("<name>München 🏍</name>"))
    }

    @Test
    fun `a track without points is still a valid document`() {
        val parser = KXmlParser()
        parser.setInput(write("Leer", emptyList()).reader())
        var tags = 0
        while (parser.next() != XmlPullParser.END_DOCUMENT) if (parser.eventType == XmlPullParser.START_TAG) tags++
        assertTrue(tags >= 3)
    }

    @Test
    fun `the output is well formed xml`() {
        val xml = write("Runde <1> & Co", (0 until 50).map { p(48.0 + it * 1e-4, 11.0 + it * 1e-4, ele = 500f + it, timeMs = 1_794_909_600_000L + it * 1000) })
        val parser = KXmlParser()
        parser.setInput(xml.reader())
        var pts = 0
        while (parser.next() != XmlPullParser.END_DOCUMENT) if (parser.eventType == XmlPullParser.START_TAG && parser.name == "trkpt") pts++
        assertEquals(50, pts)
    }

    // --- mehrere Spuren in einer Datei (Sicherungspaket) ---

    private fun writeMany(vararg tracks: Pair<String, List<TrackPoint>>): String = StringWriter().also { out ->
        writeGpxHeader(out)
        tracks.forEach { (name, points) -> writeGpxTrack(out, name, points) }
        writeGpxFooter(out)
    }.toString()

    @Test
    fun `a single track is the header, the track and the footer - byte for byte`() {
        val points = listOf(p(1.0, 2.0, ele = 5f, timeMs = 1_700_000_000_000L), p(1.5, 2.5))
        assertEquals(write("T", points), writeMany("T" to points))
    }

    @Test
    fun `several tracks give one gpx file with one trk each in the given order`() {
        val xml = writeMany("Erste" to listOf(p(1.0, 2.0)), "Zweite" to listOf(p(3.0, 4.0), p(3.5, 4.5)))
        assertEquals(1, Regex("<gpx ").findAll(xml).count())
        assertEquals(2, Regex("<trk>").findAll(xml).count())
        assertTrue(xml.indexOf("Erste") < xml.indexOf("Zweite"))
        val file = readGpx(xml.byteInputStream(), newParser = { KXmlParser() })
        assertEquals(listOf("Erste", "Zweite"), file.tracks.map { it.name })
        assertEquals(listOf(1, 2), file.tracks.map { it.points.size })
    }

    @Test
    fun `a file without any track is still a well formed gpx file`() {
        val xml = writeMany()
        val file = readGpx(xml.byteInputStream(), newParser = { KXmlParser() })
        assertTrue(file.tracks.isEmpty())
    }

    // --- Wegpunkte ---

    private fun wp(lat: Double, lon: Double, name: String? = null, ele: Float? = null) = Waypoint(name, lat, lon, ele)

    private fun writeWithWaypoints(name: String, points: List<TrackPoint>, waypoints: List<Waypoint>): String =
        StringWriter().also { writeGpx(it, name, points, waypoints) }.toString()

    @Test
    fun `without waypoints the file is the same as before`() {
        val points = listOf(p(1.0, 2.0, ele = 5f), p(1.5, 2.5))
        assertEquals(write("T", points), writeWithWaypoints("T", points, emptyList()))
        assertFalse(write("T", points).contains("<wpt"))
    }

    @Test
    fun `waypoints stand before the track as wpt with the element order of gpx 1_1`() {
        val xml = writeWithWaypoints("T", listOf(p(1.0, 2.0)), listOf(wp(48.1234567, 11.7654321, "Huette", 1203.46f)))
        assertTrue(xml, xml.contains("<wpt lat=\"48.1234567\" lon=\"11.7654321\"><ele>1203.5</ele><name>Huette</name></wpt>"))
        assertTrue(xml.indexOf("<wpt") < xml.indexOf("<trk>"))
    }

    @Test
    fun `a waypoint without name or elevation writes neither element and numbers keep their dot`() {
        val xml = writeWithWaypoints("T", listOf(p(1.0, 2.0)), listOf(wp(-33.5, 70.25)))
        assertTrue(xml, xml.contains("<wpt lat=\"-33.5000000\" lon=\"70.2500000\"></wpt>"))
        assertEquals("de", Locale.getDefault().language)
    }

    @Test
    fun `a blank or non finite name and elevation are left out`() {
        val xml = writeWithWaypoints("T", listOf(p(1.0, 2.0)), listOf(wp(1.0, 2.0, "   ", Float.NaN)))
        assertTrue(xml, xml.contains("<wpt lat=\"1.0000000\" lon=\"2.0000000\"></wpt>"))
    }

    @Test
    fun `a waypoint name is escaped and its illegal characters are dropped`() {
        val xml = writeWithWaypoints("T", listOf(p(1.0, 2.0)), listOf(wp(1.0, 2.0, "A <b> & \"c\"\u0001")))
        assertTrue(xml, xml.contains("<name>A &lt;b&gt; &amp; &quot;c&quot;</name>"))
    }

    @Test
    fun `a long waypoint name is cut`() {
        val xml = writeWithWaypoints("T", listOf(p(1.0, 2.0)), listOf(wp(1.0, 2.0, "n".repeat(WAYPOINT_NAME_MAX + 50))))
        assertTrue(xml, xml.contains("<name>" + "n".repeat(WAYPOINT_NAME_MAX) + "</name>"))
    }

    @Test
    fun `the reader gets the waypoints back with name and elevation`() {
        val sent = listOf(wp(48.5, 11.25, "Pass <1>", 2100.5f), wp(48.75, 11.5), wp(-10.0, -20.0, "Sued"))
        val xml = writeWithWaypoints("Runde", listOf(p(48.5, 11.25), p(48.6, 11.3)), sent)
        val file = readGpx(xml.byteInputStream(), newParser = { KXmlParser() })
        assertEquals(sent, file.waypoints)
        assertEquals(listOf("Runde"), file.tracks.map { it.name })
        assertEquals(0, file.rejectedPoints)
    }

    @Test
    fun `waypoints for a file of several tracks stand once before all tracks`() {
        val out = StringWriter()
        writeGpxHeader(out)
        writeGpxWaypoints(out, listOf(wp(1.0, 2.0, "W")))
        writeGpxTrack(out, "Erste", listOf(p(1.0, 2.0)))
        writeGpxTrack(out, "Zweite", listOf(p(3.0, 4.0)))
        writeGpxFooter(out)
        val xml = out.toString()
        assertEquals(1, Regex("<wpt ").findAll(xml).count())
        assertTrue(xml.indexOf("<wpt") < xml.indexOf("Erste"))
        val file = readGpx(xml.byteInputStream(), newParser = { KXmlParser() })
        assertEquals(1, file.waypoints.size)
        assertEquals(listOf("Erste", "Zweite"), file.tracks.map { it.name })
    }
}
