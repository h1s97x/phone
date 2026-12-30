package com.zenkit.phone.domain

import com.zenkit.phone.domain.contacts.ContactSearch
import com.zenkit.phone.domain.model.PhoneContact
import kotlin.test.Test
import kotlin.test.assertEquals

class ContactSearchTest {

    private val contacts = listOf(
        PhoneContact(1, "张三", "13800138000"),
        PhoneContact(2, "李四", "13912345678"),
        PhoneContact(3, "王五", "010-12345678"),
        PhoneContact(4, "Alice", "18600001111"),
        PhoneContact(5, "bob", "13700000000"),
    )

    @Test
    fun emptyQueryReturnsSortedContacts() {
        assertEquals(
            listOf("Alice", "bob", "李四", "王五", "张三"),
            ContactSearch.filter(contacts, "").map { it.name },
        )
        assertEquals(
            listOf("Alice", "bob", "李四", "王五", "张三"),
            ContactSearch.filter(contacts, "   ").map { it.name },
        )
    }

    @Test
    fun searchByNameSubstring() {
        assertEquals(listOf("张三"), ContactSearch.filter(contacts, "张").map { it.name })
        assertEquals(listOf("Alice"), ContactSearch.filter(contacts, "LIC").map { it.name })
    }

    @Test
    fun searchByPinyinInitialsPrefix() {
        assertEquals(listOf("张三"), ContactSearch.filter(contacts, "zs").map { it.name })
        assertEquals(listOf("张三"), ContactSearch.filter(contacts, "ZS").map { it.name })
        assertEquals(listOf("李四"), ContactSearch.filter(contacts, "ls").map { it.name })
        assertEquals(listOf("王五"), ContactSearch.filter(contacts, "ww").map { it.name })
    }

    @Test
    fun searchBySurnamePolyphonePinyinAndInitials() {
        val list = listOf(
            PhoneContact(1, "曾明", "13600000001"),
            PhoneContact(2, "单英", "13600000002"),
            PhoneContact(3, "尉迟明", "13600000003"),
        )
        assertEquals(listOf("曾明"), ContactSearch.filter(list, "zm").map { it.name })
        assertEquals(listOf("曾明"), ContactSearch.filter(list, "zeng").map { it.name })
        assertEquals(listOf("单英"), ContactSearch.filter(list, "sy").map { it.name })
        assertEquals(listOf("单英"), ContactSearch.filter(list, "shan").map { it.name })
        assertEquals(listOf("尉迟明"), ContactSearch.filter(list, "ycm").map { it.name })
        assertEquals(listOf("尉迟明"), ContactSearch.filter(list, "yuchi").map { it.name })
        assertEquals(emptyList(), ContactSearch.filter(list, "ceng").map { it.name })
    }

    @Test
    fun searchByTraditionalAndRareCharacterPinyin() {
        val list = listOf(
            PhoneContact(1, "張三", "13600000001"),
            PhoneContact(2, "鑫淼", "13600000002"),
            PhoneContact(3, "鈺明", "13600000003"),
        )
        assertEquals(listOf("張三"), ContactSearch.filter(list, "zs").map { it.name })
        assertEquals(listOf("張三"), ContactSearch.filter(list, "zhang").map { it.name })
        assertEquals(listOf("鑫淼"), ContactSearch.filter(list, "xm").map { it.name })
        assertEquals(listOf("鑫淼"), ContactSearch.filter(list, "xinmiao").map { it.name })
        assertEquals(listOf("鈺明"), ContactSearch.filter(list, "ym").map { it.name })
        assertEquals(listOf("鈺明"), ContactSearch.filter(list, "yuming").map { it.name })
    }

    @Test
    fun searchByFullPinyinPrefix() {
        assertEquals(listOf("张三"), ContactSearch.filter(contacts, "zhangsan").map { it.name })
        assertEquals(listOf("张三"), ContactSearch.filter(contacts, "zhang").map { it.name })
        assertEquals(listOf("张三"), ContactSearch.filter(contacts, "ZhangSan").map { it.name })
        assertEquals(listOf("李四"), ContactSearch.filter(contacts, "lisi").map { it.name })
        assertEquals(listOf("王五"), ContactSearch.filter(contacts, "wangw").map { it.name })
        // 全拼只做前缀匹配，中间片段不命中。
        assertEquals(emptyList(), ContactSearch.filter(contacts, "angsan").map { it.name })
    }

    @Test
    fun searchByPinyinIgnoresWhitespaceInQuery() {
        assertEquals(listOf("张三"), ContactSearch.filter(contacts, "zhang san").map { it.name })
        assertEquals(listOf("张三"), ContactSearch.filter(contacts, "Zhang San").map { it.name })
        assertEquals(listOf("张三"), ContactSearch.filter(contacts, "z s").map { it.name })
        assertEquals(listOf("李四"), ContactSearch.filter(contacts, " l i s i ").map { it.name })
    }

    @Test
    fun searchByNumberFragment() {
        assertEquals(listOf("张三"), ContactSearch.filter(contacts, "138").map { it.name })
        assertEquals(listOf("张三"), ContactSearch.filter(contacts, "0013").map { it.name })
        assertEquals(listOf("李四", "王五"), ContactSearch.filter(contacts, "1234").map { it.name })
        // 输入带 +86 前缀（含未输完）也能命中本地号码。
        assertEquals(listOf("张三"), ContactSearch.filter(contacts, "+86 138 0013 8000").map { it.name })
        assertEquals(listOf("张三"), ContactSearch.filter(contacts, "+86 138").map { it.name })
        assertEquals(listOf("李四"), ContactSearch.filter(contacts, "+86 139").map { it.name })
    }

    @Test
    fun searchMatchesAnyNumberOfContact() {
        val multi = listOf(
            PhoneContact(1, "张三", "13800138000", listOf("13800138000", "010-88886666")),
            PhoneContact(2, "李四", "13912345678"),
        )
        assertEquals(listOf("张三"), ContactSearch.filter(multi, "8888").map { it.name })
        assertEquals(listOf("张三"), ContactSearch.filter(multi, "138").map { it.name })
        assertEquals(emptyList(), ContactSearch.filter(multi, "9999").map { it.name })
    }

    @Test
    fun noMatchReturnsEmpty() {
        assertEquals(emptyList(), ContactSearch.filter(contacts, "zzz"))
        assertEquals(emptyList(), ContactSearch.filter(contacts, "99999"))
    }

    @Test
    fun unknownNumberQueryMinusOneDoesNotMatchContacts() {
        assertEquals(emptyList(), ContactSearch.filter(contacts, "-1"))
        assertEquals(emptyList(), ContactSearch.filter(contacts, " -1 "))
    }

    @Test
    fun sortPlacesStarredContactsFirst() {
        val list = listOf(
            PhoneContact(1, "张三", "13600000001"),
            PhoneContact(2, "李四", "13600000002", starred = true),
            PhoneContact(3, "Alice", "13600000003"),
            PhoneContact(4, "bob", "13600000004", starred = true),
        )
        assertEquals(
            listOf("bob", "李四", "Alice", "张三"),
            ContactSearch.sort(list).map { it.name },
        )
        assertEquals(
            listOf("bob", "李四", "Alice", "张三"),
            ContactSearch.filter(list, "").map { it.name },
        )
        assertEquals(
            listOf("bob", "李四", "Alice", "张三"),
            ContactSearch.filter(list, "136").map { it.name },
        )
    }

    @Test
    fun sortIsStableByInitialsThenName() {
        // 张三、赵四首字母同为 ZS，按姓名排序：张在赵前。
        val list = listOf(
            PhoneContact(1, "赵四", "13600000001"),
            PhoneContact(2, "张三", "13600000002"),
            PhoneContact(3, "阿一", "13600000003"),
        )
        assertEquals(listOf("阿一", "张三", "赵四"), ContactSearch.sort(list).map { it.name })
    }
}
