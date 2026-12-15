package de.adv990de.obd2.report

import org.junit.Assert.assertEquals
import org.junit.Test

class PhoneNameTest {
    @Test fun `manufacturer and model make one name`() = assertEquals("Google Pixel 8 Pro", phoneName("Google", "Pixel 8 Pro"))

    @Test fun `a model that already starts with the manufacturer is not doubled`() =
        assertEquals("HUAWEI P30", phoneName("HUAWEI", "HUAWEI P30"))

    @Test fun `the comparison ignores case`() = assertEquals("samsung SM-S911B", phoneName("Samsung", "samsung SM-S911B"))

    @Test fun `a missing model or manufacturer still gives a name`() {
        assertEquals("Google", phoneName("Google", ""))
        assertEquals("Pixel", phoneName("", "Pixel"))
        assertEquals("unknown", phoneName("", ""))
    }
}
