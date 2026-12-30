package com.zenkit.phone.domain

import com.zenkit.phone.domain.calllog.CallLogRules
import com.zenkit.phone.domain.model.CallLogCall
import com.zenkit.phone.domain.model.CallLogEntry
import com.zenkit.phone.domain.model.CallType
import com.zenkit.phone.domain.model.PhoneContact
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CallLogRulesTest {

    private val zone: ZoneId = ZoneId.of("Asia/Shanghai")
    private val now: Long = millis(2026, 12, 28, 10, 0)

    private fun millis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        ZonedDateTime.of(year, month, day, hour, minute, 0, 0, zone).toInstant().toEpochMilli()

    private fun entry(
        id: Long,
        number: String,
        cachedName: String? = null,
        type: CallType = CallType.INCOMING,
        dateMillis: Long = now,
        durationSeconds: Long = 0,
    ) = CallLogEntry(
        id = id,
        number = number,
        cachedName = cachedName,
        type = type,
        dateMillis = dateMillis,
        durationSeconds = durationSeconds,
    )

    // ---------- directory ----------

    @Test
    fun directoryMapsCanonicalNumberToNameAndSkipsBlanks() {
        val contacts = listOf(
            PhoneContact(1, "张三", "13800138000"),
            PhoneContact(2, "李四", "+86 139-1234-5678"),
            PhoneContact(3, "空号", "   "),
            PhoneContact(4, "王五", "138 0013 8000"),
        )
        val directory = CallLogRules.directory(contacts)
        assertEquals(2, directory.size)
        assertEquals("张三", directory["13800138000"])
        assertEquals("李四", directory["13912345678"])

        val multi = CallLogRules.directory(
            listOf(PhoneContact(1, "张三", "13800138000", listOf("13800138000", "010-88886666"))),
        )
        assertEquals("张三", multi["13800138000"])
        assertEquals("张三", multi["01088886666"])
    }

    // ---------- filter ----------

    @Test
    fun filterHandlesNameNumberAndMissedOnly() {
        val entries = listOf(
            entry(1, "13800138000", null, CallType.MISSED, millis(2026, 12, 28, 9, 30)),
            entry(2, "+8613912345678", "李四", CallType.OUTGOING, millis(2026, 12, 27, 23, 0)),
            entry(3, "010-88886666", null, CallType.MISSED, millis(2026, 12, 26, 12, 0)),
        )
        val directory = CallLogRules.directory(listOf(PhoneContact(1, "张三", "13800138000")))

        assertEquals(listOf(1L, 2L, 3L), CallLogRules.filter(entries, "", false, directory).map { it.id })
        assertEquals(listOf(1L), CallLogRules.filter(entries, "张", false, directory).map { it.id })
        assertEquals(listOf(2L), CallLogRules.filter(entries, "李四", false, directory).map { it.id })
        assertEquals(listOf(3L), CallLogRules.filter(entries, "8888", false, directory).map { it.id })
        assertEquals(listOf(2L), CallLogRules.filter(entries, "13912345678", false, directory).map { it.id })
        assertEquals(listOf(2L), CallLogRules.filter(entries, "+86139", false, directory).map { it.id })
        assertEquals(listOf(1L, 3L), CallLogRules.filter(entries, "", true, directory).map { it.id })
        assertEquals(listOf(3L), CallLogRules.filter(entries, "010", true, directory).map { it.id })
        assertTrue(CallLogRules.filter(entries, "zzz", false, directory).isEmpty())
    }

    @Test
    fun filterMatchesDirectoryNameCaseInsensitively() {
        val entries = listOf(entry(1, "18600001111", "Alice"))
        assertEquals(listOf(1L), CallLogRules.filter(entries, "alice", false).map { it.id })
    }

    @Test
    fun filterMatchesPartialChinaPrefixWithLeadingPlus() {
        val entries = listOf(
            entry(1, "13800138000"),
            entry(2, "13912345678"),
        )
        assertEquals(listOf(1L), CallLogRules.filter(entries, "+86 138", false).map { it.id })
        assertEquals(listOf(2L), CallLogRules.filter(entries, "+86 1391234", false).map { it.id })
    }

    @Test
    fun filterMatchesPinyinInitialsFullPinyinAndSpacedQueries() {
        val contacts = listOf(
            PhoneContact(1, "张三", "13800138000"),
            PhoneContact(2, "李四", "+86 139-1234-5678"),
        )
        val directory = CallLogRules.directory(contacts)
        val contactDirectory = CallLogRules.contactDirectory(contacts)
        val entries = listOf(
            entry(1, "13800138000", null, CallType.MISSED),
            entry(2, "+86 13912345678", null, CallType.OUTGOING),
        )

        assertEquals(listOf(1L), CallLogRules.filter(entries, "zs", false, directory, contactDirectory).map { it.id })
        assertEquals(listOf(1L), CallLogRules.filter(entries, "ZS", false, directory, contactDirectory).map { it.id })
        assertEquals(listOf(1L), CallLogRules.filter(entries, "z s", false, directory, contactDirectory).map { it.id })
        assertEquals(listOf(1L), CallLogRules.filter(entries, "zhang", false, directory, contactDirectory).map { it.id })
        assertEquals(
            listOf(1L),
            CallLogRules.filter(entries, "zhang san", false, directory, contactDirectory).map { it.id },
        )
        assertEquals(
            listOf(1L),
            CallLogRules.filter(entries, "zhangsan", false, directory, contactDirectory).map { it.id },
        )
        assertEquals(listOf(2L), CallLogRules.filter(entries, "ls", false, directory, contactDirectory).map { it.id })
        assertEquals(listOf(2L), CallLogRules.filter(entries, "lisi", false, directory, contactDirectory).map { it.id })
        // 仅支持拼音前缀匹配，中间片段不命中。
        assertTrue(CallLogRules.filter(entries, "ang", false, directory, contactDirectory).isEmpty())
    }

    @Test
    fun filterMatchesT9DigitsForContactAndCachedNames() {
        val contacts = listOf(PhoneContact(1, "张三", "13800138000"))
        val directory = CallLogRules.directory(contacts)
        val contactDirectory = CallLogRules.contactDirectory(contacts)
        val entries = listOf(
            entry(1, "13800138000"),
            entry(2, "18600001111", "王五"),
        )

        assertEquals(listOf(1L), CallLogRules.filter(entries, "97", false, directory, contactDirectory).map { it.id })
        assertTrue(CallLogRules.filter(entries, "974", false, directory, contactDirectory).isEmpty())
        assertEquals(listOf(2L), CallLogRules.filter(entries, "99", false, directory, contactDirectory).map { it.id })
        // 未授予联系人权限、只有缓存姓名时仍可按拼音与 T9 搜索。
        val cachedOnly = listOf(entry(3, "18600002222", "王五"))
        assertEquals(listOf(3L), CallLogRules.filter(cachedOnly, "ww", false).map { it.id })
        assertEquals(listOf(3L), CallLogRules.filter(cachedOnly, "wangwu", false).map { it.id })
        assertEquals(listOf(3L), CallLogRules.filter(cachedOnly, "99", false).map { it.id })
    }

    @Test
    fun filterMatchesAllNumbersOfResolvedContact() {
        val zhang = PhoneContact(
            id = 1,
            name = "张三",
            number = "13800138000",
            numbers = listOf("13800138000", "010-88886666"),
        )
        val contacts = listOf(zhang)
        val directory = CallLogRules.directory(contacts)
        val contactDirectory = CallLogRules.contactDirectory(contacts)
        val entries = listOf(
            entry(1, "13800138000"),
            entry(2, "13912345678"),
        )

        // 记录显示的是主号码，但搜索联系人名下座机同样命中。
        assertEquals(listOf(1L), CallLogRules.filter(entries, "8888", false, directory, contactDirectory).map { it.id })
        assertEquals(listOf(1L), CallLogRules.filter(entries, "0108888", false, directory, contactDirectory).map { it.id })
        assertEquals(
            listOf(1L),
            CallLogRules.filter(entries, "010-88886666", false, directory, contactDirectory).map { it.id },
        )
        // 不传 directory 时也能通过 contacts 解析姓名与全部号码。
        assertEquals(listOf(1L), CallLogRules.filter(entries, "zs", false, contacts = contactDirectory).map { it.id })
        assertTrue(CallLogRules.filter(entries, "55555555", false, directory, contactDirectory).isEmpty())
    }

    // ---------- merge ----------

    @Test
    fun mergeCollapsesConsecutiveSameNumberAndType() {
        val entries = listOf(
            entry(1, "13800138000", null, CallType.INCOMING, millis(2026, 12, 28, 9, 30), 30),
            entry(2, "13800138000", null, CallType.INCOMING, millis(2026, 12, 28, 9, 20), 45),
            entry(3, "+86 138 0013 8000", "张三", CallType.INCOMING, millis(2026, 12, 28, 9, 10), 10),
            entry(4, "13912345678", null, CallType.OUTGOING, millis(2026, 12, 28, 8, 0), 5),
            entry(5, "13800138000", null, CallType.INCOMING, millis(2026, 12, 27, 23, 0), 7),
        )
        val merged = CallLogRules.merge(entries)
        assertEquals(listOf(1L, 4L, 5L), merged.map { it.id })
        val first = merged[0]
        assertEquals(3, first.repeatCount)
        assertEquals(85, first.durationSeconds)
        assertEquals(millis(2026, 12, 28, 9, 30), first.dateMillis)
        assertEquals("张三", first.cachedName)
        assertEquals(1, merged[1].repeatCount)
    }

    @Test
    fun mergeKeepsDifferentTypesAndUnknownNumbersSeparate() {
        val entries = listOf(
            entry(1, "10086", null, CallType.OUTGOING, millis(2026, 12, 28, 9, 30)),
            entry(2, "10086", null, CallType.MISSED, millis(2026, 12, 28, 9, 20)),
            entry(3, "-1", null, CallType.MISSED, millis(2026, 12, 28, 9, 10)),
            entry(4, "-1", null, CallType.MISSED, millis(2026, 12, 28, 9, 0)),
            entry(5, "", null, CallType.MISSED, millis(2026, 12, 28, 8, 50)),
            entry(6, "  ", null, CallType.MISSED, millis(2026, 12, 28, 8, 40)),
        )
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L, 6L), CallLogRules.merge(entries).map { it.id })
    }

    @Test
    fun mergeCollapsesNonAdjacentSameDayRecordsAndKeepsOtherDaysSeparate() {
        val entries = listOf(
            entry(1, "13800138000", null, CallType.INCOMING, millis(2026, 12, 28, 9, 30), 30),
            entry(2, "13912345678", null, CallType.OUTGOING, millis(2026, 12, 28, 9, 20), 5),
            entry(3, "+86 138 0013 8000", "张三", CallType.INCOMING, millis(2026, 12, 28, 8, 0), 12),
            entry(4, "13800138000", null, CallType.INCOMING, millis(2026, 12, 27, 23, 55), 7),
        )
        val merged = CallLogRules.merge(entries, zone)
        // 同一天的 1 与 3 合并后仍在最新位置，2 次之，跨天的 4 单独保留。
        assertEquals(listOf(1L, 2L, 4L), merged.map { it.id })
        assertEquals(2, merged[0].repeatCount)
        assertEquals(42, merged[0].durationSeconds)
        assertEquals(millis(2026, 12, 28, 9, 30), merged[0].dateMillis)
        assertEquals("张三", merged[0].cachedName)
        assertEquals(7, merged[2].durationSeconds)
        assertEquals(1, merged[2].repeatCount)
    }

    @Test
    fun mergeHandlesUnsortedInputAndShortLists() {
        val entries = listOf(
            entry(1, "10086", null, CallType.MISSED, millis(2026, 12, 28, 9, 0)),
            entry(2, "10086", null, CallType.MISSED, millis(2026, 12, 28, 9, 30)),
        )
        val merged = CallLogRules.merge(entries)
        assertEquals(1, merged.size)
        assertEquals(2, merged[0].repeatCount)
        assertEquals(millis(2026, 12, 28, 9, 30), merged[0].dateMillis)
        assertEquals(2L, merged[0].id)

        assertTrue(CallLogRules.merge(emptyList()).isEmpty())
        val single = listOf(entry(1, "10086"))
        assertEquals(single, CallLogRules.merge(single))
    }

    @Test
    fun subtitleIncludesTypeRepeatCountAndTime() {
        val base = entry(1, "13800138000", null, CallType.INCOMING, millis(2026, 12, 28, 14, 22), 80)
        assertEquals("呼入 · 通话 1分20秒 · 14:22", CallLogRules.subtitle(base, zone))
        assertEquals(
            "呼入 · 通话 3分20秒 · 共 3 次 · 14:22",
            CallLogRules.subtitle(base.copy(repeatCount = 3, durationSeconds = 200), zone),
        )
        assertEquals(
            "未接来电 · 共 2 次 · 14:22",
            CallLogRules.subtitle(base.copy(type = CallType.MISSED, durationSeconds = 0, repeatCount = 2), zone),
        )
        assertEquals(
            "已拒接 · 14:22",
            CallLogRules.subtitle(base.copy(type = CallType.REJECTED, durationSeconds = 0), zone),
        )
        assertEquals(
            "呼入 · 未接通 · 14:22",
            CallLogRules.subtitle(base.copy(durationSeconds = 0), zone),
        )
    }

    // ---------- group ----------

    @Test
    fun groupSortsByDayDescendingAndWithinDayByTimeDescending() {
        val entries = listOf(
            entry(1, "10000", dateMillis = millis(2026, 12, 28, 8, 0)),
            entry(2, "10001", dateMillis = millis(2025, 12, 31, 8, 0)),
            entry(3, "10002", dateMillis = millis(2026, 12, 28, 9, 30)),
            entry(4, "10003", dateMillis = millis(2026, 12, 26, 12, 0)),
            entry(5, "10004", dateMillis = millis(2026, 12, 27, 23, 0)),
        )
        val sections = CallLogRules.group(entries, now, zone)
        assertEquals(
            listOf("今天", "昨天", "12月26日 周六", "2025年12月31日 周三"),
            sections.map { it.title },
        )
        assertEquals(listOf(2, 1, 1, 1), sections.map { it.entries.size })
        assertEquals(listOf(3L, 1L), sections.first().entries.map { it.id })
    }

    @Test
    fun groupEmptyReturnsEmpty() {
        assertTrue(CallLogRules.group(emptyList(), now, zone).isEmpty())
    }

    @Test
    fun groupTreatsYesterdayAcrossNewYearAsYesterday() {
        val newYearNow = millis(2026, 1, 1, 0, 30)
        val sections = CallLogRules.group(
            listOf(
                entry(1, "10000", dateMillis = millis(2025, 12, 31, 23, 50)),
                entry(2, "10001", dateMillis = millis(2025, 12, 30, 23, 50)),
            ),
            newYearNow,
            zone,
        )
        assertEquals(listOf("昨天", "2025年12月30日 周二"), sections.map { it.title })
    }

    @Test
    fun sectionTitleFormatsTodayYesterdaySameYearAndOtherYear() {
        val today = LocalDate.of(2026, 12, 28)
        assertEquals("今天", CallLogRules.sectionTitle(today, today))
        assertEquals("昨天", CallLogRules.sectionTitle(today.minusDays(1), today))
        assertEquals("12月26日 周六", CallLogRules.sectionTitle(LocalDate.of(2026, 12, 26), today))
        assertEquals("1月1日 周四", CallLogRules.sectionTitle(LocalDate.of(2026, 1, 1), today))
        assertEquals("2025年12月31日 周三", CallLogRules.sectionTitle(LocalDate.of(2025, 12, 31), today))
    }

    @Test
    fun weekdayLabelCoversMondayToSunday() {
        // 2026-12-28 是周一。
        val monday = LocalDate.of(2026, 12, 28)
        assertEquals(
            listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日"),
            (0L..6L).map { CallLogRules.weekdayLabel(monday.plusDays(it)) },
        )
    }

    // ---------- 文本格式化 ----------

    @Test
    fun timeTextUsesZeroPaddedHourAndMinute() {
        assertEquals("09:05", CallLogRules.timeText(millis(2026, 12, 28, 9, 5), zone))
        assertEquals("00:00", CallLogRules.timeText(millis(2026, 12, 28, 0, 0), zone))
        assertEquals("23:59", CallLogRules.timeText(millis(2026, 12, 28, 23, 59), zone))
    }

    @Test
    fun durationTextFormatsSecondsMinutesAndHours() {
        assertEquals("0秒", CallLogRules.durationText(0))
        assertEquals("0秒", CallLogRules.durationText(-5))
        assertEquals("45秒", CallLogRules.durationText(45))
        assertEquals("1分钟", CallLogRules.durationText(60))
        assertEquals("1分15秒", CallLogRules.durationText(75))
        assertEquals("1小时", CallLogRules.durationText(3600))
        assertEquals("1小时1分钟", CallLogRules.durationText(3660))
        assertEquals("2小时", CallLogRules.durationText(7200))
    }

    @Test
    fun dateTimeTextFormatsFullDateAndTime() {
        assertEquals("2026年12月28日 09:05", CallLogRules.dateTimeText(millis(2026, 12, 28, 9, 5), zone))
    }

    @Test
    fun detailItemsCoverTypeNumberTimeDurationAndRepeat() {
        val base = entry(1, "13800138000", type = CallType.INCOMING, dateMillis = millis(2026, 12, 28, 14, 22), durationSeconds = 80)
        assertEquals(
            listOf(
                "类型" to "呼入",
                "号码" to "138 0013 8000",
                "时间" to "2026年12月28日 14:22",
                "通话时长" to "1分20秒",
            ),
            CallLogRules.detailItems(base, zone),
        )
        assertEquals(
            listOf(
                "类型" to "未接",
                "号码" to "未知号码",
                "时间" to "2026年12月28日 14:22",
                "通话时长" to "未接通",
                "次数" to "共 3 次",
            ),
            CallLogRules.detailItems(
                base.copy(number = "-1", type = CallType.MISSED, durationSeconds = 0, repeatCount = 3),
                zone,
            ),
        )
    }

    @Test
    fun typeLabelsAndDetailText() {
        assertEquals("呼入", CallLogRules.typeLabel(CallType.INCOMING))
        assertEquals("呼出", CallLogRules.typeLabel(CallType.OUTGOING))
        assertEquals("未接", CallLogRules.typeLabel(CallType.MISSED))
        assertEquals("已拒接", CallLogRules.typeLabel(CallType.REJECTED))
        assertEquals("已拦截", CallLogRules.typeLabel(CallType.BLOCKED))
        assertEquals("外部接听", CallLogRules.typeLabel(CallType.ANSWERED_EXTERNALLY))
        assertEquals("语音信箱", CallLogRules.typeLabel(CallType.VOICEMAIL))
        assertEquals("通话", CallLogRules.typeLabel(CallType.UNKNOWN))

        assertEquals("未接来电", CallLogRules.detailText(entry(1, "10000", type = CallType.MISSED, durationSeconds = 30)))
        assertEquals("已拒接", CallLogRules.detailText(entry(2, "10000", type = CallType.REJECTED)))
        assertEquals("已拦截", CallLogRules.detailText(entry(3, "10000", type = CallType.BLOCKED)))
        assertEquals("语音信箱", CallLogRules.detailText(entry(4, "10000", type = CallType.VOICEMAIL)))
        assertEquals("通话 1分20秒", CallLogRules.detailText(entry(5, "10000", type = CallType.INCOMING, durationSeconds = 80)))
        assertEquals("未接通", CallLogRules.detailText(entry(6, "10000", type = CallType.OUTGOING, durationSeconds = 0)))
        assertEquals("通话 5秒", CallLogRules.detailText(entry(7, "10000", type = CallType.UNKNOWN, durationSeconds = 5)))
        assertEquals("通话 12秒", CallLogRules.detailText(entry(8, "10000", type = CallType.ANSWERED_EXTERNALLY, durationSeconds = 12)))
    }

    @Test
    fun answeredExternallySubtitleShowsTypePrefix() {
        val base = entry(1, "13800138000", type = CallType.ANSWERED_EXTERNALLY, dateMillis = millis(2026, 12, 28, 14, 22), durationSeconds = 40)
        assertEquals("外部接听 · 通话 40秒 · 14:22", CallLogRules.subtitle(base, zone))
    }

    @Test
    fun displayTitlePrefersCachedNameThenDirectoryThenFormattedNumber() {
        val directory = mapOf("13800138000" to "张三")
        assertEquals(
            "李四",
            CallLogRules.displayTitle(entry(1, "13900000000", cachedName = " 李四 "), directory),
        )
        assertEquals(
            "张三",
            CallLogRules.displayTitle(entry(2, "+86 138 0013 8000", cachedName = "   "), directory),
        )
        assertEquals(
            "138 0013 8000",
            CallLogRules.displayTitle(entry(3, "13800138000", cachedName = null), emptyMap()),
        )
        assertEquals("未知号码", CallLogRules.displayTitle(entry(4, "-1"), directory))
        assertEquals("未知号码", CallLogRules.displayTitle(entry(5, "   "), directory))
        assertEquals("10086", CallLogRules.displayTitle(entry(6, "10086"), directory))
    }

    @Test
    fun contactDirectoryAndContactOfResolveAllNumbersAndHandleUnknown() {
        val zhang = PhoneContact(
            id = 1,
            name = "张三",
            number = "13800138000",
            numbers = listOf("13800138000", "010-88886666"),
            photoUri = "content://photo/1",
            lookupKey = "0r1-zhang",
        )
        val li = PhoneContact(
            id = 2,
            name = "李四",
            number = "+86 139 1234 5678",
            numbers = listOf("+86 139 1234 5678"),
        )
        val contacts = CallLogRules.contactDirectory(listOf(zhang, li))

        assertEquals(zhang, contacts["13800138000"])
        assertEquals(zhang, contacts["01088886666"])
        assertEquals(li, contacts["13912345678"])
        assertEquals(zhang, CallLogRules.contactOf(entry(1, "+86 138 0013 8000"), contacts))
        assertEquals(zhang, CallLogRules.contactOf(entry(2, "010-88886666"), contacts))
        assertEquals(li, CallLogRules.contactOf(entry(3, "13912345678"), contacts))
        assertEquals(null, CallLogRules.contactOf(entry(4, "10086"), contacts))
        assertEquals(null, CallLogRules.contactOf(entry(5, "-1"), contacts))
        assertEquals(null, CallLogRules.contactOf(entry(6, "   "), contacts))
    }

    @Test
    fun contactDirectoryKeepsFirstContactForSharedNumber() {
        val first = PhoneContact(1, "张三", "13800138000")
        val second = PhoneContact(2, "李四", "13800138000")
        val directory = CallLogRules.contactDirectory(listOf(first, second))
        assertEquals(first, directory["13800138000"])
    }

    @Test
    fun unknownNumberMinusOneIsIgnoredByFilterAndDirectories() {
        val entries = listOf(
            entry(1, "-1", type = CallType.MISSED, dateMillis = millis(2026, 12, 28, 9, 30)),
            entry(2, "10086", type = CallType.OUTGOING, dateMillis = millis(2026, 12, 28, 9, 20)),
            entry(3, "  -1  ", type = CallType.MISSED, dateMillis = millis(2026, 12, 28, 9, 10)),
        )
        // 搜索「1」只命中真实包含 1 的号码，不应把未知号码 -1 当成号码 1。
        assertEquals(listOf(2L), CallLogRules.filter(entries, "1", false).map { it.id })
        assertEquals(listOf(2L), CallLogRules.filter(entries, "-1", false).map { it.id })
        // 但按标题「未知」仍可筛选未知号码记录。
        assertEquals(listOf(1L, 3L), CallLogRules.filter(entries, "未知", false).map { it.id })

        val contacts = listOf(
            PhoneContact(1, "未知", "-1"),
            PhoneContact(2, "张三", "13800138000"),
        )
        assertEquals(setOf("13800138000"), CallLogRules.directory(contacts).keys)
        assertEquals(setOf("13800138000"), CallLogRules.contactDirectory(contacts).keys)
    }

    @Test
    fun detailItemsTrimNumbersAndTreatBlankNumberAsUnknown() {
        val formatted = CallLogRules.detailItems(
            entry(1, "  13800138000  ", type = CallType.OUTGOING, dateMillis = millis(2026, 12, 28, 14, 22)),
            zone,
        )
        assertEquals("138 0013 8000", formatted.first { it.first == "号码" }.second)
        val blank = CallLogRules.detailItems(
            entry(2, "   ", type = CallType.MISSED, dateMillis = millis(2026, 12, 28, 14, 22)),
            zone,
        )
        assertEquals("未知号码", blank.first { it.first == "号码" }.second)
    }

    @Test
    fun displayTitleUnknownNumberIgnoresDirectoryNumberOne() {
        val directory = mapOf("1" to "假联系人")
        assertEquals("未知号码", CallLogRules.displayTitle(entry(1, "-1"), directory))
        assertEquals("未知号码", CallLogRules.displayTitle(entry(2, "  -1 "), directory))
    }

    @Test
    fun mergePrefersNewestCachedNameWhenBothPresent() {
        val entries = listOf(
            entry(1, "13800138000", "新名字", CallType.INCOMING, millis(2026, 12, 28, 9, 30)),
            entry(2, "13800138000", "旧名字", CallType.INCOMING, millis(2026, 12, 28, 9, 20)),
        )
        val merged = CallLogRules.merge(entries, zone)
        assertEquals("新名字", merged.single().cachedName)
        assertEquals(2, merged.single().repeatCount)
    }

    // ---------- 合并记录逐次明细 ----------

    @Test
    fun mergeKeepsEachCallDetailNewestFirst() {
        val entries = listOf(
            entry(1, "13800138000", null, CallType.INCOMING, millis(2026, 12, 28, 9, 30), 30),
            entry(2, "13800138000", null, CallType.INCOMING, millis(2026, 12, 28, 9, 20), 45),
            entry(3, "+86 138 0013 8000", null, CallType.INCOMING, millis(2026, 12, 28, 9, 10), 10),
            entry(4, "13912345678", null, CallType.OUTGOING, millis(2026, 12, 28, 8, 0), 5),
        )
        val merged = CallLogRules.merge(entries, zone)
        val mergedDetails = merged[0].calls
        assertEquals(
            listOf(
                CallLogCall(1, millis(2026, 12, 28, 9, 30), 30),
                CallLogCall(2, millis(2026, 12, 28, 9, 20), 45),
                CallLogCall(3, millis(2026, 12, 28, 9, 10), 10),
            ),
            mergedDetails,
        )
        assertTrue(CallLogRules.hasCallDetails(merged[0]))
        assertEquals(mergedDetails, CallLogRules.callsOf(merged[0]))

        // 未合并的单条记录没有显式明细，按自身退化为一条且不可展开。
        assertTrue(merged[1].calls.isEmpty())
        assertFalse(CallLogRules.hasCallDetails(merged[1]))
        assertEquals(
            listOf(CallLogCall(4, millis(2026, 12, 28, 8, 0), 5)),
            CallLogRules.callsOf(merged[1]),
        )
    }

    @Test
    fun callTextsFormatEachMergedCallAndFallbackForSingle() {
        val incoming = CallLogRules.merge(
            listOf(
                entry(1, "13800138000", type = CallType.INCOMING, dateMillis = millis(2026, 12, 28, 9, 30), durationSeconds = 80),
                entry(2, "13800138000", type = CallType.INCOMING, dateMillis = millis(2026, 12, 28, 9, 20), durationSeconds = 0),
            ),
            zone,
        ).single()
        assertEquals(
            listOf(
                CallLogRules.CallLogCallText("09:30", "通话 1分20秒"),
                CallLogRules.CallLogCallText("09:20", "未接通"),
            ),
            CallLogRules.callTexts(incoming, zone),
        )

        val missed = CallLogRules.merge(
            listOf(
                entry(3, "10086", type = CallType.MISSED, dateMillis = millis(2026, 12, 28, 8, 5)),
                entry(4, "10086", type = CallType.MISSED, dateMillis = millis(2026, 12, 28, 8, 0)),
            ),
            zone,
        ).single()
        assertEquals(
            listOf(
                CallLogRules.CallLogCallText("08:05", "未接来电"),
                CallLogRules.CallLogCallText("08:00", "未接来电"),
            ),
            CallLogRules.callTexts(missed, zone),
        )

        val single = entry(5, "10010", type = CallType.OUTGOING, dateMillis = millis(2026, 12, 28, 7, 45), durationSeconds = 12)
        assertEquals(listOf(CallLogRules.CallLogCallText("07:45", "通话 12秒")), CallLogRules.callTexts(single, zone))
    }
}
