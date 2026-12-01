package de.adv990de.obd2.map

import de.adv990de.obd2.map.MvtTestWriter.Layer
import de.adv990de.obd2.map.MvtTestWriter.line
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoadIndexTest {
    private fun road(kind: String, detail: String? = null, name: String? = null, ref: String? = null, pts: Array<Pair<Int, Int>> = arrayOf(0 to 0, 100 to 50)) =
        line(*pts, tags = buildMap<String, Any> { put("kind", kind); detail?.let { put("kind_detail", it) }; name?.let { put("name", it) }; ref?.let { put("ref", it) } })

    private fun index(vararg roads: MvtTestWriter.Feature, extent: Int? = 4096): RoadIndex =
        roadIndexOf(decodeVectorTile(MvtTestWriter.tile(Layer("roads", roads.toList(), extent)))!!)

    @Test fun keepsNamedAndRefOnlyRoadsAndDropsTheUnnamed() {
        val idx = index(
            road("minor_road", "residential", name = "Goethestraße"),
            road("major_road", "secondary", ref = "K 816"),
            road("minor_road", "residential"),
        )
        assertEquals(listOf("Goethestraße", null), idx.roads.map { it.name })
        assertEquals(listOf(null, "K 816"), idx.roads.map { it.ref })
    }

    @Test fun railLinesWithNamesAreExcluded() {
        val idx = index(road("rail", "rail", name = "Kinzigtalbahn", ref = "3600"), road("minor_road", "residential", name = "Bahnhofstraße"))
        assertEquals(listOf("Bahnhofstraße"), idx.roads.map { it.name })
    }

    @Test fun footwaysStepsServiceLanesAndPathsAreExcludedButTracksStay() {
        val idx = index(
            road("path", "footway", name = "Fußweg"),
            road("path", "steps", name = "Treppe"),
            road("path", "cycleway", name = "Radweg"),
            road("path", "path", name = "Pfad"),
            road("minor_road", "service", name = "Parkgasse"),
            road("path", "track", name = "Feldweg"),
            road("highway", "motorway", name = "A 66"),
            road("other", "living_street", name = "Spielstraße"),
        )
        assertEquals(listOf("Feldweg", "A 66", "Spielstraße"), idx.roads.map { it.name })
    }

    @Test fun polygonsAndPointsInTheRoadsLayerAreIgnored() {
        val idx = index(MvtTestWriter.point(5, 5, mapOf("kind" to "minor_road", "name" to "Punkt")), road("minor_road", "residential", name = "Linie"))
        assertEquals(listOf("Linie"), idx.roads.map { it.name })
    }

    @Test fun aTileWithoutARoadsLayerGivesAnEmptyIndex() {
        val idx = roadIndexOf(decodeVectorTile(MvtTestWriter.tile(Layer("water", emptyList())))!!)
        assertTrue(idx.isEmpty)
    }

    @Test fun namesAreTrimmedAndBlankCountsAsMissing() {
        val idx = index(road("minor_road", "residential", name = "  Lindenallee  "), road("minor_road", "residential", name = "   ", ref = "L 3001"))
        assertEquals("Lindenallee", idx.roads[0].name)
        assertNull(idx.roads[1].name)
        assertEquals("L 3001", idx.roads[1].ref)
    }

    @Test fun theBoundingBoxCoversAllPartsAndTheExtentComesFromTheLayer() {
        val idx = index(road("minor_road", "residential", name = "X", pts = arrayOf(10 to 200, 400 to 20, 90 to 700)), extent = 8192)
        val r = idx.roads.single()
        assertEquals(listOf(10, 20, 400, 700), listOf(r.minX, r.minY, r.maxX, r.maxY))
        assertEquals(8192, idx.extent)
    }
}
