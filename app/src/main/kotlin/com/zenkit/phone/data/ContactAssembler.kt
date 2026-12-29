package com.zenkit.phone.data

import com.zenkit.phone.domain.format.PhoneNumber
import com.zenkit.phone.domain.model.PhoneContact

/** 联系人号码行原始数据（对应 Phone.CONTENT_URI 查询结果的一行）。 */
data class RawPhoneRow(
    val contactId: Long,
    val displayName: String?,
    val number: String?,
    val isPrimary: Boolean,
    val isStarred: Boolean = false,
    val photoThumbnailUri: String? = null,
    val lookupKey: String? = null,
)

/**
 * 把「联系人 × 号码」扁平行按联系人聚合：
 * 每个联系人保留全部有效号码并按规范号码去重；首选号码优先，否则取第一条有效号码。
 * 空号码行丢弃。
 */
object ContactAssembler {

    private class Acc(var name: String) {
        var primaryNumber: String? = null
        var hasPrimary = false
        var isStarred = false
        var photoUri: String? = null
        var lookupKey: String? = null
        val numbers = LinkedHashMap<String, String>()

        fun addNumber(number: String) {
            val key = PhoneNumber.canonicalKey(number)
            if (key.isEmpty()) return
            if (!numbers.containsKey(key)) numbers[key] = number
        }
    }

    fun assemble(rows: List<RawPhoneRow>): List<PhoneContact> {
        val map = LinkedHashMap<Long, Acc>()
        for (row in rows) {
            val number = row.number?.trim().orEmpty()
            if (number.isEmpty() || PhoneNumber.canonicalKey(number).isEmpty()) continue
            val name = row.displayName?.trim().orEmpty()
            val acc = map.getOrPut(row.contactId) { Acc(name) }
            if (acc.name.isEmpty() && name.isNotEmpty()) acc.name = name
            acc.addNumber(number)
            if (row.isStarred) acc.isStarred = true
            val photo = row.photoThumbnailUri?.trim().orEmpty()
            if (acc.photoUri == null && photo.isNotEmpty()) acc.photoUri = photo
            val lookupKey = row.lookupKey?.trim().orEmpty()
            if (acc.lookupKey == null && lookupKey.isNotEmpty()) acc.lookupKey = lookupKey
            if (row.isPrimary && !acc.hasPrimary) {
                acc.primaryNumber = number
                acc.hasPrimary = true
            }
        }
        return map.mapNotNull { (id, acc) ->
            val primary = acc.primaryNumber ?: acc.numbers.values.firstOrNull() ?: return@mapNotNull null
            val primaryKey = PhoneNumber.canonicalKey(primary)
            val ordered = ArrayList<String>(acc.numbers.size)
            ordered.add(primary)
            for ((key, value) in acc.numbers) {
                if (key != primaryKey) ordered.add(value)
            }
            PhoneContact(
                id = id,
                name = acc.name.ifEmpty { PhoneNumber.format(primary) },
                number = primary,
                numbers = ordered,
                starred = acc.isStarred,
                photoUri = acc.photoUri,
                lookupKey = acc.lookupKey,
            )
        }
    }
}
