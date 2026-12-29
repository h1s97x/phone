package com.zenkit.phone.domain.contacts

import com.zenkit.phone.domain.format.PhoneNumber
import com.zenkit.phone.domain.index.Pinyin
import com.zenkit.phone.domain.model.PhoneContact

/** 联系人页的快速搜索与排序：姓名子串、拼音首字母前缀、号码片段。 */
object ContactSearch {

    fun filter(contacts: List<PhoneContact>, query: String): List<PhoneContact> {
        val q = query.trim()
        if (q.isEmpty()) return sort(contacts)
        val upper = q.uppercase()
        val lower = q.lowercase()
        val hasLetters = q.any { it in 'A'..'Z' || it in 'a'..'z' }
        val qDigits = q.filter { it.isDigit() }
        val qKey = if (qDigits.isEmpty()) "" else PhoneNumber.canonicalKey(qDigits)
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
