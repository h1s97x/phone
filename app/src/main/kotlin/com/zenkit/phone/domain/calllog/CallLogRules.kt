package com.zenkit.phone.domain.calllog

import com.zenkit.phone.domain.format.PhoneNumber
import com.zenkit.phone.domain.model.CallLogEntry
import com.zenkit.phone.domain.model.CallLogSection
import com.zenkit.phone.domain.model.CallType
import com.zenkit.phone.domain.model.PhoneContact
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

/**
 * 通话记录的筛选、按日期分组与中文展示规则（纯 Kotlin，时间相关方法可注入 ZoneId 便于测试）。
 */
object CallLogRules {

    /** 用本地联系人补全归属姓名：规范号码 → 姓名。 */
    fun directory(contacts: List<PhoneContact>): Map<String, String> = buildMap {
        for (contact in contacts) {
            for (number in contact.numbers.ifEmpty { listOf(contact.number) }) {
                if (!isUsableNumber(number)) continue
                val key = PhoneNumber.canonicalKey(number)
                if (key.isNotEmpty() && !containsKey(key)) put(key, contact.name)
            }
        }
    }

    /** 规范号码 → 联系人对象（用于通话记录解析头像、lookupKey 与深链）；同一号码多联系人时先出现者优先。 */
    fun contactDirectory(contacts: List<PhoneContact>): Map<String, PhoneContact> = buildMap {
        for (contact in contacts) {
            for (number in contact.numbers.ifEmpty { listOf(contact.number) }) {
                if (!isUsableNumber(number)) continue
                val key = PhoneNumber.canonicalKey(number)
                if (key.isNotEmpty() && !containsKey(key)) put(key, contact)
            }
        }
    }

    /** 按通话记录号码匹配本地联系人；未知号码或无匹配时返回 null。 */
    fun contactOf(entry: CallLogEntry, contacts: Map<String, PhoneContact>): PhoneContact? {
        val raw = entry.number.trim()
        if (!isUsableNumber(raw)) return null
        val key = PhoneNumber.canonicalKey(raw)
        if (key.isEmpty()) return null
        return contacts[key]
    }

    /** 按号码 / 姓名关键词与「仅未接」筛选，保留原有顺序。 */
    fun filter(
        entries: List<CallLogEntry>,
        query: String,
        missedOnly: Boolean,
        directory: Map<String, String> = emptyMap(),
    ): List<CallLogEntry> {
        val q = query.trim()
        val qDigits = q.filter { it.isDigit() }
        val qKey = if (qDigits.isEmpty()) "" else PhoneNumber.canonicalKey(q).ifEmpty { qDigits }
        return entries.filter { entry ->
            if (missedOnly && entry.type != CallType.MISSED) return@filter false
            if (q.isEmpty()) return@filter true
            val number = entry.number.trim()
            val hasNumber = isUsableNumber(number)
            val title = displayTitle(entry, directory)
            title.contains(q, ignoreCase = true) ||
                (hasNumber && number.contains(q, ignoreCase = true)) ||
                (hasNumber && qKey.isNotEmpty() && PhoneNumber.canonicalKey(number).contains(qKey))
        }
    }

    /**
     * 合并同一天内相同号码、相同类型的通话记录（即使中间夹着其他号码）：
     * 保留最新一条的时间与类型，累加通话时长与重复次数，结果按最新时间倒序。
     * 输入无需预先排序；号码为空或未知（`-1`）以及跨天的记录不参与合并。
     */
    fun merge(entries: List<CallLogEntry>, zone: ZoneId = ZoneId.systemDefault()): List<CallLogEntry> {
        if (entries.size < 2) return entries
        val sorted = entries.sortedByDescending { it.dateMillis }
        val result = ArrayList<CallLogEntry>(sorted.size)
        val indexByKey = HashMap<String, Int>()
        for (entry in sorted) {
            val key = mergeKey(entry, zone)
            val existingIndex = if (key == null) null else indexByKey[key]
            if (existingIndex != null) {
                val existing = result[existingIndex]
                result[existingIndex] = existing.copy(
                    durationSeconds = existing.durationSeconds + entry.durationSeconds,
                    cachedName = existing.cachedName?.takeIf { it.isNotBlank() } ?: entry.cachedName,
                    repeatCount = existing.repeatCount + entry.repeatCount,
                )
            } else {
                if (key != null) indexByKey[key] = result.size
                result.add(entry)
            }
        }
        return result
    }

    private fun mergeKey(entry: CallLogEntry, zone: ZoneId): String? {
        val raw = entry.number.trim()
        if (!isUsableNumber(raw)) return null
        val key = PhoneNumber.canonicalKey(raw)
        if (key.isEmpty()) return null
        val date = Instant.ofEpochMilli(entry.dateMillis).atZone(zone).toLocalDate()
        return "$date#$key#${entry.type.name}"
    }

    /** 系统对未知/私密号码会写入空串或 `-1`，不参与匹配、去重与合并。 */
    private fun isUsableNumber(raw: String): Boolean {
        val trimmed = raw.trim()
        return trimmed.isNotEmpty() && !PhoneNumber.isUnknownNumber(trimmed)
    }

    /** 列表副标题：类型 / 详情 · 共 N 次 · 时间。 */
    fun subtitle(entry: CallLogEntry, zone: ZoneId = ZoneId.systemDefault()): String {
        val parts = ArrayList<String>(4)
        if (entry.type == CallType.INCOMING ||
            entry.type == CallType.OUTGOING ||
            entry.type == CallType.ANSWERED_EXTERNALLY
        ) {
            parts.add(typeLabel(entry.type))
        }
        parts.add(detailText(entry))
        if (entry.repeatCount > 1) {
            parts.add("共 ${entry.repeatCount} 次")
        }
        parts.add(timeText(entry.dateMillis, zone))
        return parts.joinToString(" · ")
    }

    /** 按自然日倒序分组：今天 / 昨天 / M月d日 周X / yyyy年M月d日 周X。 */
    fun group(
        entries: List<CallLogEntry>,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<CallLogSection> {
        if (entries.isEmpty()) return emptyList()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val groups = LinkedHashMap<LocalDate, MutableList<CallLogEntry>>()
        for (entry in entries.sortedByDescending { it.dateMillis }) {
            val date = Instant.ofEpochMilli(entry.dateMillis).atZone(zone).toLocalDate()
            groups.getOrPut(date) { mutableListOf() }.add(entry)
        }
        return groups.map { (date, list) -> CallLogSection(title = sectionTitle(date, today), entries = list) }
    }

    fun sectionTitle(date: LocalDate, today: LocalDate): String = when (date) {
        today -> "今天"
        today.minusDays(1) -> "昨天"
        else -> if (date.year == today.year) {
            "${date.monthValue}月${date.dayOfMonth}日 ${weekdayLabel(date)}"
        } else {
            "${date.year}年${date.monthValue}月${date.dayOfMonth}日 ${weekdayLabel(date)}"
        }
    }

    fun weekdayLabel(date: LocalDate): String =
        "周" + WEEKDAYS[date.dayOfWeek.value - 1]

    private val WEEKDAYS = listOf("一", "二", "三", "四", "五", "六", "日")

    fun timeText(dateMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val time = Instant.ofEpochMilli(dateMillis).atZone(zone).toLocalTime()
        return String.format(Locale.ROOT, "%02d:%02d", time.hour, time.minute)
    }

    /** 详情用的完整日期时间，如「2026年12月28日 14:22」。 */
    fun dateTimeText(dateMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val dateTime = Instant.ofEpochMilli(dateMillis).atZone(zone)
        return "${dateTime.year}年${dateTime.monthValue}月${dateTime.dayOfMonth}日 ${timeText(dateMillis, zone)}"
    }

    /** 记录详情条目：类型、号码、时间、时长，合并记录额外显示次数。 */
    fun detailItems(entry: CallLogEntry, zone: ZoneId = ZoneId.systemDefault()): List<Pair<String, String>> {
        val items = ArrayList<Pair<String, String>>(5)
        items.add("类型" to typeLabel(entry.type))
        val raw = entry.number.trim()
        items.add("号码" to if (raw.isEmpty() || PhoneNumber.isUnknownNumber(raw)) "未知号码" else PhoneNumber.format(raw))
        items.add("时间" to dateTimeText(entry.dateMillis, zone))
        items.add("通话时长" to if (entry.durationSeconds > 0) durationText(entry.durationSeconds) else "未接通")
        if (entry.repeatCount > 1) items.add("次数" to "共 ${entry.repeatCount} 次")
        return items
    }

    fun durationText(seconds: Long): String {
        if (seconds <= 0) return "0秒"
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        val secs = seconds % 60
        return when {
            hours > 0 -> if (minutes > 0) "${hours}小时${minutes}分钟" else "${hours}小时"
            minutes > 0 -> if (secs > 0) "${minutes}分${secs}秒" else "${minutes}分钟"
            else -> "${secs}秒"
        }
    }

    fun typeLabel(type: CallType): String = when (type) {
        CallType.INCOMING -> "呼入"
        CallType.OUTGOING -> "呼出"
        CallType.MISSED -> "未接"
        CallType.REJECTED -> "已拒接"
        CallType.BLOCKED -> "已拦截"
        CallType.ANSWERED_EXTERNALLY -> "外部接听"
        CallType.VOICEMAIL -> "语音信箱"
        CallType.UNKNOWN -> "通话"
    }

    /** 副标题补充说明，如「未接来电」「通话 1分20秒」「未接通」。 */
    fun detailText(entry: CallLogEntry): String = when (entry.type) {
        CallType.MISSED -> "未接来电"
        CallType.REJECTED -> "已拒接"
        CallType.BLOCKED -> "已拦截"
        CallType.VOICEMAIL -> "语音信箱"
        else -> if (entry.durationSeconds > 0) "通话 ${durationText(entry.durationSeconds)}" else "未接通"
    }

    /** 记录标题：系统缓存姓名 → 本地联系人姓名 → 格式化号码 → 未知号码。 */
    fun displayTitle(entry: CallLogEntry, directory: Map<String, String> = emptyMap()): String {
        val cached = entry.cachedName?.trim().orEmpty()
        if (cached.isNotEmpty()) return cached
        val number = entry.number.trim()
        if (number.isEmpty() || PhoneNumber.isUnknownNumber(number)) return "未知号码"
        val key = PhoneNumber.canonicalKey(number)
        val matched = if (key.isEmpty()) null else directory[key]
        if (!matched.isNullOrBlank()) return matched
        return PhoneNumber.format(number)
    }
}
