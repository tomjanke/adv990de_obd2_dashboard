package de.adv990de.obd2.map

/** Der Zustand der Karte eines Tracks, wie ihn die Ansichten zeigen. */
sealed interface TrackMapState {
    /** Es gibt keine Karte und es ist keine geplant (zum Beispiel ein Track ohne Punkte oder ein laufender). */
    data object None : TrackMapState

    /** Der Track hat keine Karte, weil „Karten laden“ aus ist; der Nutzer kann sie von Hand laden. */
    data object Disabled : TrackMapState

    /** Die Karte ist eingeplant und wartet, bis ein WLAN (ein nicht getaktetes Netz) da ist oder bis der Track an der Reihe ist. */
    data object Waiting : TrackMapState

    /** Die Karte wird geladen: [done] von [total] Abrufen; [total] ist 0, solange der Plan noch gemacht wird. */
    data class Downloading(val done: Int, val total: Int) : TrackMapState

    /**
     * Die Karte ist da ([info] mit der Dateigroesse). [refresh] sagt, ob sie gerade aktualisiert wird: waehrenddessen bleibt die alte Karte sichtbar und in Gebrauch, die neue ersetzt sie erst, wenn sie
     * fertig und geprueft ist. [revision] zaehlt die Ersetzungen (auch eine Karte mit gleichen Angaben ist danach eine andere Datei: der Zeichner muss sie neu oeffnen).
     */
    data class Ready(val info: MapInfo, val refresh: MapRefresh = MapRefresh.None, val revision: Int = 0) : TrackMapState

    /** Es hat nicht geklappt. [reason] sagt warum. */
    data class Failed(val reason: TrackMapFailure) : TrackMapState
}

/** Was mit einer vorhandenen Karte gerade geschieht (Aktualisieren, Entscheidung des Nutzers 2026-11-30: nur im WLAN, auf Tipp). */
sealed interface MapRefresh {
    data object None : MapRefresh

    /** Das Aktualisieren ist eingeplant und wartet auf ein WLAN oder darauf, dass es an der Reihe ist. */
    data object Waiting : MapRefresh

    /** Die neue Karte wird geladen: [done] von [total] Abrufen; [total] ist 0, solange der Plan noch gemacht wird. */
    data class Running(val done: Int, val total: Int) : MapRefresh

    /** Das Aktualisieren ist gescheitert; die alte Karte ist unveraendert da. */
    data class Failed(val reason: TrackMapFailure) : MapRefresh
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
