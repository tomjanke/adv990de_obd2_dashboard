package de.adv990de.obd2.map

/*
 * Der Strassenindex einer Kachel: nur die benannten Strassen der Schicht `roads`, so, wie der Strassenname beim Nachfahren sie braucht. Aufgenommen werden Linien mit `name` oder `ref`
 * (die Schicht fuehrt beides; echte Datei, Spike 2026-12-01: auf Stufe 14 und 15 tragen Wohn-, Haupt- und Nebenstrassen fast alle einen Namen) und nur die Klassen, auf denen ein Motorrad faehrt:
 * Autobahn, Haupt-, Nebenstrassen und Feldwege. Bahnlinien tragen in der Schicht ebenfalls Namen und `ref` („Kinzigtalbahn“) und fehlen deshalb, ebenso Servicewege (Parkgassen), Fuss- und Radwege.
 * Ohne Android, damit jede Regel JVM-getestet ist.
 */

/** Eine benannte Strasse in Kachelkoordinaten: [parts] sind die Linienzuege (abwechselnd x und y), [minX] bis [maxY] ihr Umriss. */
class RoadSegment(
    val name: String?,
    val ref: String?,
    val parts: List<IntArray>,
    val minX: Int,
    val minY: Int,
    val maxX: Int,
    val maxY: Int,
)

/** Die benannten Strassen einer Kachel; [extent] ist die Kantenlaenge der Kachelkoordinaten. */
class RoadIndex(val extent: Int, val roads: List<RoadSegment>) {
    val isEmpty: Boolean get() = roads.isEmpty()

    companion object {
        val EMPTY = RoadIndex(DEFAULT_ROAD_EXTENT, emptyList())
    }
}

internal const val DEFAULT_ROAD_EXTENT = 4096

private val NAMED_CLASSES = setOf(RoadClass.HIGHWAY, RoadClass.MAJOR, RoadClass.MINOR, RoadClass.TRACK)

/** Der Index von [tile]; eine Kachel ohne Schicht `roads` ergibt einen leeren Index. */
fun roadIndexOf(tile: VectorTile): RoadIndex {
    val layer = tile.layer("roads") ?: return RoadIndex(DEFAULT_ROAD_EXTENT, emptyList())
    val roads = ArrayList<RoadSegment>()
    for (f in layer.features) {
        if (f.type != TileGeometryType.LINESTRING) continue
        if (roadClass(f.string("kind"), f.string("kind_detail")) !in NAMED_CLASSES) continue
        val name = f.string("name")?.trim()?.takeIf { it.isNotEmpty() }
        val ref = f.string("ref")?.trim()?.takeIf { it.isNotEmpty() }
        if (name == null && ref == null) continue
        val parts = f.parts.filter { it.size >= 4 }
        if (parts.isEmpty()) continue
        var minX = Int.MAX_VALUE; var minY = Int.MAX_VALUE; var maxX = Int.MIN_VALUE; var maxY = Int.MIN_VALUE
        for (p in parts) {
            var i = 0
            while (i + 1 < p.size) {
                if (p[i] < minX) minX = p[i]
                if (p[i] > maxX) maxX = p[i]
                if (p[i + 1] < minY) minY = p[i + 1]
                if (p[i + 1] > maxY) maxY = p[i + 1]
                i += 2
            }
        }
        roads += RoadSegment(name, ref, parts, minX, minY, maxX, maxY)
    }
    return RoadIndex(layer.extent, roads)
}
