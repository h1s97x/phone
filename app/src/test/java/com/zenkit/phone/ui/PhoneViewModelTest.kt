package com.zenkit.phone.ui

import androidx.lifecycle.SavedStateHandle
import com.zenkit.phone.data.InMemorySpeedDialStore
import com.zenkit.phone.data.PermissionGateway
import com.zenkit.phone.data.PhoneRepository
import com.zenkit.phone.domain.calllog.CallLogRules
import com.zenkit.phone.domain.model.CallLogEntry
import com.zenkit.phone.domain.model.CallType
import com.zenkit.phone.domain.model.PhoneContact
import com.zenkit.phone.permissions.PhonePermissions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PhoneViewModelTest {

    private class FakeRepository : PhoneRepository {
        var callLogs: List<CallLogEntry> = emptyList()
        var contacts: List<PhoneContact> = emptyList()
        var callLogError: Exception? = null
        var contactsError: Exception? = null
        var callLogLoads = 0
        var contactLoads = 0
        var lastLimit = -1

        override fun loadCallLogs(limit: Int): List<CallLogEntry> {
            callLogLoads++
            lastLimit = limit
            callLogError?.let { throw it }
            return callLogs.take(limit)
        }

        override fun loadContacts(): List<PhoneContact> {
            contactLoads++
            contactsError?.let { throw it }
            return contacts
        }
    }

    private class FakePermissions : PermissionGateway {
        var callLog = false
        var contacts = false
        var callPhone = false
        val requested = mutableSetOf<String>()
        var settingsOpened = 0

        override fun hasCallLog(): Boolean = callLog
        override fun hasContacts(): Boolean = contacts
        override fun hasCallPhone(): Boolean = callPhone
        override fun wasRequested(permission: String): Boolean = permission in requested
        override fun markRequested(permission: String) {
            requested += permission
        }

        override fun openAppSettings() {
            settingsOpened++
        }
    }

    private val zone: ZoneId = ZoneId.of("Asia/Shanghai")
    private val now: Long = millis(2026, 12, 28, 10, 0)
    private val repo = FakeRepository()
    private val permissions = FakePermissions()
    private val speedDialStore = InMemorySpeedDialStore()
    private val scope = CoroutineScope(Dispatchers.Unconfined)
    private val events = mutableListOf<PhoneEvent>()
    private lateinit var viewModel: PhoneViewModel
    private var collectJob: Job? = null

    private fun millis(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        ZonedDateTime.of(year, month, day, hour, minute, 0, 0, zone).toInstant().toEpochMilli()

    private fun assertEvents(vararg expected: PhoneEvent) {
        assertEquals(expected.toList(), events.toList())
    }

    private fun entry(
        id: Long,
        number: String,
        cachedName: String? = null,
        type: CallType = CallType.INCOMING,
        dateMillis: Long = now,
        durationSeconds: Long = 0,
    ) = CallLogEntry(id, number, cachedName, type, dateMillis, durationSeconds)

    @BeforeTest
    fun setUp() {
        viewModel = PhoneViewModel(
            repository = repo,
            permissions = permissions,
            nowMillis = { now },
            ioDispatcher = Dispatchers.Unconfined,
            externalScope = scope,
            speedDialStore = speedDialStore,
        )
        collectJob = scope.launch {
            viewModel.events.collect { events += it }
        }
    }

    @AfterTest
    fun tearDown() {
        collectJob?.cancel()
    }

    // ---------- 权限与加载 ----------

    @Test
    fun initialStateWaitsForResume() {
        val state = viewModel.state.value
        assertEquals(PermissionUiState.CHECKING, state.callLogPermission)
        assertEquals(PermissionUiState.CHECKING, state.contactsPermission)
        assertEquals(PhoneTab.DIALER, state.tab)
        assertEquals("", state.dialInput)
        assertTrue(state.callLogSections.isEmpty())
        assertTrue(state.filteredContacts.isEmpty())
    }

    @Test
    fun resumeWithoutPermissionsShowsOnboardingAndSkipsLoading() {
        viewModel.onResume()
        val state = viewModel.state.value
        assertEquals(PermissionUiState.ONBOARDING, state.callLogPermission)
        assertEquals(PermissionUiState.ONBOARDING, state.contactsPermission)
        assertEquals(0, repo.callLogLoads)
        assertEquals(0, repo.contactLoads)
        assertTrue(events.isEmpty())
    }

    @Test
    fun resumeAfterDenialShowsDenied() {
        permissions.requested += PhonePermissions.READ_CALL_LOG
        permissions.requested += PhonePermissions.READ_CONTACTS
        viewModel.onResume()
        val state = viewModel.state.value
        assertEquals(PermissionUiState.DENIED, state.callLogPermission)
        assertEquals(PermissionUiState.DENIED, state.contactsPermission)
        assertEquals(0, repo.callLogLoads)
        assertEquals(0, repo.contactLoads)
    }

    @Test
    fun resumeWithGrantedPermissionsLoadsCallLogsAndContacts() {
        permissions.callLog = true
        permissions.contacts = true
        repo.callLogs = listOf(
            entry(1, "13800138000", type = CallType.INCOMING, dateMillis = millis(2026, 12, 28, 9, 30), durationSeconds = 30),
            entry(2, "010-88886666", type = CallType.MISSED, dateMillis = millis(2026, 12, 27, 23, 0)),
        )
        repo.contacts = listOf(PhoneContact(1, "张三", "13800138000"))

        viewModel.onResume()
        val state = viewModel.state.value

        assertEquals(PermissionUiState.GRANTED, state.callLogPermission)
        assertEquals(PermissionUiState.GRANTED, state.contactsPermission)
        assertEquals(1, repo.callLogLoads)
        assertEquals(1, repo.contactLoads)
        assertEquals(PhoneRepository.DEFAULT_CALL_LOG_LIMIT, repo.lastLimit)
        assertTrue(state.callLogLoaded)
        assertFalse(state.callLogLoading)
        assertNull(state.callLogError)
        assertEquals(2, state.callLogs.size)
        assertEquals(listOf("今天", "昨天"), state.callLogSections.map { it.title })
        // 联系人加载完成后，通话记录标题用本地联系人补全为「张三」。
        val first = state.callLogSections[0].entries[0]
        assertEquals("张三", CallLogRules.displayTitle(first, CallLogRules.directory(state.contacts)))
        assertEquals(1, state.missedCount)
        assertEquals(2, state.filteredCallCount)
        assertEquals(listOf("张三"), state.filteredContacts.map { it.name })
        assertTrue(state.contactsLoaded)
        assertFalse(state.contactsLoading)
    }

    @Test
    fun loadMoreIncreasesLimitAndStopsWhenAllLoaded() {
        permissions.callLog = true
        repo.callLogs = (1L..600L).map { id ->
            entry(id, "13800138${(id % 1000).toString().padStart(3, '0')}", dateMillis = now - id * 60_000)
        }
        viewModel.onResume()

        var state = viewModel.state.value
        assertEquals(PhoneRepository.DEFAULT_CALL_LOG_LIMIT, repo.lastLimit)
        assertEquals(500, state.callLogs.size)
        assertEquals(PhoneRepository.DEFAULT_CALL_LOG_LIMIT, state.callLogLimit)
        assertTrue(state.callLogCanLoadMore)

        viewModel.loadMoreCallLogs()
        state = viewModel.state.value
        assertEquals(1000, repo.lastLimit)
        assertEquals(1000, state.callLogLimit)
        assertEquals(600, state.callLogs.size)
        assertFalse(state.callLogCanLoadMore)
        assertFalse(state.callLogLoading)
        assertEquals(2, repo.callLogLoads)

        // 已加载完全部记录后再次调用不会重复请求。
        viewModel.loadMoreCallLogs()
        assertEquals(2, repo.callLogLoads)
    }

    @Test
    fun loadMoreFailureKeepsExistingLogsAndNotifies() {
        permissions.callLog = true
        repo.callLogs = (1L..500L).map { id ->
            entry(id, "13800138${(id % 1000).toString().padStart(3, '0')}", dateMillis = now - id * 60_000)
        }
        viewModel.onResume()
        assertTrue(viewModel.state.value.callLogCanLoadMore)

        repo.callLogError = IllegalStateException("boom")
        viewModel.loadMoreCallLogs()

        val state = viewModel.state.value
        assertEquals(500, state.callLogs.size)
        assertEquals(PhoneRepository.DEFAULT_CALL_LOG_LIMIT, state.callLogLimit)
        assertFalse(state.callLogLoading)
        assertTrue(state.callLogCanLoadMore)
        assertEvents(PhoneEvent.Message("加载更多通话记录失败，请稍后重试"))
    }

    @Test
    fun resumeWithGrantedPermissionsAndEmptyDataIsLoadedState() {
        permissions.callLog = true
        permissions.contacts = true
        viewModel.onResume()
        val state = viewModel.state.value
        assertTrue(state.callLogLoaded)
        assertTrue(state.contactsLoaded)
        assertTrue(state.callLogSections.isEmpty())
        assertTrue(state.filteredContacts.isEmpty())
        assertNull(state.callLogError)
        assertNull(state.contactsError)
    }

    @Test
    fun resumeAfterRevokeClearsLoadedDataAndShowsDenied() {
        permissions.callLog = true
        permissions.contacts = true
        repo.callLogs = listOf(entry(1, "13800138000"))
        repo.contacts = listOf(PhoneContact(1, "张三", "13800138000"))
        viewModel.onResume()
        viewModel.onDigit('1')
        assertEquals(listOf("张三"), viewModel.state.value.dialMatches.map { it.name })

        permissions.callLog = false
        permissions.contacts = false
        permissions.requested += PhonePermissions.READ_CALL_LOG
        permissions.requested += PhonePermissions.READ_CONTACTS
        viewModel.onResume()

        val state = viewModel.state.value
        assertEquals(PermissionUiState.DENIED, state.callLogPermission)
        assertEquals(PermissionUiState.DENIED, state.contactsPermission)
        assertTrue(state.callLogs.isEmpty())
        assertTrue(state.callLogSections.isEmpty())
        assertFalse(state.callLogLoaded)
        assertTrue(state.contacts.isEmpty())
        assertTrue(state.filteredContacts.isEmpty())
        assertTrue(state.dialMatches.isEmpty())
        assertEquals("1", state.dialInput)
    }

    @Test
    fun securityExceptionMarksReadPermissionDenied() {
        permissions.callLog = true
        permissions.contacts = true
        repo.callLogError = SecurityException("no call log")
        repo.contactsError = SecurityException("no contacts")
        viewModel.onResume()
        val state = viewModel.state.value
        assertEquals(PermissionUiState.DENIED, state.callLogPermission)
        assertEquals(PermissionUiState.DENIED, state.contactsPermission)
        assertNull(state.callLogError)
        assertNull(state.contactsError)
        assertFalse(state.callLogLoading)
        assertFalse(state.contactsLoading)
    }

    @Test
    fun genericCallLogErrorSetsMessageAndRetryRecovers() {
        permissions.callLog = true
        repo.callLogError = IllegalStateException("boom")
        viewModel.onResume()

        assertEquals("读取通话记录失败，请稍后重试", viewModel.state.value.callLogError)
        assertFalse(viewModel.state.value.callLogLoaded)
        assertFalse(viewModel.state.value.callLogLoading)

        repo.callLogError = null
        repo.callLogs = listOf(entry(1, "13800138000"))
        viewModel.retryCallLogs()

        val state = viewModel.state.value
        assertNull(state.callLogError)
        assertTrue(state.callLogLoaded)
        assertEquals(1, state.callLogs.size)
        assertEquals(2, repo.callLogLoads)
    }

    @Test
    fun genericContactsErrorSetsMessageAndRetryRecovers() {
        permissions.contacts = true
        repo.contactsError = IllegalStateException("boom")
        viewModel.onResume()

        assertEquals("读取联系人失败，请稍后重试", viewModel.state.value.contactsError)
        assertFalse(viewModel.state.value.contactsLoaded)
        assertFalse(viewModel.state.value.contactsLoading)

        repo.contactsError = null
        repo.contacts = listOf(PhoneContact(1, "张三", "13800138000"))
        viewModel.retryContacts()

        val state = viewModel.state.value
        assertNull(state.contactsError)
        assertTrue(state.contactsLoaded)
        assertEquals(1, state.contacts.size)
        assertEquals(2, repo.contactLoads)
    }

    @Test
    fun retryWithoutPermissionDoesNotLoad() {
        viewModel.retryCallLogs()
        viewModel.retryContacts()
        assertEquals(0, repo.callLogLoads)
        assertEquals(0, repo.contactLoads)
    }

    // ---------- 权限申请与结果 ----------

    @Test
    fun permissionRequestsEmitEventsAndSettingsDelegates() {
        viewModel.requestCallLogPermission()
        viewModel.requestContactsPermission()
        viewModel.notify("提示")
        viewModel.openAppSettings()

        assertEquals(
            listOf(
                PhoneEvent.RequestPermission(PhonePermissions.READ_CALL_LOG),
                PhoneEvent.RequestPermission(PhonePermissions.READ_CONTACTS),
                PhoneEvent.Message("提示"),
            ),
            events,
        )
        assertEquals(1, permissions.settingsOpened)
    }

    @Test
    fun readPermissionResultMarksRequestedLoadsAndDenies() {
        repo.callLogs = listOf(entry(1, "13800138000", dateMillis = millis(2026, 12, 28, 9, 30)))
        repo.contacts = listOf(PhoneContact(1, "张三", "13800138000"))

        viewModel.onReadPermissionResult(PhonePermissions.READ_CALL_LOG, granted = true)
        var state = viewModel.state.value
        assertEquals(PermissionUiState.GRANTED, state.callLogPermission)
        assertEquals(1, repo.callLogLoads)
        assertEquals(1, state.callLogs.size)
        assertTrue(PhonePermissions.READ_CALL_LOG in permissions.requested)
        // 联系人尚未加载，标题先显示格式化号码。
        val first = state.callLogSections[0].entries[0]
        assertEquals("138 0013 8000", CallLogRules.displayTitle(first, CallLogRules.directory(state.contacts)))

        viewModel.onReadPermissionResult(PhonePermissions.READ_CONTACTS, granted = false)
        state = viewModel.state.value
        assertEquals(PermissionUiState.DENIED, state.contactsPermission)
        assertEquals(0, repo.contactLoads)
        assertTrue(PhonePermissions.READ_CONTACTS in permissions.requested)

        viewModel.onReadPermissionResult(PhonePermissions.READ_CONTACTS, granted = true)
        state = viewModel.state.value
        assertEquals(PermissionUiState.GRANTED, state.contactsPermission)
        assertEquals(1, repo.contactLoads)
        assertEquals(listOf("张三"), state.contacts.map { it.name })
        // 联系人加载完成后通话记录标题补全为「张三」。
        val rebuilt = state.callLogSections[0].entries[0]
        assertEquals("张三", CallLogRules.displayTitle(rebuilt, CallLogRules.directory(state.contacts)))
    }

    @Test
    fun readPermissionResultIgnoresUnknownPermission() {
        viewModel.onReadPermissionResult("android.permission.CAMERA", granted = true)
        assertEquals(PermissionUiState.CHECKING, viewModel.state.value.callLogPermission)
        assertEquals(PermissionUiState.CHECKING, viewModel.state.value.contactsPermission)
        assertTrue("android.permission.CAMERA" in permissions.requested)
    }

    // ---------- 拨号盘与联想 ----------

    @Test
    fun digitInputBuildsNumberAndMatchesContacts() {
        permissions.contacts = true
        repo.contacts = listOf(
            PhoneContact(1, "张三", "13800138000"),
            PhoneContact(2, "李四", "13912345678"),
        )
        viewModel.onResume()

        viewModel.onDigit('1')
        viewModel.onDigit('3')
        viewModel.onDigit('8')
        var state = viewModel.state.value
        assertEquals("138", state.dialInput)
        assertEquals(listOf("张三"), state.dialMatches.map { it.name })

        viewModel.onBackspace()
        assertEquals("13", viewModel.state.value.dialInput)
        viewModel.onDigit('x')
        assertEquals("13", viewModel.state.value.dialInput)

        viewModel.onClearDial()
        state = viewModel.state.value
        assertEquals("", state.dialInput)
        assertTrue(state.dialMatches.isEmpty())
    }

    @Test
    fun longPressZeroInsertsPlusAndT9DigitsMatchPinyinInitials() {
        permissions.contacts = true
        repo.contacts = listOf(PhoneContact(1, "张三", "13800138000"))
        viewModel.onResume()

        viewModel.onZeroLongPress()
        assertEquals("+", viewModel.state.value.dialInput)
        viewModel.onZeroLongPress()
        assertEquals("+0", viewModel.state.value.dialInput)
        viewModel.onDigit('1')
        assertEquals("+01", viewModel.state.value.dialInput)

        viewModel.onClearDial()
        viewModel.onDigit('9')
        viewModel.onDigit('7')
        val state = viewModel.state.value
        assertEquals("97", state.dialInput)
        assertEquals(listOf("张三"), state.dialMatches.map { it.name })
    }

    @Test
    fun selectContactFillsDialInputAndRefreshesMatches() {
        permissions.contacts = true
        repo.contacts = listOf(PhoneContact(1, "张三", "138 0013 8000"))
        viewModel.onResume()

        viewModel.selectContact(PhoneContact(1, "张三", "138 0013 8000"))
        val state = viewModel.state.value
        assertEquals("13800138000", state.dialInput)
        assertEquals(listOf("张三"), state.dialMatches.map { it.name })
    }

    @Test
    fun selectContactWithoutDigitsFallsBackToRawNumber() {
        viewModel.selectContact(PhoneContact(9, "内线", "分机"))
        assertEquals("分机", viewModel.state.value.dialInput)
    }

    @Test
    fun selectTabUpdatesTab() {
        viewModel.selectTab(PhoneTab.RECENTS)
        assertEquals(PhoneTab.RECENTS, viewModel.state.value.tab)
        viewModel.selectTab(PhoneTab.CONTACTS)
        assertEquals(PhoneTab.CONTACTS, viewModel.state.value.tab)
    }

    @Test
    fun resumeDoesNotResetSelectedTab() {
        viewModel.selectTab(PhoneTab.CONTACTS)
        viewModel.onResume()
        assertEquals(PhoneTab.CONTACTS, viewModel.state.value.tab)
    }

    // ---------- 拨号盘粘贴 ----------

    @Test
    fun pasteNumberReplacesInputRefreshesMatchesAndNotifies() {
        permissions.contacts = true
        repo.contacts = listOf(PhoneContact(1, "张三", "13800138000"))
        viewModel.onResume()
        viewModel.onDigit('9')
        events.clear()

        viewModel.onPasteNumber(" +86 138-0013-8000 ")

        val state = viewModel.state.value
        assertEquals("+8613800138000", state.dialInput)
        assertEquals(listOf("张三"), state.dialMatches.map { it.name })
        assertEvents(PhoneEvent.Message("已粘贴号码"))
    }

    @Test
    fun pasteNumberRejectsBlankAndInvalidTextWithoutChangingInput() {
        viewModel.onDigit('1')
        viewModel.onDigit('2')

        viewModel.onPasteNumber("   ")
        viewModel.onPasteNumber("张三 13800138000")
        viewModel.onPasteNumber("1234")

        assertEquals("12", viewModel.state.value.dialInput)
        assertEvents(
            PhoneEvent.Message("剪贴板为空"),
            PhoneEvent.Message("剪贴板没有可粘贴的号码"),
            PhoneEvent.Message("剪贴板没有可粘贴的号码"),
        )
    }

    // ---------- 通话记录筛选 ----------

    @Test
    fun callLogQueryAndMissedFilterRebuildSections() {
        permissions.callLog = true
        permissions.contacts = true
        repo.callLogs = listOf(
            entry(1, "13800138000", type = CallType.MISSED, dateMillis = millis(2026, 12, 28, 9, 30)),
            entry(2, "+8613912345678", cachedName = "李四", type = CallType.OUTGOING, dateMillis = millis(2026, 12, 27, 23, 0)),
            entry(3, "010-88886666", type = CallType.MISSED, dateMillis = millis(2026, 12, 26, 12, 0)),
        )
        repo.contacts = listOf(PhoneContact(1, "张三", "13800138000"))
        viewModel.onResume()

        viewModel.onCallLogQueryChange("张")
        var state = viewModel.state.value
        assertEquals(1, state.filteredCallCount)
        assertEquals(listOf("今天"), state.callLogSections.map { it.title })
        assertTrue(state.callLogFiltersActive)

        viewModel.onMissedOnlyChange(true)
        state = viewModel.state.value
        assertEquals(1, state.filteredCallCount)
        assertEquals(2, state.missedCount)

        viewModel.onCallLogQueryChange("李四")
        state = viewModel.state.value
        assertEquals(0, state.filteredCallCount)
        assertTrue(state.callLogSections.isEmpty())

        viewModel.clearCallLogFilters()
        state = viewModel.state.value
        assertEquals("", state.callLogQuery)
        assertFalse(state.missedOnly)
        assertEquals(3, state.filteredCallCount)
        assertEquals(listOf("今天", "昨天", "12月26日 周六"), state.callLogSections.map { it.title })
        assertFalse(state.callLogFiltersActive)

        viewModel.onMissedOnlyChange(true)
        assertEquals(2, viewModel.state.value.filteredCallCount)
    }

    @Test
    fun callLogQueryMatchesPinyinT9AndAllContactNumbers() {
        permissions.callLog = true
        permissions.contacts = true
        repo.contacts = listOf(
            PhoneContact(
                id = 1,
                name = "张三",
                number = "13800138000",
                numbers = listOf("13800138000", "010-88886666"),
            ),
            PhoneContact(id = 2, name = "李四", number = "13912345678"),
        )
        repo.callLogs = listOf(
            entry(1, "13800138000", type = CallType.MISSED, dateMillis = millis(2026, 12, 28, 9, 30)),
            entry(2, "13912345678", type = CallType.OUTGOING, dateMillis = millis(2026, 12, 27, 23, 0)),
        )
        viewModel.onResume()

        viewModel.onCallLogQueryChange("zs")
        assertEquals(listOf(1L), viewModel.state.value.callLogSections.flatMap { it.entries }.map { it.id })

        viewModel.onCallLogQueryChange("97")
        assertEquals(listOf(1L), viewModel.state.value.callLogSections.flatMap { it.entries }.map { it.id })

        viewModel.onCallLogQueryChange("8888")
        assertEquals(listOf(1L), viewModel.state.value.callLogSections.flatMap { it.entries }.map { it.id })

        viewModel.onCallLogQueryChange("lisi")
        assertEquals(listOf(2L), viewModel.state.value.callLogSections.flatMap { it.entries }.map { it.id })

        viewModel.onCallLogQueryChange("LS")
        assertEquals(listOf(2L), viewModel.state.value.callLogSections.flatMap { it.entries }.map { it.id })

        viewModel.onCallLogQueryChange("不存在")
        assertTrue(viewModel.state.value.callLogSections.isEmpty())
    }

    @Test
    fun nonAdjacentSameDayEntriesAreMergedInSections() {
        permissions.callLog = true
        repo.callLogs = listOf(
            entry(1, "13800138000", type = CallType.MISSED, dateMillis = millis(2026, 12, 28, 9, 30)),
            entry(2, "13800138000", type = CallType.MISSED, dateMillis = millis(2026, 12, 28, 9, 20)),
            entry(3, "13912345678", type = CallType.OUTGOING, dateMillis = millis(2026, 12, 28, 9, 10), durationSeconds = 12),
            entry(4, "13800138000", type = CallType.MISSED, dateMillis = millis(2026, 12, 28, 8, 0)),
        )
        viewModel.onResume()

        var state = viewModel.state.value
        assertEquals(4, state.callLogs.size)
        assertEquals(3, state.missedCount)
        val rows = state.callLogSections.single().entries
        assertEquals(listOf(1L, 3L), rows.map { it.id })
        assertEquals(3, rows.first().repeatCount)
        assertEquals(2, state.filteredCallCount)

        viewModel.onMissedOnlyChange(true)
        state = viewModel.state.value
        assertEquals(listOf(1L), state.callLogSections.single().entries.map { it.id })
        assertEquals(3, state.missedCount)
    }

    // ---------- 联系人筛选 ----------

    @Test
    fun contactsQueryFiltersAndClears() {
        permissions.contacts = true
        repo.contacts = listOf(
            PhoneContact(1, "张三", "13800138000"),
            PhoneContact(2, "李四", "13912345678"),
            PhoneContact(3, "王五", "010-12345678"),
        )
        viewModel.onResume()
        assertEquals(3, viewModel.state.value.filteredContacts.size)

        viewModel.onContactsQueryChange("zs")
        assertEquals(listOf("张三"), viewModel.state.value.filteredContacts.map { it.name })

        viewModel.onContactsQueryChange("1234")
        assertEquals(listOf("李四", "王五"), viewModel.state.value.filteredContacts.map { it.name })

        viewModel.clearContactsQuery()
        val state = viewModel.state.value
        assertEquals("", state.contactsQuery)
        assertEquals(listOf("李四", "王五", "张三"), state.filteredContacts.map { it.name })
    }

    // ---------- 呼叫下发 ----------

    @Test
    fun startCallWithPermissionLaunchesDirectCall() {
        permissions.callPhone = true
        viewModel.startCall("138 0013 8000")
        assertEvents(PhoneEvent.LaunchDirectCall("13800138000"))
    }

    @Test
    fun startCallUssdWithPermissionLaunchesDirectCall() {
        permissions.callPhone = true
        viewModel.startCall("*100#")
        assertEvents(PhoneEvent.LaunchDirectCall("*100#"))
    }

    @Test
    fun startCallInvalidNumberNotifiesWithoutRequestingPermission() {
        viewModel.startCall("")
        viewModel.startCall("   ")
        viewModel.startCall("abc")
        assertEvents(
            PhoneEvent.Message("请输入要拨打的号码"),
            PhoneEvent.Message("请输入要拨打的号码"),
            PhoneEvent.Message("号码无效，无法拨打"),
        )
    }

    @Test
    fun startCallWithoutPermissionRequestsThenDirectCallsWhenGranted() {
        permissions.callPhone = false
        viewModel.startCall("138 0013 8000")
        assertEvents(PhoneEvent.RequestPermission(PhonePermissions.CALL_PHONE))
        assertFalse(PhonePermissions.CALL_PHONE in permissions.requested)

        viewModel.onCallPermissionResult(granted = true)
        assertEvents(
            PhoneEvent.RequestPermission(PhonePermissions.CALL_PHONE),
            PhoneEvent.LaunchDirectCall("13800138000"),
        )
        assertTrue(PhonePermissions.CALL_PHONE in permissions.requested)

        // 没有待处理的呼叫时，再次回调不会重复下发。
        viewModel.onCallPermissionResult(granted = true)
        assertEquals(2, events.size)
    }

    @Test
    fun startCallDeniedFallsBackToSystemDialer() {
        permissions.callPhone = false
        viewModel.startCall("10086")
        viewModel.onCallPermissionResult(granted = false)
        assertEvents(
            PhoneEvent.RequestPermission(PhonePermissions.CALL_PHONE),
            PhoneEvent.LaunchDial("10086"),
        )
        assertTrue(PhonePermissions.CALL_PHONE in permissions.requested)
    }

    @Test
    fun fallbackToDialEmitsOnlyForValidNumbers() {
        viewModel.fallbackToDial("13800138000")
        assertEvents(PhoneEvent.LaunchDial("13800138000"))

        viewModel.fallbackToDial("abc")
        viewModel.fallbackToDial("")
        assertEquals(1, events.size)
    }

    @Test
    fun notifyEmitsMessageEvent() {
        viewModel.notify("没有可用的拨号应用")
        assertEvents(PhoneEvent.Message("没有可用的拨号应用"))
    }

    // ---------- 进程重建恢复 ----------

    @Test
    fun savedStateRestoresTabInputFiltersAndPaginationAcrossRecreation() {
        permissions.callLog = true
        permissions.contacts = true
        repo.callLogs = (1L..600L).map { id ->
            entry(
                id = id,
                number = if (id == 1L) "13800138000" else "139${id.toString().padStart(8, '0')}",
                type = if (id == 1L) CallType.MISSED else CallType.INCOMING,
                dateMillis = now - id * 60_000,
            )
        }
        repo.contacts = listOf(
            PhoneContact(1, "张三", "13800138000"),
            PhoneContact(2, "李四", "13912345678"),
        )
        val handle = SavedStateHandle()
        val first = PhoneViewModel(
            repository = repo,
            permissions = permissions,
            nowMillis = { now },
            ioDispatcher = Dispatchers.Unconfined,
            externalScope = scope,
            savedState = handle,
        )
        first.onResume()
        first.selectTab(PhoneTab.CONTACTS)
        first.onDigit('1')
        first.onDigit('3')
        first.onCallLogQueryChange("张")
        first.onMissedOnlyChange(true)
        first.onContactsQueryChange("ls")
        first.loadMoreCallLogs()
        assertEquals(1000, first.state.value.callLogLimit)

        val restored = PhoneViewModel(
            repository = repo,
            permissions = permissions,
            nowMillis = { now },
            ioDispatcher = Dispatchers.Unconfined,
            externalScope = scope,
            savedState = handle,
        )
        val beforeResume = restored.state.value
        assertEquals(PhoneTab.CONTACTS, beforeResume.tab)
        assertEquals("13", beforeResume.dialInput)
        assertEquals("张", beforeResume.callLogQuery)
        assertTrue(beforeResume.missedOnly)
        assertEquals("ls", beforeResume.contactsQuery)
        assertEquals(1000, beforeResume.callLogLimit)
        assertEquals(PermissionUiState.CHECKING, beforeResume.callLogPermission)
        assertTrue(beforeResume.callLogs.isEmpty())

        restored.onResume()
        val afterResume = restored.state.value
        assertEquals(1000, repo.lastLimit)
        assertEquals(600, afterResume.callLogs.size)
        assertEquals(1, afterResume.filteredCallCount)
        assertEquals(listOf("李四"), afterResume.filteredContacts.map { it.name })
        assertEquals(setOf("张三", "李四"), afterResume.dialMatches.map { it.name }.toSet())
    }

    @Test
    fun savedStateFallsBackWhenStoredTabOrLimitIsInvalid() {
        val handle = SavedStateHandle()
        handle[PhoneSavedState.TAB] = "UNKNOWN_TAB"
        handle[PhoneSavedState.CALL_LOG_LIMIT] = -10
        val restored = PhoneViewModel(
            repository = repo,
            permissions = permissions,
            nowMillis = { now },
            ioDispatcher = Dispatchers.Unconfined,
            externalScope = scope,
            savedState = handle,
        )
        val state = restored.state.value
        assertEquals(PhoneTab.DIALER, state.tab)
        assertEquals(PhoneRepository.DEFAULT_CALL_LOG_LIMIT, state.callLogLimit)
        assertEquals("", state.dialInput)
        assertEquals("", state.callLogQuery)
        assertFalse(state.missedOnly)
        assertEquals("", state.contactsQuery)
    }

    @Test
    fun savedStateFallsBackWhenStoredValueTypesAreUnexpected() {
        val handle = SavedStateHandle()
        handle[PhoneSavedState.TAB] = 42
        handle[PhoneSavedState.DIAL_INPUT] = 138
        handle[PhoneSavedState.CALL_LOG_QUERY] = true
        handle[PhoneSavedState.MISSED_ONLY] = "true"
        handle[PhoneSavedState.CONTACTS_QUERY] = 7L
        handle[PhoneSavedState.CALL_LOG_LIMIT] = "1000"
        handle[PhoneSavedState.PENDING_CALL] = 123
        val restored = PhoneViewModel(
            repository = repo,
            permissions = permissions,
            nowMillis = { now },
            ioDispatcher = Dispatchers.Unconfined,
            externalScope = scope,
            savedState = handle,
        )
        val state = restored.state.value
        assertEquals(PhoneTab.DIALER, state.tab)
        assertEquals("", state.dialInput)
        assertEquals("", state.callLogQuery)
        assertFalse(state.missedOnly)
        assertEquals("", state.contactsQuery)
        assertEquals(PhoneRepository.DEFAULT_CALL_LOG_LIMIT, state.callLogLimit)

        val restoredEvents = mutableListOf<PhoneEvent>()
        val job = scope.launch { restored.events.collect { restoredEvents += it } }
        restored.onCallPermissionResult(granted = true)
        assertTrue(restoredEvents.isEmpty())
        job.cancel()
    }

    @Test
    fun pendingCallSurvivesRecreationAndIsConsumedOnce() {
        permissions.callPhone = false
        val handle = SavedStateHandle()
        val first = PhoneViewModel(
            repository = repo,
            permissions = permissions,
            nowMillis = { now },
            ioDispatcher = Dispatchers.Unconfined,
            externalScope = scope,
            savedState = handle,
        )
        first.startCall("138 0013 8000")
        assertEquals("13800138000", handle.get<String>(PhoneSavedState.PENDING_CALL))

        val restored = PhoneViewModel(
            repository = repo,
            permissions = permissions,
            nowMillis = { now },
            ioDispatcher = Dispatchers.Unconfined,
            externalScope = scope,
            savedState = handle,
        )
        val restoredEvents = mutableListOf<PhoneEvent>()
        val job = scope.launch {
            restored.events.collect { restoredEvents += it }
        }
        restored.onCallPermissionResult(granted = true)
        assertEquals(listOf<PhoneEvent>(PhoneEvent.LaunchDirectCall("13800138000")), restoredEvents)
        assertNull(handle.get<String>(PhoneSavedState.PENDING_CALL))

        // 再次回调不会重复拨出，重建后也不会残留待拨号码。
        restored.onCallPermissionResult(granted = true)
        assertEquals(1, restoredEvents.size)
        assertNull(handle.get<String>(PhoneSavedState.PENDING_CALL))
        job.cancel()
    }

    @Test
    fun loadMoreSecurityExceptionMarksCallLogPermissionDenied() {
        permissions.callLog = true
        repo.callLogs = (1L..500L).map { id ->
            entry(id, "13800138${(id % 1000).toString().padStart(3, '0')}", dateMillis = now - id * 60_000)
        }
        viewModel.onResume()
        assertTrue(viewModel.state.value.callLogCanLoadMore)

        repo.callLogError = SecurityException("revoked")
        viewModel.loadMoreCallLogs()

        val state = viewModel.state.value
        assertEquals(PermissionUiState.DENIED, state.callLogPermission)
        assertFalse(state.callLogLoading)
        assertEquals(500, state.callLogs.size)
        assertEquals(PhoneRepository.DEFAULT_CALL_LOG_LIMIT, state.callLogLimit)
        assertTrue(events.isEmpty())
    }

    @Test
    fun resumeAfterRevokeResetsPaginationLimitAndStopsLoadMore() {
        permissions.callLog = true
        repo.callLogs = (1L..600L).map { id ->
            entry(id, "13800138${(id % 1000).toString().padStart(3, '0')}", dateMillis = now - id * 60_000)
        }
        viewModel.onResume()
        viewModel.loadMoreCallLogs()
        assertEquals(1000, viewModel.state.value.callLogLimit)
        val loadsBeforeRevoke = repo.callLogLoads

        permissions.callLog = false
        permissions.requested += PhonePermissions.READ_CALL_LOG
        viewModel.onResume()

        val state = viewModel.state.value
        assertEquals(PermissionUiState.DENIED, state.callLogPermission)
        assertEquals(PhoneRepository.DEFAULT_CALL_LOG_LIMIT, state.callLogLimit)
        assertFalse(state.callLogCanLoadMore)
        viewModel.loadMoreCallLogs()
        assertEquals(loadsBeforeRevoke, repo.callLogLoads)
    }

    @Test
    fun retryFailureKeepsExistingDataAndLoadedState() {
        permissions.callLog = true
        permissions.contacts = true
        repo.callLogs = listOf(entry(1, "13800138000"))
        repo.contacts = listOf(PhoneContact(1, "张三", "13800138000"))
        viewModel.onResume()

        repo.callLogError = IllegalStateException("boom")
        repo.contactsError = IllegalStateException("boom")
        viewModel.retryCallLogs()
        viewModel.retryContacts()

        val state = viewModel.state.value
        assertEquals(1, state.callLogs.size)
        assertEquals(1, state.contacts.size)
        assertTrue(state.callLogLoaded)
        assertTrue(state.contactsLoaded)
        assertNull(state.callLogError)
        assertNull(state.contactsError)
        assertFalse(state.callLogLoading)
        assertFalse(state.contactsLoading)
    }

    @Test
    fun contactsQueryAndDialMatchesApplyAfterDeferredLoad() {
        repo.contacts = listOf(
            PhoneContact(1, "张三", "13800138000"),
            PhoneContact(2, "李四", "13912345678"),
        )
        viewModel.onContactsQueryChange("ls")
        viewModel.onDigit('1')
        assertTrue(viewModel.state.value.filteredContacts.isEmpty())
        assertTrue(viewModel.state.value.dialMatches.isEmpty())

        permissions.contacts = true
        viewModel.onResume()

        val state = viewModel.state.value
        assertEquals(listOf("李四"), state.filteredContacts.map { it.name })
        assertEquals(setOf("张三", "李四"), state.dialMatches.map { it.name }.toSet())
        assertEquals("ls", state.contactsQuery)
        assertEquals("1", state.dialInput)
    }

    @Test
    fun quickDialSetClearAndPersistence() {
        assertEquals("", viewModel.state.value.quickDials['2'].orEmpty())
        assertTrue(viewModel.setQuickDial('2', "138 0013 8000"))
        assertEquals("13800138000", viewModel.state.value.quickDials['2'])
        assertEquals("已设置快速拨号 2", (events.single() as PhoneEvent.Message).text)

        val reloaded = PhoneViewModel(
            repository = repo,
            permissions = permissions,
            nowMillis = { now },
            ioDispatcher = Dispatchers.Unconfined,
            externalScope = scope,
            speedDialStore = speedDialStore,
        )
        assertEquals("13800138000", reloaded.state.value.quickDials['2'])

        viewModel.clearQuickDial('2')
        assertNull(viewModel.state.value.quickDials['2'])
        val cleared = PhoneViewModel(
            repository = repo,
            permissions = permissions,
            nowMillis = { now },
            ioDispatcher = Dispatchers.Unconfined,
            externalScope = scope,
            speedDialStore = speedDialStore,
        )
        assertTrue(cleared.state.value.quickDials.isEmpty())
        assertEvents(
            PhoneEvent.Message("已设置快速拨号 2"),
            PhoneEvent.Message("已清除快速拨号 2"),
        )
    }

    @Test
    fun quickDialInvalidSaveIsRejectedAndKeepsState() {
        assertFalse(viewModel.setQuickDial('3', "abc"))
        assertFalse(viewModel.setQuickDial('3', "*100#"))
        assertFalse(viewModel.setQuickDial('*', "10086"))
        assertTrue(viewModel.state.value.quickDials.isEmpty())
        assertEvents(
            PhoneEvent.Message("号码无效，无法保存"),
            PhoneEvent.Message("号码无效，无法保存"),
        )
    }

    @Test
    fun quickDialStartCallUsesAssignedNumber() {
        assertFalse(viewModel.startQuickDial('1'))
        permissions.callPhone = true
        assertTrue(viewModel.setQuickDial('1', "10086"))
        events.clear()

        assertTrue(viewModel.startQuickDial('1'))
        assertEvents(PhoneEvent.LaunchDirectCall("10086"))
        assertFalse(viewModel.startQuickDial('2'))
    }

    @Test
    fun mergedCallLogSectionKeepsIndividualCallDetails() {
        permissions.callLog = true
        repo.callLogs = listOf(
            entry(1, "13800138000", type = CallType.INCOMING, dateMillis = millis(2026, 12, 28, 9, 30), durationSeconds = 30),
            entry(2, "138 0013 8000", type = CallType.INCOMING, dateMillis = millis(2026, 12, 28, 9, 10), durationSeconds = 15),
        )
        viewModel.onResume()

        val section = viewModel.state.value.callLogSections.single()
        val merged = section.entries.single()
        assertEquals("今天", section.title)
        assertEquals(2, merged.repeatCount)
        assertEquals(45, merged.durationSeconds)
        assertEquals(listOf(1L, 2L), merged.calls.map { it.id })
        assertEquals(listOf(30L, 15L), merged.calls.map { it.durationSeconds })
        assertTrue(CallLogRules.hasCallDetails(merged))
    }
}
