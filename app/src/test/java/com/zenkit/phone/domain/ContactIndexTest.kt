package com.zenkit.phone.domain

import com.zenkit.phone.domain.contacts.ContactIndex
import com.zenkit.phone.domain.model.PhoneContact
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ContactIndexTest {

    private fun contact(id: Long, name: String, starred: Boolean = false) =
        PhoneContact(id, name, "1360000000$id", starred = starred)

    @Test
    fun letterOfMapsChineseLatinAndFallbackSymbols() {
        assertEquals('Z', ContactIndex.letterOf("张三"))
        assertEquals('L', ContactIndex.letterOf("李四"))
        assertEquals('Z', ContactIndex.letterOf("曾明"))
        assertEquals('S', ContactIndex.letterOf("单英"))
        assertEquals('O', ContactIndex.letterOf("区明"))
        assertEquals('Q', ContactIndex.letterOf("仇华"))
        assertEquals('X', ContactIndex.letterOf("解军"))
        assertEquals('Y', ContactIndex.letterOf("乐英"))
        assertEquals('Y', ContactIndex.letterOf("尉迟明"))
        assertEquals('Z', ContactIndex.letterOf("張三"))
        assertEquals('L', ContactIndex.letterOf("劉德華"))
        assertEquals('X', ContactIndex.letterOf("鑫淼"))
        assertEquals('Y', ContactIndex.letterOf("鈺明"))
        assertEquals('A', ContactIndex.letterOf("阿一"))
        assertEquals('A', ContactIndex.letterOf("Alice"))
        assertEquals('B', ContactIndex.letterOf("  bob "))
        assertEquals('#', ContactIndex.letterOf("123"))
        assertEquals('#', ContactIndex.letterOf("#标签"))
        assertEquals('#', ContactIndex.letterOf("😀张三"))
        assertEquals('#', ContactIndex.letterOf("丂"))
        assertEquals('#', ContactIndex.letterOf(""))
        assertEquals('#', ContactIndex.letterOf("   "))
    }

    @Test
    fun sectionsPinFavoritesThenGroupByLetter() {
        val contacts = listOf(
            contact(1, "张三"),
            contact(2, "李四", starred = true),
            contact(3, "王五"),
            contact(4, "Alice"),
            contact(5, "bob", starred = true),
            contact(6, "赵四"),
            contact(7, "123"),
            contact(8, "阿一"),
        )
        val sections = ContactIndex.sections(contacts)
        // 收藏联系人只出现在置顶「收藏」分组，不再重复进入字母分组。
        assertEquals(
            listOf("收藏", "A", "W", "Z", "#"),
            sections.map { it.title },
        )
        assertEquals(listOf("bob", "李四"), sections[0].contacts.map { it.name })
        assertEquals(listOf("Alice", "阿一"), sections[1].contacts.map { it.name })
        assertEquals(listOf("王五"), sections[2].contacts.map { it.name })
        assertEquals(listOf("张三", "赵四"), sections[3].contacts.map { it.name })
        assertEquals(listOf("123"), sections[4].contacts.map { it.name })
    }

    @Test
    fun sectionsHandleEmptyAllFavoritesAndDuplicateLetters() {
        assertTrue(ContactIndex.sections(emptyList()).isEmpty())

        val allFavorites = listOf(
            contact(1, "张三", starred = true),
            contact(2, "李四", starred = true),
        )
        val favoriteOnly = ContactIndex.sections(allFavorites)
        assertEquals(listOf("收藏"), favoriteOnly.map { it.title })
        assertEquals(listOf("李四", "张三"), favoriteOnly.single().contacts.map { it.name })

        val sameLetter = ContactIndex.sections(
            listOf(contact(1, "张三"), contact(2, "赵四"), contact(3, "周七")),
        )
        assertEquals(listOf("Z"), sameLetter.map { it.title })
        // 首字母同为 Z 时按姓名排序：周 < 张 < 赵。
        assertEquals(listOf("周七", "张三", "赵四"), sameLetter.single().contacts.map { it.name })
    }

    @Test
    fun headerOffsetsAndLetterHeaderIndexMapFlatPositions() {
        val contacts = listOf(
            contact(1, "张三"),
            contact(2, "李四", starred = true),
            contact(3, "王五"),
            contact(4, "Alice"),
            contact(5, "bob", starred = true),
            contact(6, "赵四"),
            contact(7, "123"),
            contact(8, "阿一"),
        )
        val sections = ContactIndex.sections(contacts)
        assertEquals(
            mapOf("收藏" to 0, "A" to 3, "W" to 6, "Z" to 8, "#" to 11),
            ContactIndex.headerOffsets(sections),
        )
        assertEquals(3, ContactIndex.letterHeaderIndex(sections, 'A'))
        assertEquals(3, ContactIndex.letterHeaderIndex(sections, 'a'))
        assertEquals(11, ContactIndex.letterHeaderIndex(sections, '#'))
        assertEquals(-1, ContactIndex.letterHeaderIndex(sections, 'C'))
        assertEquals(-1, ContactIndex.letterHeaderIndex(sections, '★'))
        assertEquals(-1, ContactIndex.letterHeaderIndex(emptyList(), 'A'))
    }

    @Test
    fun sectionAtResolvesFlatItemIndex() {
        val sections = ContactIndex.sections(
            listOf(
                contact(1, "张三"),
                contact(2, "李四", starred = true),
                contact(3, "Alice"),
            ),
        )
        // 收藏标题 0、李四 1、A 标题 2、Alice 3、Z 标题 4、张三 5。
        assertEquals("收藏", ContactIndex.sectionAt(sections, 0)?.title)
        assertEquals("收藏", ContactIndex.sectionAt(sections, 1)?.title)
        assertEquals("A", ContactIndex.sectionAt(sections, 2)?.title)
        assertEquals("A", ContactIndex.sectionAt(sections, 3)?.title)
        assertEquals("Z", ContactIndex.sectionAt(sections, 4)?.title)
        assertEquals("Z", ContactIndex.sectionAt(sections, 5)?.title)
        assertNull(ContactIndex.sectionAt(sections, 6))
        assertNull(ContactIndex.sectionAt(sections, -1))
        assertNull(ContactIndex.sectionAt(emptyList(), 0))
    }
}
