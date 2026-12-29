package com.zenkit.phone.data

import com.zenkit.phone.domain.model.CallLogEntry
import com.zenkit.phone.domain.model.CallType

/** 通话记录 Cursor 一行的原始数据（纯 Kotlin，便于单测装配逻辑）。 */
data class RawCallLogRow(
    val id: Long,
    val number: String?,
    val cachedName: String?,
    val typeCode: Int,
    val dateMillis: Long,
    val durationSeconds: Long,
)

/** 原始行 → 领域模型的纯 Kotlin 装配器与类型映射。 */
object CallLogAssembler {

    fun typeOf(typeCode: Int): CallType = when (typeCode) {
        1 -> CallType.INCOMING
        2 -> CallType.OUTGOING
        3 -> CallType.MISSED
        4 -> CallType.VOICEMAIL
        5 -> CallType.REJECTED
        6 -> CallType.BLOCKED
        7 -> CallType.ANSWERED_EXTERNALLY
        else -> CallType.UNKNOWN
    }

    fun assemble(rows: List<RawCallLogRow>): List<CallLogEntry> =
        rows.map { row ->
            CallLogEntry(
                id = row.id,
                number = row.number?.trim().orEmpty(),
                cachedName = row.cachedName?.trim()?.takeIf { it.isNotEmpty() },
                type = typeOf(row.typeCode),
                dateMillis = row.dateMillis,
                durationSeconds = row.durationSeconds.coerceAtLeast(0),
            )
        }.sortedByDescending { it.dateMillis }
}
