package com.zenkit.phone.domain.model

/** 联系人（含首选号码）。MVP 每个联系人仅保留一个号码，用于快速搜索与拨打。 */
data class PhoneContact(
    val id: Long,
    val name: String,
    val number: String,
)

/** 系统通话记录类型（对应 CallLog.Calls.TYPE）。 */
enum class CallType {
    INCOMING,
    OUTGOING,
    MISSED,
    REJECTED,
    BLOCKED,
    VOICEMAIL,
    UNKNOWN,
}

/** 一条系统通话记录。 */
data class CallLogEntry(
    val id: Long,
    val number: String,
    val cachedName: String?,
    val type: CallType,
    val dateMillis: Long,
    val durationSeconds: Long,
)

/** 按日期分组的通话记录。 */
data class CallLogSection(
    val title: String,
    val entries: List<CallLogEntry>,
)
