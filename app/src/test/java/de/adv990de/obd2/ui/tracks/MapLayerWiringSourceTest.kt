package de.adv990de.obd2.ui.tracks

import de.adv990de.obd2.projectRoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Die Karte muss von der Seite bis zur Zeichnung durchgereicht werden. Das brach einmal still (1.49.0: die Detail-Ansicht holte die Karte, gab sie aber nie an `TrackDetailContent` weiter —
 * die Geraete-Tests der Teile waren gruen, am echten Gerat fehlte die Karte). Der Screen-Rahmen (ViewModel, Hilt) ist im Geraete-Test nicht ohne Weiteres zu bauen: dieser Test liest den Quelltext.
 */
class MapLayerWiringSourceTest {
    private fun source(name: String) = File(projectRoot, "app/src/main/java/de/adv990de/obd2/ui/tracks/$name").readText()

    @Test
    fun `the detail screen reads the map of its track from the view model and hands it to the content`() {
        val s = source("TrackDetailScreen.kt")
        assertTrue(s.contains("val map = rememberTrackMap(mapVm.routeTrackId, mapVm)"))
        val call = s.substringAfter("    TrackDetailContent(\n").substringBefore("\n    )\n")
        assertTrue("TrackDetailContent bekommt die Karte nicht: $call", Regex("""\btiles\s*=\s*map\.tiles\b""").containsMatchIn(call))
        assertTrue("TrackDetailContent bekommt den Zustand der Karte nicht: $call", Regex("""\bmapState\s*=\s*map\.state\b""").containsMatchIn(call))
    }

    @Test
    fun `the detail content hands the map and its state to the map view in both orientations`() {
        val s = source("TrackDetailScreen.kt")
        assertEquals(2, Regex("""TrackMapView\([^\n]*tiles = tiles, mapState = mapState[,)]""").findAll(s).count())
        assertTrue(s.contains("is TrackDetailState.Ready -> ReadyContent(state, tiles, mapState, onUpdateMap)"))
        // Der Block „Kartendaten“ steht in beiden Ausrichtungen unter den Kennzahlen.
        assertEquals(1, Regex("""TrackMapSection\(mapState, onUpdateMap\)""").findAll(s).count())
        assertEquals(1, Regex("""TrackMapSection\(mapState, onUpdateMap, compact = true\)""").findAll(s).count())
    }

    @Test
    fun `the detail screen asks the view model to update the map of its own track`() {
        val s = source("TrackDetailScreen.kt")
        val call = s.substringAfter("    TrackDetailContent(\n").substringBefore("\n    )\n")
        assertTrue("TrackDetailContent bekommt das Aktualisieren nicht: $call", call.contains("onUpdateMap = { mapVm.routeTrackId?.let(mapVm::updateMap) }"))
        assertTrue(source("MapLayerViewModel.kt").contains("fun updateMap(trackId: Long) = downloader.update(trackId)"))
    }

    @Test
    fun `the follow screen reads the map of its track from the view model and hands it down to the map view`() {
        val s = source("TrackFollowScreen.kt")
        assertTrue(s.contains("val map = rememberTrackMap(mapVm.routeTrackId, mapVm)"))
        val call = s.substringAfter("    TrackFollowContent(\n").substringBefore("\n    )\n")
        assertTrue("TrackFollowContent bekommt die Karte nicht: $call", Regex("""\btiles\s*=\s*map\.tiles\b""").containsMatchIn(call))
        assertTrue("TrackFollowContent bekommt den Zustand der Karte nicht: $call", Regex("""\bmapState\s*=\s*map\.state\b""").containsMatchIn(call))
        assertTrue(s.contains("ReadyContent(ready, direction, reading, permissionMissing, onDirection, onOpenSettings, onStop, tiles, mapState)"))
        assertTrue(Regex("""TrackMapView\([^\n]*tiles = tiles, mapState = mapState[,)]""").containsMatchIn(s))
    }

    @Test
    fun `the map view shows the state of the map and the canvas gets the tiles`() {
        val s = source("TrackCanvas.kt")
        assertTrue(s.contains("MapNotices(hasMap = tiles != null, state = mapState,"))
    }

    @Test
    fun `the map view hands the map to the canvas and the canvas draws the layer`() {
        val s = source("TrackCanvas.kt")
        assertTrue(s.contains("tiles = tiles,\n            waypoints = if (showWaypoints) waypoints else emptyList(),\n            modifier = Modifier"))
        assertTrue(s.contains("drawMapTiles(layer, visible, view, bounds.minLon)"))
        assertTrue(s.contains("layer.RequestTiles(visible)"))
    }

    @Test
    fun `both map views get the waypoints of their track and the canvas draws them under the markers`() {
        val detail = source("TrackDetailScreen.kt")
        assertEquals(2, Regex("""TrackMapView\([^\n]*waypoints = state\.waypoints\)""").findAll(detail).count())
        assertTrue(Regex("""TrackMapView\([^\n]*waypoints = track\.waypoints\)""").containsMatchIn(source("TrackFollowScreen.kt")))
        val canvas = source("TrackCanvas.kt")
        assertTrue(canvas.contains("waypoints = if (showWaypoints) waypoints else emptyList(),\n            modifier = Modifier"))
        // der Knopf zum Ein- und Ausblenden hat einen Zustand, der das Zeichnen steuert, und gibt es nur mit Wegpunkten
        assertTrue(canvas.contains("var showWaypoints by rememberSaveable { mutableStateOf(true) }"))
        assertTrue(canvas.contains("waypointsAvailable = waypoints.isNotEmpty(),"))
        assertTrue(canvas.contains("onWaypoints = { showWaypoints = !showWaypoints },"))
        val draw = canvas.indexOf("drawWaypoints(waypoints, view, bounds, w, h")
        val start = canvas.indexOf("drawCircle(startColor, r, at(0))")
        assertTrue("die Wegpunkte muessen vor dem Start gezeichnet werden", draw in 0 until start)
    }

    private fun dashboardSource() = File(projectRoot, "app/src/main/java/de/adv990de/obd2/ui/dashboard/DashboardScreen.kt").readText()

    @Test
    fun `the dashboard builds the hud map only while following and hands it to the hud`() {
        val s = dashboardSource()
        // Die Ablage (und damit der Speicher der Kacheln) gibt es nur, solange nachgefahren wird.
        assertTrue(Regex("""val hudMapLayer = followInfo\?\.let \{ rememberHudMapLayer\(it\.trackId\) \}""").containsMatchIn(s))
        val call = s.substringAfter("FadingRoadbookHud(\n").substringBefore("\n                )")
        assertTrue("das HUD bekommt die Karte nicht: $call", Regex("""\bmapLayer\s*=\s*hudMapLayer\b""").containsMatchIn(call))
    }

    @Test
    fun `the hud hands the map layer through to the mini map and the mini map draws it behind the line`() {
        val s = source("RoadbookHud.kt")
        assertTrue(s.contains("RoadbookHudView(shown, compact, tall = tall, mapLayer = mapLayer, street = street)"))
        assertTrue(s.contains("RoadbookMiniMap(hud, sizes.mapWidth!!, sizes.mapHeight!!, Modifier.testTag(ROADBOOK_MAP_TEST_TAG), sizes.mapScale, mapLayer)"))
        assertTrue(s.contains("mapLayer.RequestTiles(visible)"))
        val draw = s.indexOf("drawMapTiles(mapLayer, visible, map.trackView(")
        val line = s.indexOf("drawLine(if (passed) behind else line")
        assertTrue("die Karte muss vor der Linie gezeichnet werden", draw in 0 until line)
        // Nur die volle Fassung hat eine Karte; die kompakte (Kartenseite) zeichnet keine Mini-Karte.
        assertTrue(s.contains("if (!compact) RoadbookMiniMap("))
    }

    @Test
    fun `the hud map uses the hud profile and its own small cache`() {
        val s = source("MapTileLayer.kt")
        assertTrue(s.contains("rememberMapTileLayer(tiles, MapProfile.HUD, HUD_TILE_CACHE_SIZE)"))
        val derive = s.substringAfter("MapPalette.derive(").substringBefore(")\n")
        assertTrue("das Profil muss in die Palette", derive.contains("profile"))
        assertTrue("das HUD malt auf background", s.contains("if (profile == MapProfile.HUD) scheme.background else scheme.surface"))
    }

    @Test
    fun `the downloader reads the maps switch from the preferences and waits for it before it plans anything`() {
        val s = File(projectRoot, "app/src/main/java/de/adv990de/obd2/data/TrackMapDownloader.kt").readText()
        assertTrue("der Hilt-Konstruktor muss den Schalter aus den Einstellungen reichen", s.contains("enabled = appPreferences.trackMapsEnabled"))
        val observe = s.substringAfter("private suspend fun observeTracks()").substringBefore("/**")
        assertTrue("combine wartet auf den ersten Wert des Schalters", observe.contains("combine(") && observe.contains("enabled.distinctUntilChanged()"))
        assertTrue("jeder Wechsel geht durch applySwitch", observe.contains("applySwitch(on, eligible)"))
        assertTrue("das Netz-Wiederholen respektiert den Schalter", s.contains("if (now && !previous && automatic)"))
    }

    @Test
    fun `the track detail offers to load a disabled map and the settings page has the switch`() {
        val section = source("TrackMapSection.kt")
        assertTrue(section.contains("TrackMapState.Disabled -> MapSection.Off"))
        assertTrue(section.contains("LoadMapDialog(onConfirm"))
        val settings = File(projectRoot, "app/src/main/java/de/adv990de/obd2/ui/settings/SettingsSections.kt").readText()
        assertTrue(settings.contains("onCheckedChange = { displayVm.setTrackMapsEnabled(it) }"))
    }
}
