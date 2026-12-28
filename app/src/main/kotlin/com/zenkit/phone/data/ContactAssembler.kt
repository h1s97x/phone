package com.zenkit.phone.data

import com.zenkit.phone.domain.format.PhoneNumber
import com.zenkit.phone.domain.model.PhoneContact

/** 联系人号码行原始数据（对应 Phone.CONTENT_URI 查询结果的一行）。 */
data class RawPhoneRow(
    val contactId: Long,
    val displayName: String?,
    val number: String?,
    val isPrimary: Boolean,
)

/**
 * 把「联系人 × 号码」扁平行按联系人聚合：
 * 优先保留标记为首选的号码，其次保留第一条有效号码；空号码行丢弃。
 */
object ContactAssembler {

    private class Acc(var name: String, var number: String, var isPrimary: Boolean)

    fun assemble(rows: List<RawPhoneRow>): List<PhoneContact> {
        val map = LinkedHashMap<Long, Acc>()
        for (row in rows) {
            val number = row.number?.trim().orEmpty()
            if (number.isEmpty() || PhoneNumber.digits(number).isEmpty()) continue
            val name = row.displayName?.trim().orEmpty()
            val acc = map[row.contactId]
            if (acc == null) {
                map[row.contactId] = Acc(name, number, row.isPrimary)
            } else {
                if (acc.name.isEmpty() && name.isNotEmpty()) acc.name = name
                if (row.isPrimary && !acc.isPrimary) {
                    acc.number = number
                    acc.isPrimary = true
                }
            }
        }
        return map.map { (id, acc) ->
            PhoneContact(
                id = id,
                name = acc.name.ifEmpty { PhoneNumber.format(acc.number) },
                number = acc.number,
            )
        }
    }
}
