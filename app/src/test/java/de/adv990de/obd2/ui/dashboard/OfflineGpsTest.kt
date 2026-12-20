package de.adv990de.obd2.ui.dashboard

import de.adv990de.obd2.R
import de.adv990de.obd2.projectRoot
import de.adv990de.obd2.obd.DerivedPids
import de.adv990de.obd2.obd.PidRegistry
import de.adv990de.obd2.obd.model.SensorValue
import de.adv990de.obd2.obd.model.ValueSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Das Dashboard ohne Adapter (Phase Offline): die Geschwindigkeits-Kachel zeigt die GPS-Geschwindigkeit, die OBD-Kacheln sagen, was ihnen fehlt. Reine Entscheidungen,
 * ohne Compose; die Verdrahtung im ViewModel und im Bildschirm steht in `DashboardViewModelOfflineGpsTest` und `OfflineGpsDeviceTest`.
 */
class OfflineGpsTest {

    private val placeholders = listOf(
        SensorValue(PidRegistry.RPM, 0f),
        SensorValue(PidRegistry.SPEED, 0f),
        SensorValue(PidRegistry.COOLANT_TEMP, 0f),
    )

    @Test
    fun `without an adapter the speed placeholder becomes the GPS speed and the rest stays a dash`() {
        val shown = placeholders.withGpsSpeed(DashboardPhase.Offline, 42f)

        val speed = shown.single { it.pid.id == PidRegistry.SPEED.id }
        assertEquals(42f, speed.value, 0f)
        assertEquals("die Quelle steht am Wert: die Kachel sagt, woher die Zahl kommt", ValueSource.GPS, speed.source)
        assertEquals(R.string.pid_speed_gps, speed.pid.labelRes)
        assertEquals(placeholders.filter { it.pid.id != PidRegistry.SPEED.id }, shown.filter { it.pid.id != PidRegistry.SPEED.id })
        assertEquals(placeholders.map { it.pid.id }, shown.map { it.pid.id })
    }

    @Test
    fun `the offline GPS reading is the one placeholder that is drawn as a number`() {
        val shown = placeholders.withGpsSpeed(DashboardPhase.Offline, 42f)

        assertEquals(listOf(PidRegistry.SPEED.id), shown.filter { it.isGpsPlaceholderReading() }.map { it.pid.id })
    }

    @Test
    fun `while the link stands but no value has come yet the GPS speed is not shown`() {
        // "Verbunden · warte auf Werte": der Wert kommt gleich vom Fahrzeug, eine GPS-Zahl daneben wuerde springen.
        assertSame(placeholders, placeholders.withGpsSpeed(DashboardPhase.Waiting, 42f))
    }

    @Test
    fun `live readings are never replaced`() {
        assertSame(placeholders, placeholders.withGpsSpeed(DashboardPhase.Live, 42f))
    }

    @Test
    fun `stale keeps working as before`() {
        val speed = placeholders.withGpsSpeed(DashboardPhase.Stale, 42f).single { it.pid.id == PidRegistry.SPEED.id }

        assertEquals(42f, speed.value, 0f)
        assertEquals(ValueSource.GPS, speed.source)
    }

    @Test
    fun `no usable GPS value changes nothing offline either`() {
        for (kmh in listOf(null, Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, -0.5f)) {
            assertSame("GPS $kmh", placeholders, placeholders.withGpsSpeed(DashboardPhase.Offline, kmh))
        }
    }

    @Test
    fun `standing still is a speed too`() {
        val speed = placeholders.withGpsSpeed(DashboardPhase.Offline, 0f).single { it.pid.id == PidRegistry.SPEED.id }

        assertEquals(ValueSource.GPS, speed.source)
        assertEquals(0f, speed.value, 0f)
    }

    @Test
    fun `an assignment without a speed tile is left alone`() {
        val noSpeed = placeholders.filter { it.pid.id != PidRegistry.SPEED.id }

        assertSame(noSpeed, noSpeed.withGpsSpeed(DashboardPhase.Offline, 42f))
    }

    // --- Hinweise der Kacheln ohne Adapter ---

    private val supported = setOf(PidRegistry.RPM.id)

    @Test
    fun `without an adapter an assigned OBD tile says to connect one`() {
        assertEquals(R.string.dashboard_tile_needs_adapter, slotPlaceholderRes(PidRegistry.RPM.id, null, isConnected = false))
        assertEquals(R.string.dashboard_tile_needs_adapter, slotPlaceholderRes(PidRegistry.COOLANT_TEMP.id, supported, isConnected = false))
    }

    @Test
    fun `the speed tile without an adapter asks for the adapter only while GPS speed is off`() {
        assertEquals(R.string.dashboard_tile_needs_adapter, slotPlaceholderRes(PidRegistry.SPEED.id, null, isConnected = false, gpsSpeedEnabled = false))
        assertEquals(R.string.dashboard_slot_waiting_gps, slotPlaceholderRes(PidRegistry.SPEED.id, null, isConnected = false, gpsSpeedEnabled = true))
        assertEquals(
            R.string.dashboard_slot_gps_permission,
            slotPlaceholderRes(PidRegistry.SPEED.id, null, isConnected = false, gpsSpeedEnabled = true, gpsPermissionMissing = true),
        )
    }

    @Test
    fun `the terrain tile never asks for an adapter`() {
        assertEquals(R.string.dashboard_slot_terrain_gps_off, slotPlaceholderRes(DerivedPids.TERRAIN_ID, null, isConnected = false, gpsSpeedEnabled = false))
        assertEquals(R.string.dashboard_slot_waiting_gps, slotPlaceholderRes(DerivedPids.TERRAIN_ID, null, isConnected = false, gpsSpeedEnabled = true))
    }

    @Test
    fun `an empty slot keeps its own hint without an adapter`() {
        assertEquals(R.string.dashboard_slot_empty, slotPlaceholderRes(null, null, isConnected = false))
        assertEquals(R.string.dashboard_slot_empty, slotPlaceholderRes("", null, isConnected = false))
    }

    @Test
    fun `with an adapter the connect hint never appears`() {
        assertEquals(R.string.dashboard_slot_empty, slotPlaceholderRes(PidRegistry.RPM.id, supported, isConnected = true))
        assertEquals(R.string.dashboard_slot_unsupported, slotPlaceholderRes(PidRegistry.COOLANT_TEMP.id, supported, isConnected = true))
    }

    @Test
    fun `only the reasons are printed into a dash tile, the generic hints are not`() {
        assertEquals(R.string.dashboard_tile_needs_adapter, tileHintRes(R.string.dashboard_tile_needs_adapter))
        assertEquals(R.string.dashboard_slot_waiting_gps, tileHintRes(R.string.dashboard_slot_waiting_gps))
        assertEquals(R.string.dashboard_slot_gps_permission, tileHintRes(R.string.dashboard_slot_gps_permission))
        assertNull(tileHintRes(R.string.dashboard_slot_empty))
        assertNull(tileHintRes(R.string.dashboard_slot_unsupported))
        assertNull(tileHintRes(R.string.dashboard_slot_terrain_gps_off))
    }

    // --- Welcher Hinweis in welcher Lage getragen wird ---

    @Test
    fun `the reasons are printed in the offline and stale phases`() {
        for (phase in listOf(DashboardPhase.Offline, DashboardPhase.Stale)) {
            assertEquals(R.string.dashboard_slot_waiting_gps, tileHintFor(R.string.dashboard_slot_waiting_gps, phase, isReconnecting = false))
            assertEquals(R.string.dashboard_slot_gps_permission, tileHintFor(R.string.dashboard_slot_gps_permission, phase, isReconnecting = false))
        }
        assertEquals(R.string.dashboard_tile_needs_adapter, tileHintFor(R.string.dashboard_tile_needs_adapter, DashboardPhase.Offline, isReconnecting = false))
    }

    @Test
    fun `while the link stands and the first values are awaited no hint is printed - the vehicle speed may arrive any moment`() {
        for (res in listOf(R.string.dashboard_slot_waiting_gps, R.string.dashboard_slot_gps_permission, R.string.dashboard_tile_needs_adapter)) {
            assertNull(tileHintFor(res, DashboardPhase.Waiting, isReconnecting = false))
        }
    }

    @Test
    fun `live tiles carry no hint`() {
        assertNull(tileHintFor(R.string.dashboard_slot_waiting_gps, DashboardPhase.Live, isReconnecting = false))
    }

    @Test
    fun `during an automatic reconnect the tiles do not ask for an adapter - the banner counts the attempts`() {
        assertNull(tileHintFor(R.string.dashboard_tile_needs_adapter, DashboardPhase.Offline, isReconnecting = true))
        // Die GPS-Gruende bleiben: sie haengen nicht am Adapter.
        assertEquals(R.string.dashboard_slot_waiting_gps, tileHintFor(R.string.dashboard_slot_waiting_gps, DashboardPhase.Offline, isReconnecting = true))
    }

    @Test
    fun `generic hints are never printed whatever the phase`() {
        for (phase in DashboardPhase.entries) {
            assertNull(tileHintFor(R.string.dashboard_slot_empty, phase, isReconnecting = false))
            assertNull(tileHintFor(R.string.dashboard_slot_unsupported, phase, isReconnecting = false))
        }
    }

    @Test
    fun `the slot grid asks tileHintFor for every tile`() {
        val grid = File(dashboardDir, "DashboardSlotGrid.kt").readText()

        assertTrue(grid.contains("hintRes = tileHintFor(placeholderRes, phase, state.isReconnecting)"))
    }

    // --- Verdrahtung (Quelltext: der Bildschirm ist im JVM-Test nicht komponierbar) ---

    private val dashboardDir = File(projectRoot, "app/src/main/java/de/adv990de/obd2/ui/dashboard")

    private fun codeOnly(text: String) = text.replace(Regex("""/\*.*?\*/""", RegexOption.DOT_MATCHES_ALL), "").replace(Regex("""//.*"""), "")

    @Test
    fun `the screen hands the offline speed to the tiles only in the offline phase`() {
        val screen = File(dashboardDir, "DashboardScreen.kt").readText()

        assertTrue(
            "die GPS-Geschwindigkeit ohne Adapter gilt nur in der Phase Offline, sonst die der Sitzung (Stale)",
            screen.contains("if (phase == DashboardPhase.Offline) offlineGpsSpeedKmh else state.gpsSpeedKmh"),
        )
        assertTrue(screen.contains("placeholderReadings.withGpsSpeed(phase, gpsSpeedKmh)"))
    }

    @Test
    fun `the offline speed is read by the screen and the view model flow and by nobody else`() {
        val readers = dashboardDir.parentFile.parentFile.walkTopDown()
            .filter { it.isFile && it.extension == "kt" && codeOnly(it.readText()).contains("offlineGpsSpeedKmh") }
            .map { it.name }.toSet()

        assertEquals("kein Tankzaehler, keine Aufzeichnung, kein Alarm liest die Geschwindigkeit ohne Adapter: $readers", setOf("DashboardScreen.kt", "DashboardViewModel.kt"), readers)
    }
}
