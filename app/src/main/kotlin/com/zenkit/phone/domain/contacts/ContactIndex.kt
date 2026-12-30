package com.zenkit.phone.domain.contacts

import com.zenkit.phone.domain.index.Pinyin
import com.zenkit.phone.domain.model.PhoneContact

/** 联系人分组：收藏分组置顶，其余按拼音首字母 A-Z 与 `#` 分组。 */
data class ContactSection(
    val title: String,
    val contacts: List<PhoneContact>,
)

/**
 * 联系人 A-Z 分组与索引计算（纯 Kotlin）：
 * 收藏联系人集中在顶部「收藏」分组并保留置顶星标，其余联系人按姓名首字符分为 A-Z 或 `#`。
 * 索引栏固定展示 A-Z 与 `#`，字母分组使用标题在扁平列表中的下标定位。
 */
object ContactIndex {

    const val FAVORITE_TITLE = "收藏"
    val LETTERS: List<Char> = ('A'..'Z') + '#'

    /** 姓名所属分组字母：拉丁字母取大写，汉字取拼音首字母，数字 / 符号 / 空白归入 `#`。 */
    fun letterOf(name: String): Char {
        val first = name.trim().firstOrNull() ?: return '#'
        if (first in 'A'..'Z') return first
        if (first in 'a'..'z') return first.uppercaseChar()
        if (!Pinyin.isCjk(first)) return '#'
        val initial = Pinyin.surnameInitialOf(name)
        return if (initial in 'A'..'Z') initial else '#'
    }

    /** 生成分组：收藏分组置顶，随后按 A-Z、`#` 顺序输出非空分组。 */
    fun sections(contacts: List<PhoneContact>): List<ContactSection> {
        if (contacts.isEmpty()) return emptyList()
        val sorted = ContactSearch.sort(contacts)
        val result = ArrayList<ContactSection>()
        val favorites = sorted.filter { it.starred }
        if (favorites.isNotEmpty()) {
            result.add(ContactSection(FAVORITE_TITLE, favorites))
        }
        val grouped = LETTERS.associateWith { mutableListOf<PhoneContact>() }
        for (contact in sorted) {
            if (contact.starred) continue
            grouped.getValue(letterOf(contact.name)).add(contact)
        }
        for (letter in LETTERS) {
            val list = grouped.getValue(letter)
            if (list.isNotEmpty()) {
                result.add(ContactSection(letter.toString(), list))
            }
        }
        return result
    }

    /** 每个分组标题对应的 LazyColumn 扁平下标（标题占 1 项，后跟该组联系人）。 */
    fun headerOffsets(sections: List<ContactSection>): Map<String, Int> = buildMap {
        var offset = 0
        for (section in sections) {
            put(section.title, offset)
            offset += 1 + section.contacts.size
        }
    }

    /** 字母分组标题在扁平列表中的下标；没有该字母分组或传入非索引标题时返回 -1。 */
    fun letterHeaderIndex(sections: List<ContactSection>, letter: Char): Int {
        val key = letter.uppercaseChar().toString()
        if (key.length != 1 || key[0] !in LETTERS) return -1
        return headerOffsets(sections)[key] ?: -1
    }

    /** 根据 LazyColumn 当前首项下标反查所属分组。 */
    fun sectionAt(sections: List<ContactSection>, itemIndex: Int): ContactSection? {
        if (itemIndex < 0) return null
        var offset = 0
        for (section in sections) {
            val end = offset + 1 + section.contacts.size
            if (itemIndex in offset until end) return section
            offset = end
        }
        return null
    }
}
