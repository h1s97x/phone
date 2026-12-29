package com.zenkit.phone.domain

import com.zenkit.phone.domain.dialer.DialMatcher
import com.zenkit.phone.domain.model.PhoneContact
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DialMatcherTest {

    private val contacts = listOf(
        PhoneContact(1, "张三", "13800138000"),
        PhoneContact(2, "李四", "13912345678"),
        PhoneContact(3, "王五", "010-12345678"),
        PhoneContact(4, "Alice", "18600001111"),
        PhoneContact(5, "张三丰", "13700000000"),
    )

    @Test
    fun emptyOrNonNumericInputReturnsNoMatches() {
        assertTrue(DialMatcher.match(contacts, "").isEmpty())
        assertTrue(DialMatcher.match(contacts, "   ").isEmpty())
        assertTrue(DialMatcher.match(contacts, "*#").isEmpty())
    }

    @Test
    fun unknownNumberInputNeverMatchesContacts() {
        assertTrue(DialMatcher.match(contacts, "-1").isEmpty())
        assertTrue(DialMatcher.match(contacts, " -1 ").isEmpty())
    }

    @Test
    fun numberPrefixMatchesComeFirst() {
        val result = DialMatcher.match(contacts, "138")
        assertEquals(listOf("张三"), result.map { it.name })
    }

    @Test
    fun numberContainsMatchesFollowPrefixMatches() {
        val result = DialMatcher.match(contacts, "0013")
        assertEquals(listOf("张三"), result.map { it.name })
        val broad = DialMatcher.match(contacts, "000")
        assertEquals(listOf("张三", "Alice", "张三丰"), broad.map { it.name })
    }

    @Test
    fun countryCodeInputMatchesNumber() {
        val result = DialMatcher.match(contacts, "+8613800138000")
        assertEquals(listOf("张三"), result.map { it.name })
        val stored = listOf(PhoneContact(6, "赵六", "+86 13812345678"))
        assertEquals(listOf("赵六"), DialMatcher.match(stored, "13812").map { it.name })
        // 拨号盘输入到一半的 +86 前缀也应命中本地号码。
        assertEquals(listOf("张三"), DialMatcher.match(contacts, "+86 138").map { it.name })
        assertEquals(listOf("张三"), DialMatcher.match(contacts, "+86138").map { it.name })
        assertEquals(listOf("李四"), DialMatcher.match(contacts, "+86 139123").map { it.name })
    }

    @Test
    fun t9MatchesPinyinInitials() {
        assertEquals(listOf("张三", "张三丰"), DialMatcher.match(contacts, "97").map { it.name })
        assertEquals(listOf("李四"), DialMatcher.match(contacts, "57").map { it.name })
        assertEquals(listOf("王五"), DialMatcher.match(contacts, "99").map { it.name })
        assertEquals(listOf("Alice"), DialMatcher.match(contacts, "254").map { it.name })
    }

    @Test
    fun digitsZeroAndOneAreNotT9Eligible() {
        // 含 0/1 时只按号码匹配，不把 0/1 当作 T9 数字。
        val result = DialMatcher.match(contacts, "10")
        assertEquals(listOf("王五"), result.map { it.name })
    }

    @Test
    fun numberMatchesRankBeforeT9Matches() {
        // 「54」既命中号码中的 54（李四 13912345678 含 54），也命中 T9（李四 LS=57 不含 54）；
        // 用「57」验证 T9，用「1234」验证号码包含。
        val result = DialMatcher.match(contacts, "1234")
        assertEquals(listOf("李四", "王五"), result.map { it.name })
    }

    @Test
    fun t9PrefixRanksBeforeNumberContains() {
        val list = contacts + PhoneContact(6, "李七", "13970000000")
        val result = DialMatcher.match(list, "97")
        // 张三 / 张三丰 的 T9 前缀命中排在号码包含 97 的李七之前。
        assertEquals(listOf("张三", "张三丰", "李七"), result.map { it.name })
    }

    @Test
    fun t9SubstringMatchesAfterPrefixAndNumberContains() {
        val result = DialMatcher.match(contacts, "5")
        // 李四：T9 前缀 57；王五：号码包含 5；Alice：T9 子串 25423 包含 5。
        assertEquals(listOf("李四", "王五", "Alice"), result.map { it.name })
    }

    @Test
    fun limitCapsResultSize() {
        assertEquals(1, DialMatcher.match(contacts, "1", limit = 1).size)
        assertTrue(DialMatcher.match(contacts, "1", limit = 0).isEmpty())
        assertTrue(DialMatcher.match(contacts, "1", limit = -3).isEmpty())
    }

    @Test
    fun contactMatchingNumberAndT9AppearsOnlyOnce() {
        val list = listOf(PhoneContact(1, "张三", "13970000000"))
        assertEquals(listOf("张三"), DialMatcher.match(list, "97").map { it.name })
    }

    @Test
    fun matchIgnoresSurroundingAndInternalSeparators() {
        assertEquals(listOf("张三"), DialMatcher.match(contacts, " 138 ").map { it.name })
        assertEquals(listOf("张三"), DialMatcher.match(contacts, "138 0013").map { it.name })
        assertEquals(listOf("张三"), DialMatcher.match(contacts, "138-0013-8000").map { it.name })
    }

    @Test
    fun matchesSecondaryNumbersOfContact() {
        val list = listOf(
            PhoneContact(1, "张三", "13800138000", listOf("13800138000", "010-88886666")),
            PhoneContact(2, "李四", "13912345678"),
        )
        assertEquals(listOf("张三"), DialMatcher.match(list, "8888").map { it.name })
        assertEquals(listOf("张三"), DialMatcher.match(list, "138").map { it.name })
    }

    @Test
    fun t9KeyMapping() {
        assertEquals("97", DialMatcher.t9Key("张三"))
        assertEquals("973", DialMatcher.t9Key("张三丰"))
        assertEquals("57", DialMatcher.t9Key("李四"))
        assertEquals("99", DialMatcher.t9Key("王五"))
        assertEquals("25423", DialMatcher.t9Key("Alice"))
        assertEquals("", DialMatcher.t9Key("13800138000"))
        assertEquals("", DialMatcher.t9Key(""))
    }
}
