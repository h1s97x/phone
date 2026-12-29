package com.zenkit.phone.domain.contacts

import com.zenkit.phone.domain.format.PhoneNumber
import com.zenkit.phone.domain.index.Pinyin
import com.zenkit.phone.domain.model.PhoneContact

/** 联系人页的快速搜索与排序：姓名子串、拼音首字母前缀、号码片段。 */
object ContactSearch {

    fun filter(contacts: List<PhoneContact>, query: String): List<PhoneContact> {
        val q = query.trim()
        if (q.isEmpty()) return sort(contacts)
        // 拼音查询允许带空格（如「zhang san」「z s」），比对时去掉空白。
        val pinyinQuery = q.filterNot { it.isWhitespace() }
        val upper = pinyinQuery.uppercase()
        val lower = pinyinQuery.lowercase()
        val hasLetters = upper.any { it in 'A'..'Z' }
        val qDigits = q.filter { it.isDigit() }
        val qKey = if (qDigits.isEmpty()) "" else PhoneNumber.canonicalKey(q)
        return sort(
            contacts.filter { contact ->
                contact.name.contains(q, ignoreCase = true) ||
                    Pinyin.initials(contact.name).startsWith(upper) ||
                    (hasLetters && Pinyin.fullPinyin(contact.name).startsWith(lower)) ||
                    (qKey.isNotEmpty() && contact.allNumbers().any { PhoneNumber.canonicalKey(it).contains(qKey) })
            },
        )
    }

    /** 收藏联系人置顶，其余按姓名拼音首字母、姓名稳定排序。 */
    fun sort(contacts: List<PhoneContact>): List<PhoneContact> =
        contacts.sortedWith(
            compareBy({ !it.starred }, { Pinyin.initials(it.name) }, { it.name }),
        )

    private fun PhoneContact.allNumbers(): List<String> = numbers.ifEmpty { listOf(number) }
}
