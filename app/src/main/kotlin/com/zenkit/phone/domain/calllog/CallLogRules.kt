package com.zenkit.phone.domain.calllog

import com.zenkit.phone.domain.dialer.DialMatcher
import com.zenkit.phone.domain.format.PhoneNumber
import com.zenkit.phone.domain.index.Pinyin
import com.zenkit.phone.domain.model.CallLogCall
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

    /**
     * 按姓名 / 拼音首字母 / 全拼 / T9 / 号码关键词与「仅未接」筛选，保留原有顺序。
     *
     * 传入 [contacts]（规范号码 → 联系人）时，会同时匹配该联系人名下的全部号码；
     * 不传时仍可按记录缓存姓名或 [directory] 补全的姓名做拼音与 T9 匹配。
     */
    fun filter(
        entries: List<CallLogEntry>,
        query: String,
        missedOnly: Boolean,
        directory: Map<String, String> = emptyMap(),
        contacts: Map<String, PhoneContact> = emptyMap(),
    ): List<CallLogEntry> {
        val q = query.trim()
        if (q.isEmpty()) {
            return entries.filter { !missedOnly || it.type == CallType.MISSED }
        }
        // 拼音查询允许带空格（如「zhang san」「z s」），比对时去掉空白。
        val qCompact = q.filterNot { it.isWhitespace() }
        val upper = qCompact.uppercase()
        val lower = qCompact.lowercase()
        val hasLetters = upper.any { it in 'A'..'Z' }
        val t9Query = if (qCompact.isNotEmpty() && qCompact.all { it in '2'..'9' }) qCompact else ""
        val qDigits = q.filter { it.isDigit() }
        val qKey = if (qDigits.isEmpty()) "" else PhoneNumber.canonicalKey(q).ifEmpty { qDigits }
        return entries.filter { entry ->
            if (missedOnly && entry.type != CallType.MISSED) return@filter false
            val number = entry.number.trim()
            val hasNumber = isUsableNumber(number)
            val entryKey = if (hasNumber) PhoneNumber.canonicalKey(number) else ""
            val contact = if (entryKey.isEmpty()) null else contacts[entryKey]
            val title = displayTitle(entry, directory)
            val names = buildList {
                add(title)
                val contactName = contact?.name?.trim().orEmpty()
                if (contactName.isNotEmpty() && contactName != title) add(contactName)
            }
            if (names.any { matchesName(it, q, upper, lower, hasLetters, t9Query) }) return@filter true

            val numbers = buildList {
                if (hasNumber) add(number)
                contact?.numbers?.forEach { add(it) }
                if (contact != null && contact.numbers.isEmpty()) add(contact.number)
            }
            numbers.any { raw ->
                val trimmed = raw.trim()
                if (!isUsableNumber(trimmed)) return@any false
                trimmed.contains(q, ignoreCase = true) ||
                    (qKey.isNotEmpty() && PhoneNumber.canonicalKey(trimmed).contains(qKey))
            }
        }
    }

    private fun matchesName(
        name: String,
        q: String,
        upper: String,
        lower: String,
        hasLetters: Boolean,
        t9Query: String,
    ): Boolean {
        if (name.isBlank()) return false
        if (name.contains(q, ignoreCase = true)) return true
        if (upper.isNotEmpty() && Pinyin.initials(name).startsWith(upper)) return true
        if (hasLetters && Pinyin.fullPinyin(name).startsWith(lower)) return true
        return t9Query.isNotEmpty() && DialMatcher.t9Key(name).contains(t9Query)
    }

    /**
     * 合并同一天内相同号码、相同类型的通话记录（即使中间夹着其他号码）：
     * 保留最新一条的时间与类型，累加通话时长与重复次数，并保留每次通话明细（按时间倒序），
     * 结果按最新时间倒序。输入无需预先排序；号码为空或未知（`-1`）以及跨天的记录不参与合并。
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
                val mergedCalls = (callsOf(existing) + callsOf(entry)).sortedByDescending { it.dateMillis }
                result[existingIndex] = existing.copy(
                    durationSeconds = existing.durationSeconds + entry.durationSeconds,
                    cachedName = existing.cachedName?.takeIf { it.isNotBlank() } ?: entry.cachedName,
                    repeatCount = existing.repeatCount + entry.repeatCount,
                    calls = mergedCalls,
                )
            } else {
                if (key != null) indexByKey[key] = result.size
                result.add(entry)
            }
        }
        return result
    }

    /** 取记录包含的每次通话明细；原始单条记录没有显式明细时退化为自身一条。 */
    fun callsOf(entry: CallLogEntry): List<CallLogCall> =
        entry.calls.ifEmpty { listOf(CallLogCall(entry.id, entry.dateMillis, entry.durationSeconds)) }

    /** 是否为包含多次通话的合并记录（可展开查看每次明细）。 */
    fun hasCallDetails(entry: CallLogEntry): Boolean = callsOf(entry).size > 1

    /** 合并记录展开后每次通话的展示文本：时间（HH:mm）与当次结果 / 时长。 */
    data class CallLogCallText(val time: String, val detail: String)

    fun callTexts(entry: CallLogEntry, zone: ZoneId = ZoneId.systemDefault()): List<CallLogCallText> =
        callsOf(entry).map { call ->
            val single = entry.copy(
                dateMillis = call.dateMillis,
                durationSeconds = call.durationSeconds,
                repeatCount = 1,
                calls = emptyList(),
            )
            CallLogCallText(time = timeText(call.dateMillis, zone), detail = detailText(single))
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
