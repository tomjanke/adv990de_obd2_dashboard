package de.adv990de.obd2.ui.settings

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsLayoutTest {

    @Test
    fun widthOfExactly600IsWide() {
        assertEquals(SettingsLayout.Wide, settingsLayoutFor(600.dp))
    }

    @Test
    fun `599 dp is compact`() {
        assertEquals(SettingsLayout.Compact, settingsLayoutFor(599.dp))
        assertEquals(SettingsLayout.Compact, settingsLayoutFor(599.9f.dp))
    }

    @Test
    fun wideFromTheBreakpointUp() {
        assertEquals(SettingsLayout.Wide, settingsLayoutFor(890.dp))
        assertEquals(SettingsLayout.Compact, settingsLayoutFor(448.dp))
        assertEquals(SettingsLayout.Compact, settingsLayoutFor(0.dp))
    }

    @Test
    fun theListWidthIsAtMost320AndFortyPercent() {
        // 890 dp: 40 % = 356 dp, the cap of 320 dp wins.
        assertEquals(320.dp, settingsListWidth(890.dp))
        // 600 dp: 40 % = 240 dp, below the cap.
        assertEquals(240.dp, settingsListWidth(600.dp))
        // exactly where both are equal: 800 dp
        assertEquals(320.dp, settingsListWidth(800.dp))
        // a forced wide layout in a narrow window still takes 40 %
        assertEquals(160.dp, settingsListWidth(400.dp))
    }
}
