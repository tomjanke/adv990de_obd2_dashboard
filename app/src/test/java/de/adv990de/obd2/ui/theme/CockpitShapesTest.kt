package de.adv990de.obd2.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** Phase 2 of the redesign: every Material shape role is rectangular, so chips, FAB, cards, menus and sheets follow. */
class CockpitShapesTest {

    @Test
    fun `every shape role has square corners (0 dp)`() {
        assertEquals(RoundedCornerShape(0.dp), CockpitShapes.extraSmall)
        assertEquals(RoundedCornerShape(0.dp), CockpitShapes.small)
        assertEquals(RoundedCornerShape(0.dp), CockpitShapes.medium)
        assertEquals(RoundedCornerShape(0.dp), CockpitShapes.large)
        assertEquals(RoundedCornerShape(0.dp), CockpitShapes.extraLarge)
    }

    @Test
    fun `the shapes differ from Material's rounded defaults`() {
        val material = androidx.compose.material3.Shapes()
        assertNotEquals(material.small, CockpitShapes.small)
        assertNotEquals(material.extraLarge, CockpitShapes.extraLarge)
    }
}
