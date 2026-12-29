package com.zenkit.phone.domain

import com.zenkit.phone.domain.format.PhoneNumber
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PhoneNumberTest {

    @Test
    fun normalizeKeepsLeadingPlusAndDigits() {
        assertEquals("+8613800138000", PhoneNumber.normalize("+86 138-0013-8000"))
        assertEquals("01012345678", PhoneNumber.normalize("(010) 1234-5678"))
        assertEquals("13800138000", PhoneNumber.normalize(" 138 0013 8000 "))
        assertEquals("", PhoneNumber.normalize("abc"))
        assertEquals("", PhoneNumber.normalize(""))
        assertEquals("", PhoneNumber.normalize("   "))
    }

    @Test
    fun digitsExtractsOnlyNumbers() {
        assertEquals("8613800138000", PhoneNumber.digits("+86 138 0013 8000"))
        assertEquals("", PhoneNumber.digits("+-() "))
        assertEquals("", PhoneNumber.digits(""))
    }

    @Test
    fun canonicalKeyStripsChinaCountryCode() {
        assertEquals("13800138000", PhoneNumber.canonicalKey("+8613800138000"))
        assertEquals("13800138000", PhoneNumber.canonicalKey("008613800138000"))
        assertEquals("13800138000", PhoneNumber.canonicalKey("8613800138000"))
        assertEquals("13800138000", PhoneNumber.canonicalKey("138 0013 8000"))
        assertEquals("14155550100", PhoneNumber.canonicalKey("+1 4155550100"))
        assertEquals("01012345678", PhoneNumber.canonicalKey("010-12345678"))
    }

    @Test
    fun canonicalKeyDoesNotStripShortOrNonChineseNumbers() {
        assertEquals("86", PhoneNumber.canonicalKey("86"))
        assertEquals("86123456789", PhoneNumber.canonicalKey("86123456789"))
        assertEquals("1234567890123456", PhoneNumber.canonicalKey("1234567890123456"))
        assertEquals("", PhoneNumber.canonicalKey("abc"))
    }

    @Test
    fun canonicalKeyStripsPartialChinaPrefixOnlyWithLeadingPlus() {
        assertEquals("138", PhoneNumber.canonicalKey("+86 138"))
        assertEquals("1", PhoneNumber.canonicalKey("+86 1"))
        assertEquals("13800138000", PhoneNumber.canonicalKey("+8613800138000"))
        assertEquals("86", PhoneNumber.canonicalKey("+86"))
        assertEquals("86", PhoneNumber.canonicalKey("86"))
        assertEquals("861", PhoneNumber.canonicalKey("861"))
    }

    @Test
    fun formatMobileLandlineAndInternational() {
        assertEquals("138 0013 8000", PhoneNumber.format("13800138000"))
        assertEquals("138 0013 8000", PhoneNumber.format("138-0013-8000"))
        assertEquals("+86 138 0013 8000", PhoneNumber.format("+8613800138000"))
        assertEquals("+86 138 0013 8000", PhoneNumber.format("+86 138 0013 8000"))
        assertEquals("010 1234 5678", PhoneNumber.format("010-12345678"))
        assertEquals("021 1234 5678", PhoneNumber.format("021-12345678"))
        assertEquals("0755 123 4567", PhoneNumber.format("0755-1234567"))
        assertEquals("+14155550100", PhoneNumber.format("+1 415-555-0100"))
    }

    @Test
    fun unknownNumberMinusOneIsNotSearchableOrDialable() {
        assertEquals("", PhoneNumber.canonicalKey("-1"))
        assertEquals("", PhoneNumber.canonicalKey("  -1 "))
        assertEquals("", PhoneNumber.dialTarget("-1"))
        assertFalse(PhoneNumber.canDial("-1"))
        assertFalse(PhoneNumber.canDial(" -1 "))
        assertFalse(PhoneNumber.isStandardLength("-1"))
    }

    @Test
    fun formatHandlesEightDigitAreaSubscriberAndCountryPrefixedLandline() {
        assertEquals("0755 1234 5678", PhoneNumber.format("0755-12345678"))
        assertEquals("010 123 4567", PhoneNumber.format("010-1234567"))
        assertEquals("+86 010 1234 5678", PhoneNumber.format("+86 010 1234 5678"))
    }

    @Test
    fun formatFallsBackToDigitsOrRawText() {
        assertEquals("888", PhoneNumber.format("内线888"))
        assertEquals("abc", PhoneNumber.format("abc"))
        assertEquals("", PhoneNumber.format("   "))
        assertEquals("10086", PhoneNumber.format("10086"))
    }

    @Test
    fun formatDialInputGroupsMobileProgressively() {
        assertEquals("", PhoneNumber.formatDialInput(""))
        assertEquals("1", PhoneNumber.formatDialInput("1"))
        assertEquals("138", PhoneNumber.formatDialInput("138"))
        assertEquals("138 0", PhoneNumber.formatDialInput("1380"))
        assertEquals("138 0013", PhoneNumber.formatDialInput("1380013"))
        assertEquals("138 0013 8000", PhoneNumber.formatDialInput("13800138000"))
        assertEquals("138001380001234", PhoneNumber.formatDialInput("138001380001234"))
        assertEquals("+86 138", PhoneNumber.formatDialInput("+86138"))
        assertEquals("+86 13", PhoneNumber.formatDialInput("+8613"))
        assertEquals("138 001", PhoneNumber.formatDialInput("138001"))
    }

    @Test
    fun formatDialInputKeepsCountryCodeAndUssd() {
        assertEquals("+86 138 0013 8000", PhoneNumber.formatDialInput("+8613800138000"))
        assertEquals("+86", PhoneNumber.formatDialInput("+86"))
        assertEquals("+1", PhoneNumber.formatDialInput("+1"))
        assertEquals("*100#", PhoneNumber.formatDialInput("*100#"))
        assertEquals("#31#", PhoneNumber.formatDialInput("#31#"))
        assertEquals("01012345678", PhoneNumber.formatDialInput("01012345678"))
    }

    @Test
    fun dialTargetKeepsUssdCharactersAndStripsSeparators() {
        assertEquals("13800138000", PhoneNumber.dialTarget("138 0013 8000"))
        assertEquals("+8613800138000", PhoneNumber.dialTarget("+86 138 0013 8000"))
        assertEquals("*100#", PhoneNumber.dialTarget("*100#"))
        assertEquals("**21*13800138000#", PhoneNumber.dialTarget(" **21*138 0013 8000# "))
        assertEquals("01012345678", PhoneNumber.dialTarget("(010) 1234-5678"))
        assertEquals("", PhoneNumber.dialTarget("abc"))
        assertEquals("", PhoneNumber.dialTarget("   "))
    }

    @Test
    fun canDialRequiresDigitOrStarPrefix() {
        assertTrue(PhoneNumber.canDial("123"))
        assertTrue(PhoneNumber.canDial("*100#"))
        assertTrue(PhoneNumber.canDial("abc123"))
        assertFalse(PhoneNumber.canDial(""))
        assertFalse(PhoneNumber.canDial("   "))
        assertFalse(PhoneNumber.canDial("abc"))
        assertFalse(PhoneNumber.canDial("++--"))
    }

    @Test
    fun isStandardLengthChecksCanonicalDigitCount() {
        assertFalse(PhoneNumber.isStandardLength("1234"))
        assertTrue(PhoneNumber.isStandardLength("12345"))
        assertTrue(PhoneNumber.isStandardLength("+86 138 0013 8000"))
        assertTrue(PhoneNumber.isStandardLength("123456789012345"))
        assertFalse(PhoneNumber.isStandardLength("1234567890123456"))
        assertFalse(PhoneNumber.isStandardLength("+86 138"))
        assertFalse(PhoneNumber.isStandardLength("abc"))
    }
}
