package de.adv990de.obd2.map

/** Der Zustand der Karte eines Tracks, wie ihn die Ansichten zeigen. */
sealed interface TrackMapState {
    /** Es gibt keine Karte und es ist keine geplant (zum Beispiel ein Track ohne Punkte oder ein laufender). */
    data object None : TrackMapState

    /** Die Karte ist eingeplant und wartet, bis ein WLAN (ein nicht getaktetes Netz) da ist oder bis der Track an der Reihe ist. */
    data object Waiting : TrackMapState

    /** Die Karte wird geladen: [done] von [total] Abrufen; [total] ist 0, solange der Plan noch gemacht wird. */
    data class Downloading(val done: Int, val total: Int) : TrackMapState

    data class Ready(val info: MapInfo) : TrackMapState

    /** Es hat nicht geklappt. [reason] sagt warum. */
    data class Failed(val reason: TrackMapFailure) : TrackMapState
}

enum class TrackMapFailure {
    /** Der Track hat keinen brauchbaren Punkt. */
    NO_POINTS,

    /** Der Track braucht eine zu grosse Karte (Fuer Tracks ueber einen Kontinent, oder ueber 1 GiB). */
    TOO_LARGE,

    /** Nicht genug freier Platz im App-Speicher. */
    NO_SPACE,

    /** Die Quelle hat kein Schema, das wir zeichnen koennen. Bleibt, bis die App aktualisiert wird. */
    SOURCE_INCOMPATIBLE,

    /** Die Quelle war nicht erreichbar oder lieferte nicht, was sie sollte. Wird erneut versucht, sobald ein WLAN da ist oder die App neu startet. */
    SOURCE_UNREACHABLE,

    /** Die Datei liess sich nicht schreiben oder nicht pruefen. */
    WRITE_FAILED,
}

/** `User-Agent` des Kartenabrufs: App und Version — kein Geraet, kein Standort, kein Track, keine Kennung. */
fun mapUserAgent(versionName: String): String = if (versionName.isBlank()) "OBDDashboard" else "OBDDashboard/${versionName.trim()}"
