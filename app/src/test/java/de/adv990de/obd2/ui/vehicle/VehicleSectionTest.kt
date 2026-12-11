package de.adv990de.obd2.ui.vehicle

import de.adv990de.obd2.R
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Die vier Bereiche des Reiters "Fahrzeug": was das Fahrzeug jetzt meldet, was es frueher gemeldet hat, das Logbuch und die Fahrzeug-Info.
 * "Aktuell" und "Historie" sind die Ansichten der DTC-Seite, ihre Texte bleiben dieselben.
 */
class VehicleSectionTest {

    @Test
    fun `the order is current, history, logbook, info`() {
        assertEquals(
            listOf(VehicleSection.Current, VehicleSection.History, VehicleSection.Logbook, VehicleSection.Info),
            VehicleSection.entries.toList(),
        )
    }

    @Test
    fun `the labels are the two views of the DTC page, the logbook and the vehicle info`() {
        assertEquals(R.string.dtc_tab_current, VehicleSection.Current.labelRes)
        assertEquals(R.string.dtc_tab_history, VehicleSection.History.labelRes)
        assertEquals(R.string.trips_section_logbook, VehicleSection.Logbook.labelRes)
        assertEquals(R.string.vehicle_section_info, VehicleSection.Info.labelRes)
    }

    @Test
    fun `only the history shows the fault history`() {
        assertEquals(listOf(false, true, false, false), VehicleSection.entries.map { it.showsFaultHistory })
    }

    @Test
    fun `the test tag of a segment carries the name of the section`() {
        assertEquals("vehicle_section_Logbook", vehicleSectionTestTag(VehicleSection.Logbook))
        assertEquals("vehicle_section_Current", vehicleSectionTestTag(VehicleSection.Current))
    }
}
