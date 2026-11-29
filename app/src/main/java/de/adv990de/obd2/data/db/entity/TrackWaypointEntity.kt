package de.adv990de.obd2.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey

/**
 * Ein Wegpunkt eines Tracks (aus einer GPX-Datei, `wpt`). Wie [TrackPointEntity]: der Schluessel `(trackId, seq)` ist der Index, nach dem gelesen wird, `seq` zaehlt je Track ab 0 ohne
 * Luecke, und mit dem Track gehen seine Wegpunkte (`CASCADE`). Ein Wegpunkt, der zu mehreren Tracks gehoert (dieselbe Datei), steht je Track einmal. [name] und [ele] sind fakultativ.
 *
 * **Positionen sind sensibel:** nie in ein Log schreiben.
 */
@Entity(
    tableName = "track_waypoints",
    primaryKeys = ["trackId", "seq"],
    foreignKeys = [ForeignKey(
        entity = TrackEntity::class,
        parentColumns = ["id"],
        childColumns = ["trackId"],
        onDelete = ForeignKey.CASCADE,
    )],
)
data class TrackWaypointEntity(
    val trackId: Long,
    val seq: Int,
    val name: String?,
    val lat: Double,
    val lon: Double,
    val ele: Float?,
)
