package com.zenkit.phone.domain

import com.zenkit.phone.domain.dialer.DialKeypad
import com.zenkit.phone.domain.dialer.DialerInput
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DialerInputTest {

    @Test
    fun keypadLayoutMatchesClassicPhone() {
        assertEquals(4, DialKeypad.ROWS.size)
        assertTrue(DialKeypad.ROWS.all { it.size == 3 })
        val keys = DialKeypad.ROWS.flatten()
        assertEquals(12, keys.size)
        assertEquals("ABC", keys.first { it.digit == '2' }.letters)
        assertEquals("PQRS", keys.first { it.digit == '7' }.letters)
        assertEquals("WXYZ", keys.first { it.digit == '9' }.letters)
        assertEquals("+", keys.first { it.digit == '0' }.letters)
        assertTrue(keys.first { it.digit == '1' }.letters.isEmpty())
    }

    @Test
    fun appendAcceptsOnlyDialKeys() {
        assertEquals("1", DialerInput.append("", '1'))
        assertEquals("1*#0", DialerInput.append("1*#", '0'))
        assertEquals("1", DialerInput.append("1", 'a'))
        assertEquals("1", DialerInput.append("1", ' '))
        assertEquals("1", DialerInput.append("1", '+'))
    }

    @Test
    fun appendRespectsMaxLength() {
        val full = "1".repeat(DialerInput.MAX_LENGTH)
        assertEquals(full, DialerInput.append(full, '2'))
        val almost = "1".repeat(DialerInput.MAX_LENGTH - 1)
        assertEquals(DialerInput.MAX_LENGTH, DialerInput.append(almost, '2').length)
    }

    @Test
    fun longPressZeroInsertsPlusOnlyWhenEmpty() {
        assertEquals("+", DialerInput.longPressZero(""))
        assertEquals("1380", DialerInput.longPressZero("138"))
        assertEquals("+0", DialerInput.longPressZero("+"))
        val full = "1".repeat(DialerInput.MAX_LENGTH)
        assertEquals(full, DialerInput.longPressZero(full))
    }

    @Test
    fun backspaceAndClear() {
        assertEquals("138", DialerInput.backspace("1380"))
        assertEquals("", DialerInput.backspace("1"))
        assertEquals("", DialerInput.backspace(""))
        assertEquals("", DialerInput.clear())
    }

    @Test
    fun isDialKeyAndCanDial() {
        assertTrue(DialerInput.isDialKey('0'))
        assertTrue(DialerInput.isDialKey('9'))
        assertTrue(DialerInput.isDialKey('*'))
        assertTrue(DialerInput.isDialKey('#'))
        assertFalse(DialerInput.isDialKey('+'))
        assertFalse(DialerInput.isDialKey('a'))

        assertTrue(DialerInput.canDial("13800138000"))
        assertTrue(DialerInput.canDial("*100#"))
        assertFalse(DialerInput.canDial(""))
        assertFalse(DialerInput.canDial("#"))
    }

    @Test
    fun pastedNumberAcceptsFormattedPhoneNumbersOnly() {
        assertEquals("13800138000", DialerInput.pastedNumber("13800138000"))
        assertEquals("13800138000", DialerInput.pastedNumber(" 138 0013 8000 "))
        assertEquals("+8613800138000", DialerInput.pastedNumber(" +86 138-0013-8000 "))
        assertEquals("01088886666", DialerInput.pastedNumber("(010) 8888-6666"))
        assertEquals("008613800138000", DialerInput.pastedNumber("0086 138 0013 8000"))

        assertNull(DialerInput.pastedNumber(""))
        assertNull(DialerInput.pastedNumber("   "))
        assertNull(DialerInput.pastedNumber("+"))
        assertNull(DialerInput.pastedNumber("1234"))
        assertNull(DialerInput.pastedNumber("1380013800012345"))
        assertNull(DialerInput.pastedNumber("13800138000."))
        assertNull(DialerInput.pastedNumber("abc13800138000"))
        assertNull(DialerInput.pastedNumber("电话 13800138000"))
        assertNull(DialerInput.pastedNumber("13800138000\n13900139000"))
        assertNull(DialerInput.pastedNumber("*100#"))
    }

    @Test
    fun overLongInputIsLeftUntouchedAndBackspaceRemovesLastChar() {
        val over = "1".repeat(DialerInput.MAX_LENGTH + 3)
        assertEquals(over, DialerInput.append(over, '2'))
        assertEquals(over, DialerInput.longPressZero(over))
        assertEquals(over.dropLast(1), DialerInput.backspace(over))
        assertEquals("", DialerInput.backspace("+"))
    }
}
