package com.zenkit.phone.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PhoneUiStateTest {

    @Test
    fun missedBadgeTextHidesZeroAndCapsAtNinetyNinePlus() {
        assertNull(missedBadgeText(-1))
        assertNull(missedBadgeText(0))
        assertEquals("1", missedBadgeText(1))
        assertEquals("9", missedBadgeText(9))
        assertEquals("99", missedBadgeText(99))
        assertEquals("99+", missedBadgeText(100))
        assertEquals("99+", missedBadgeText(1234))
    }
}
