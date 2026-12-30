package com.zenkit.phone.domain

import com.zenkit.phone.domain.dialer.QuickDial
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class QuickDialTest {

    @Test
    fun slotsAndTitlesCoverOneToNineWithVoicemailFirst() {
        assertEquals(('1'..'9').toList(), QuickDial.SLOTS)
        assertTrue(QuickDial.isSlot('1'))
        assertTrue(QuickDial.isSlot('9'))
        assertFalse(QuickDial.isSlot('0'))
        assertFalse(QuickDial.isSlot('*'))
        assertFalse(QuickDial.isSlot('#'))
        assertEquals("语音信箱", QuickDial.title('1'))
        assertEquals("快速拨号 2", QuickDial.title('2'))
        assertEquals("快速拨号 9", QuickDial.title('9'))
    }

    @Test
    fun normalizeAcceptsFormattedNumbersAndShortCodes() {
        assertEquals("13800138000", QuickDial.normalize(" 138 0013 8000 "))
        assertEquals("+8613800138000", QuickDial.normalize("+86 138-0013-8000"))
        assertEquals("01012345678", QuickDial.normalize("(010) 1234-5678"))
        assertEquals("10086", QuickDial.normalize("10086"))
        assertEquals("110", QuickDial.normalize("110"))
    }

    @Test
    fun normalizeRejectsInvalidValues() {
        assertNull(QuickDial.normalize(""))
        assertNull(QuickDial.normalize("   "))
        assertNull(QuickDial.normalize("abc"))
        assertNull(QuickDial.normalize("138abc"))
        assertNull(QuickDial.normalize("*100#"))
        assertNull(QuickDial.normalize("138#"))
        assertNull(QuickDial.normalize("-1"))
        assertNull(QuickDial.normalize(" -1 "))
        assertNull(QuickDial.normalize("++138"))
        assertNull(QuickDial.normalize("123456789012345678901"))
    }
}
