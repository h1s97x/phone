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
        val qDigits = q.filter { it.isDigit() }
        val qKey = if (qDigits.isEmpty()) "" else PhoneNumber.canonicalKey(qDigits)
        return sort(
            contacts.filter { contact ->
                contact.name.contains(q, ignoreCase = true) ||
                    Pinyin.initials(contact.name).startsWith(upper) ||
                    (qKey.isNotEmpty() && contact.allNumbers().any { PhoneNumber.canonicalKey(it).contains(qKey) })
            },
        )
    }

    /** 按姓名拼音首字母稳定排序，便于在列表中按读音快速定位。 */
    fun sort(contacts: List<PhoneContact>): List<PhoneContact> =
        contacts.sortedWith(compareBy({ Pinyin.initials(it.name) }, { it.name }))

    private fun PhoneContact.allNumbers(): List<String> = numbers.ifEmpty { listOf(number) }
}
