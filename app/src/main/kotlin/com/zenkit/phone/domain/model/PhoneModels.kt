package com.zenkit.phone.domain.model

/**
 * 联系人。[number] 为首选号码（拨号与列表副标题展示用），
 * [numbers] 为该联系人全部有效号码（首选号码在前，按规范号码去重）；[starred] 表示系统收藏联系人；
 * [photoUri] 为系统联系人缩略图 URI（为空时显示姓名首字渐变头像）；
 * [lookupKey] 为系统联系人 LOOKUP_KEY，用于构造跨应用联系人详情深链。
 */
data class PhoneContact(
    val id: Long,
    val name: String,
    val number: String,
    val numbers: List<String> = listOf(number),
    val starred: Boolean = false,
    val photoUri: String? = null,
    val lookupKey: String? = null,
)

/** 系统通话记录类型（对应 CallLog.Calls.TYPE）。 */
enum class CallType {
    INCOMING,
    OUTGOING,
    MISSED,
    REJECTED,
    BLOCKED,
    ANSWERED_EXTERNALLY,
    VOICEMAIL,
    UNKNOWN,
}

/**
 * 合并记录中的单次通话明细：保留每次通话的系统记录 id、时间与时长，
 * 用于在合并行展开后逐次查看（例如「09:30 · 通话 1分20秒」）。
 */
data class CallLogCall(
    val id: Long,
    val dateMillis: Long,
    val durationSeconds: Long,
)

/**
 * 一条系统通话记录。
 * [repeatCount] 仅在合并视图中有意义：同一天相同号码、相同类型的记录合并为一条后记录重复次数，
 * 原始系统记录恒为 1；[calls] 保存被合并的每次通话明细（按时间倒序），
 * 未合并的原始记录为空列表。
 */
data class CallLogEntry(
    val id: Long,
    val number: String,
    val cachedName: String?,
    val type: CallType,
    val dateMillis: Long,
    val durationSeconds: Long,
    val repeatCount: Int = 1,
    val calls: List<CallLogCall> = emptyList(),
)

/** 按日期分组的通话记录。 */
data class CallLogSection(
    val title: String,
    val entries: List<CallLogEntry>,
)
