package com.novaredux.launcher.modes.eink

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Which devices the first run offers E-ink mode on (#27).
class EinkDevicesTest {

    @Test
    fun `e-paper makers are offered it, by maker or by brand`() {
        assertTrue(EinkDevices.likely("ONYX", "Onyx"))
        assertTrue(EinkDevices.likely("Onyx International", "BOOX"))
        assertTrue(EinkDevices.likely("Mudita", "Mudita"))
        assertTrue(EinkDevices.likely("Bigme", "bigme"))
        assertTrue(EinkDevices.likely("Boyue", "Likebook"))
        assertTrue(EinkDevices.likely("unknown", "Meebook"))
    }

    @Test
    fun `phones are not`() {
        assertFalse(EinkDevices.likely("Google", "google"))
        assertFalse(EinkDevices.likely("samsung", "samsung"))
        assertFalse(EinkDevices.likely("OnePlus", "OnePlus"))
        assertFalse(EinkDevices.likely(null, null))
    }
}
