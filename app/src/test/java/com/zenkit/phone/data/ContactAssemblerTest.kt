package com.zenkit.phone.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ContactAssemblerTest {

    @Test
    fun assembleGroupsRowsByContactAndPrefersPrimaryNumber() {
        val rows = listOf(
            RawPhoneRow(1, "张三", "13800138000", isPrimary = false),
            RawPhoneRow(1, "张三", "010-12345678", isPrimary = true),
            RawPhoneRow(1, "张三", "13900000000", isPrimary = false),
            RawPhoneRow(2, "李四", "13912345678", isPrimary = false),
        )
        val contacts = ContactAssembler.assemble(rows)
        assertEquals(listOf(1L, 2L), contacts.map { it.id })
        assertEquals("张三", contacts[0].name)
        assertEquals("010-12345678", contacts[0].number)
        assertEquals(
            listOf("010-12345678", "13800138000", "13900000000"),
            contacts[0].numbers,
        )
        assertEquals("13912345678", contacts[1].number)
        assertEquals(listOf("13912345678"), contacts[1].numbers)
    }

    @Test
    fun assembleDeduplicatesNumbersByCanonicalKey() {
        val rows = listOf(
            RawPhoneRow(1, "张三", "13800138000", isPrimary = false),
            RawPhoneRow(1, "张三", "+86 138 0013 8000", isPrimary = true),
            RawPhoneRow(1, "张三", "010-12345678", isPrimary = false),
            RawPhoneRow(1, "张三", "01012345678", isPrimary = false),
        )
        val contact = ContactAssembler.assemble(rows).single()
        assertEquals("+86 138 0013 8000", contact.number)
        assertEquals(listOf("+86 138 0013 8000", "010-12345678"), contact.numbers)
    }

    @Test
    fun assembleKeepsFirstNumberWhenNoRowIsPrimary() {
        val rows = listOf(
            RawPhoneRow(1, "张三", "13800138000", isPrimary = false),
            RawPhoneRow(1, "张三", "13900000000", isPrimary = false),
        )
        assertEquals("13800138000", ContactAssembler.assemble(rows).single().number)
    }

    @Test
    fun assembleSkipsBlankAndNonDigitNumbers() {
        val rows = listOf(
            RawPhoneRow(1, "张三", null, isPrimary = false),
            RawPhoneRow(1, "张三", "   ", isPrimary = false),
            RawPhoneRow(1, "张三", "abc", isPrimary = false),
            RawPhoneRow(2, "李四", "13912345678", isPrimary = false),
            RawPhoneRow(3, null, "   ", isPrimary = false),
        )
        val contacts = ContactAssembler.assemble(rows)
        assertEquals(listOf(2L), contacts.map { it.id })
        assertEquals("李四", contacts.single().name)
    }

    @Test
    fun assembleFillsBlankNameFromLaterRowOrFallsBackToFormattedNumber() {
        val rows = listOf(
            RawPhoneRow(1, "   ", "13800138000", isPrimary = false),
            RawPhoneRow(1, " 张三 ", "13900000000", isPrimary = false),
            RawPhoneRow(2, null, "13912345678", isPrimary = false),
        )
        val contacts = ContactAssembler.assemble(rows)
        assertEquals("张三", contacts[0].name)
        assertEquals("13800138000", contacts[0].number)
        assertEquals("139 1234 5678", contacts[1].name)
    }

    @Test
    fun assembleFallsBackToFormattedNumberWhenNameMissing() {
        val rows = listOf(RawPhoneRow(5, "", "+86 138 0013 8000", isPrimary = true))
        val contact = ContactAssembler.assemble(rows).single()
        assertEquals("+86 138 0013 8000", contact.name)
        assertEquals("+86 138 0013 8000", contact.number)
    }

    @Test
    fun assembleMarksContactStarredWhenAnyRowIsStarred() {
        val rows = listOf(
            RawPhoneRow(1, "张三", "13800138000", isPrimary = false, isStarred = false),
            RawPhoneRow(1, "张三", "13900000000", isPrimary = false, isStarred = true),
            RawPhoneRow(2, "李四", "13912345678", isPrimary = false, isStarred = false),
        )
        val contacts = ContactAssembler.assemble(rows)
        assertEquals(listOf(true, false), contacts.map { it.starred })
    }

    @Test
    fun assembleTakesFirstNonBlankPhotoThumbnailUri() {
        val rows = listOf(
            RawPhoneRow(1, "张三", "13800138000", isPrimary = false, photoThumbnailUri = null),
            RawPhoneRow(1, "张三", "13900000000", isPrimary = false, photoThumbnailUri = " content://com.android.contacts/contacts/1/photo "),
            RawPhoneRow(1, "张三", "010-12345678", isPrimary = true, photoThumbnailUri = "content://com.android.contacts/contacts/1/photo2"),
            RawPhoneRow(2, "李四", "13912345678", isPrimary = false, photoThumbnailUri = "   "),
        )
        val contacts = ContactAssembler.assemble(rows)
        assertEquals("content://com.android.contacts/contacts/1/photo", contacts[0].photoUri)
        assertEquals(null, contacts[1].photoUri)
    }

    @Test
    fun assembleTakesFirstNonBlankLookupKey() {
        val rows = listOf(
            RawPhoneRow(1, "张三", "13800138000", isPrimary = false, lookupKey = null),
            RawPhoneRow(1, "张三", "13900000000", isPrimary = false, lookupKey = " 0r1-abc "),
            RawPhoneRow(1, "张三", "010-12345678", isPrimary = true, lookupKey = "other-key"),
            RawPhoneRow(2, "李四", "13912345678", isPrimary = false, lookupKey = "   "),
        )
        val contacts = ContactAssembler.assemble(rows)
        assertEquals("0r1-abc", contacts[0].lookupKey)
        assertEquals(null, contacts[1].lookupKey)
    }

    @Test
    fun assembleEmptyReturnsEmpty() {
        assertTrue(ContactAssembler.assemble(emptyList()).isEmpty())
    }

    @Test
    fun assemblePreservesFirstAppearanceOrderOfContacts() {
        val rows = listOf(
            RawPhoneRow(2, "李四", "13912345678", isPrimary = false),
            RawPhoneRow(1, "张三", "13800138000", isPrimary = false),
            RawPhoneRow(2, "李四", "010-12345678", isPrimary = false),
        )
        assertEquals(listOf(2L, 1L), ContactAssembler.assemble(rows).map { it.id })
    }

    @Test
    fun assembleSkipsUnknownMinusOneNumberRowsIncludingPrimary() {
        val rows = listOf(
            RawPhoneRow(1, "张三", "-1", isPrimary = true),
            RawPhoneRow(1, "张三", "   -1 ", isPrimary = false),
            RawPhoneRow(1, "张三", "13800138000", isPrimary = false),
            RawPhoneRow(2, "李四", "-1", isPrimary = true),
        )
        val contacts = ContactAssembler.assemble(rows)
        assertEquals(listOf(1L), contacts.map { it.id })
        assertEquals("13800138000", contacts.single().number)
        assertEquals(listOf("13800138000"), contacts.single().numbers)
    }

    @Test
    fun assembleKeepsFirstPrimaryRowWhenMultipleRowsMarkedPrimary() {
        val rows = listOf(
            RawPhoneRow(1, "张三", "13800138000", isPrimary = true),
            RawPhoneRow(1, "张三", "13900000000", isPrimary = true),
        )
        val contact = ContactAssembler.assemble(rows).single()
        assertEquals("13800138000", contact.number)
        assertEquals(listOf("13800138000", "13900000000"), contact.numbers)
    }
}
