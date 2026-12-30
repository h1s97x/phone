package com.zenkit.phone.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zenkit.phone.data.InMemorySpeedDialStore
import com.zenkit.phone.data.PermissionGateway
import com.zenkit.phone.data.PhoneRepository
import com.zenkit.phone.data.SpeedDialStore
import com.zenkit.phone.domain.calllog.CallCoordinator
import com.zenkit.phone.domain.calllog.CallLogRules
import com.zenkit.phone.domain.calllog.CallPlan
import com.zenkit.phone.domain.contacts.ContactSearch
import com.zenkit.phone.domain.dialer.DialMatcher
import com.zenkit.phone.domain.dialer.DialerInput
import com.zenkit.phone.domain.dialer.QuickDial
import com.zenkit.phone.domain.format.PhoneNumber
import com.zenkit.phone.domain.model.PhoneContact
import com.zenkit.phone.permissions.PhonePermissions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 电话主界面唯一 ViewModel：拨号输入、通话记录 / 联系人加载与筛选、权限状态、呼叫下发。
 *
 * @param externalScope 可注入协程作用域（单测用）；为空时使用 [viewModelScope]。
 * @param ioDispatcher 数据读取所在调度器（单测可注入 Unconfined）。
 * @param savedState 进程重建恢复页签、拨号输入、筛选与分页上限；单测可不传。
 */
class PhoneViewModel(
    private val repository: PhoneRepository,
    private val permissions: PermissionGateway,
    private val nowMillis: () -> Long = { System.currentTimeMillis() },
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val externalScope: CoroutineScope? = null,
    private val savedState: SavedStateHandle? = null,
    private val speedDialStore: SpeedDialStore = InMemorySpeedDialStore(),
) : ViewModel() {

    private val scope: CoroutineScope get() = externalScope ?: viewModelScope

    private val _state = MutableStateFlow(restoreState())
    val state: StateFlow<PhoneUiState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<PhoneEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<PhoneEvent> = _events.asSharedFlow()

    private var callLogJob: Job? = null
    private var contactsJob: Job? = null
    private var pendingCall: String? = savedState?.readString(PhoneSavedState.PENDING_CALL)

    private fun restoreState(): PhoneUiState {
        val quickDials = loadQuickDials()
        val handle = savedState ?: return PhoneUiState(quickDials = quickDials)
        val tab = handle.readString(PhoneSavedState.TAB)
            ?.let { name -> PhoneTab.entries.firstOrNull { it.name == name } }
            ?: PhoneTab.DIALER
        val limit = handle.readInt(PhoneSavedState.CALL_LOG_LIMIT)
            ?.takeIf { it in PhoneRepository.DEFAULT_CALL_LOG_LIMIT..PhoneRepository.MAX_CALL_LOG_LIMIT }
            ?: PhoneRepository.DEFAULT_CALL_LOG_LIMIT
        return PhoneUiState(
            tab = tab,
            dialInput = handle.readString(PhoneSavedState.DIAL_INPUT).orEmpty(),
            callLogQuery = handle.readString(PhoneSavedState.CALL_LOG_QUERY).orEmpty(),
            missedOnly = handle.readBoolean(PhoneSavedState.MISSED_ONLY) ?: false,
            contactsQuery = handle.readString(PhoneSavedState.CONTACTS_QUERY).orEmpty(),
            callLogLimit = limit,
            quickDials = quickDials,
        )
    }

    private fun loadQuickDials(): Map<Char, String> = speedDialStore.load()
        .mapNotNull { (slot, number) ->
            if (!QuickDial.isSlot(slot)) return@mapNotNull null
            QuickDial.normalize(number)?.let { slot to it }
        }
        .toMap()

    private fun updateState(transform: (PhoneUiState) -> PhoneUiState) {
        val next = _state.updateAndGet(transform)
        persistState(next)
    }

    private fun persistState(state: PhoneUiState) {
        val handle = savedState ?: return
        handle[PhoneSavedState.TAB] = state.tab.name
        handle[PhoneSavedState.DIAL_INPUT] = state.dialInput
        handle[PhoneSavedState.CALL_LOG_QUERY] = state.callLogQuery
        handle[PhoneSavedState.MISSED_ONLY] = state.missedOnly
        handle[PhoneSavedState.CONTACTS_QUERY] = state.contactsQuery
        handle[PhoneSavedState.CALL_LOG_LIMIT] = state.callLogLimit
    }

    /** 每次回到前台调用：同步权限状态，已授权时刷新通话记录与联系人。 */
    fun onResume() {
        val callLogGranted = permissions.hasCallLog()
        val contactsGranted = permissions.hasContacts()
        updateState {
            it.copy(
                callLogPermission = permissionState(callLogGranted, PhonePermissions.READ_CALL_LOG),
                contactsPermission = permissionState(contactsGranted, PhonePermissions.READ_CONTACTS),
            )
        }
        if (callLogGranted) {
            loadCallLogs()
        } else {
            callLogJob?.cancel()
            updateState {
                it.copy(
                    callLogs = emptyList(),
                    callLogSections = emptyList(),
                    callLogLoaded = false,
                    callLogLoading = false,
                    callLogError = null,
                    callLogLimit = PhoneRepository.DEFAULT_CALL_LOG_LIMIT,
                )
            }
        }
        if (contactsGranted) {
            loadContacts()
        } else {
            contactsJob?.cancel()
            updateState {
                it.copy(
                    contacts = emptyList(),
                    filteredContacts = emptyList(),
                    contactsLoaded = false,
                    contactsLoading = false,
                    contactsError = null,
                    dialMatches = emptyList(),
                )
            }
        }
    }

    // ---------- 导航与拨号输入 ----------

    fun selectTab(tab: PhoneTab) {
        updateState { it.copy(tab = tab) }
    }

    fun onDigit(digit: Char) {
        updateDialInput(DialerInput.append(_state.value.dialInput, digit))
    }

    fun onZeroLongPress() {
        updateDialInput(DialerInput.longPressZero(_state.value.dialInput))
    }

    /** 保存快速拨号 / 语音信箱绑定（长按键盘 1–9 打开的弹窗）。 */
    fun setQuickDial(slot: Char, raw: String): Boolean {
        if (!QuickDial.isSlot(slot)) return false
        val number = QuickDial.normalize(raw)
        if (number == null) {
            notify("号码无效，无法保存")
            return false
        }
        speedDialStore.put(slot, number)
        updateState { it.copy(quickDials = it.quickDials + (slot to number)) }
        notify("已设置${QuickDial.title(slot)}")
        return true
    }

    /** 清除快速拨号 / 语音信箱绑定。 */
    fun clearQuickDial(slot: Char) {
        if (!QuickDial.isSlot(slot) || slot !in _state.value.quickDials) return
        speedDialStore.put(slot, null)
        updateState { it.copy(quickDials = it.quickDials - slot) }
        notify("已清除${QuickDial.title(slot)}")
    }

    /** 拨打已绑定的快速拨号号码；未绑定时返回 false。 */
    fun startQuickDial(slot: Char): Boolean {
        val number = _state.value.quickDials[slot] ?: return false
        startCall(number)
        return true
    }

    fun onBackspace() {
        updateDialInput(DialerInput.backspace(_state.value.dialInput))
    }

    fun onClearDial() {
        updateDialInput(DialerInput.clear())
    }

    /** 点击拨号联想项：把联系人号码填入拨号盘，等待用户确认拨出。 */
    fun selectContact(contact: PhoneContact) {
        val target = PhoneNumber.dialTarget(contact.number).ifEmpty { contact.number }
        updateDialInput(target)
    }

    /**
     * 粘贴剪贴板号码：仅接受 [DialerInput.pastedNumber] 校验通过的常规号码，
     * 合法时替换拨号盘输入并刷新联想；为空或不合法的内容只提示，不修改当前输入。
     */
    fun onPasteNumber(raw: String) {
        val pasted = DialerInput.pastedNumber(raw)
        if (pasted == null) {
            notify(if (raw.isBlank()) "剪贴板为空" else "剪贴板没有可粘贴的号码")
            return
        }
        updateDialInput(pasted)
        notify("已粘贴号码")
    }

    private fun updateDialInput(value: String) {
        updateState {
            it.copy(
                dialInput = value,
                dialMatches = DialMatcher.match(it.contacts, value),
            )
        }
    }

    // ---------- 通话记录 ----------

    fun onCallLogQueryChange(query: String) {
        updateState { it.copy(callLogQuery = query).rebuildCallLog() }
    }

    fun onMissedOnlyChange(missedOnly: Boolean) {
        updateState { it.copy(missedOnly = missedOnly).rebuildCallLog() }
    }

    fun clearCallLogFilters() {
        updateState { it.copy(callLogQuery = "", missedOnly = false).rebuildCallLog() }
    }

    fun retryCallLogs() {
        if (permissions.hasCallLog()) loadCallLogs()
    }

    /** 加载更多通话记录：每次在上限基础上增加一页，最高到 [PhoneRepository.MAX_CALL_LOG_LIMIT]。 */
    fun loadMoreCallLogs() {
        val current = _state.value
        if (current.callLogLoading || !current.callLogCanLoadMore || !permissions.hasCallLog()) return
        val nextLimit = minOf(
            current.callLogLimit + PhoneRepository.DEFAULT_CALL_LOG_LIMIT,
            PhoneRepository.MAX_CALL_LOG_LIMIT,
        )
        callLogJob?.cancel()
        updateState { it.copy(callLogLoading = true, callLogError = null) }
        callLogJob = scope.launch {
            val result = io { repository.loadCallLogs(nextLimit) }
            result.onSuccess { entries ->
                updateState {
                    it.copy(
                        callLogs = entries,
                        callLogLimit = nextLimit,
                        callLogLoaded = true,
                        callLogLoading = false,
                        callLogError = null,
                    ).rebuildCallLog()
                }
            }.onFailure { error ->
                if (error is SecurityException) {
                    updateState {
                        it.copy(
                            callLogLoading = false,
                            callLogPermission = PermissionUiState.DENIED,
                        )
                    }
                } else {
                    updateState { it.copy(callLogLoading = false) }
                    notify("加载更多通话记录失败，请稍后重试")
                }
            }
        }
    }

    private fun loadCallLogs() {
        callLogJob?.cancel()
        val limit = _state.value.callLogLimit
        val showLoading = !_state.value.callLogLoaded
        updateState { it.copy(callLogLoading = showLoading, callLogError = null) }
        callLogJob = scope.launch {
            val result = io { repository.loadCallLogs(limit) }
            result.onSuccess { entries ->
                updateState {
                    it.copy(
                        callLogs = entries,
                        callLogLoaded = true,
                        callLogLoading = false,
                        callLogError = null,
                    ).rebuildCallLog()
                }
            }.onFailure { error ->
                if (error is SecurityException) {
                    updateState {
                        it.copy(
                            callLogLoading = false,
                            callLogPermission = PermissionUiState.DENIED,
                        )
                    }
                } else {
                    updateState {
                        it.copy(
                            callLogLoading = false,
                            callLogError = if (it.callLogs.isEmpty()) "读取通话记录失败，请稍后重试" else it.callLogError,
                        )
                    }
                }
            }
        }
    }

    // ---------- 联系人 ----------

    fun onContactsQueryChange(query: String) {
        updateState {
            it.copy(
                contactsQuery = query,
                filteredContacts = ContactSearch.filter(it.contacts, query),
            )
        }
    }

    fun clearContactsQuery() {
        onContactsQueryChange("")
    }

    fun retryContacts() {
        if (permissions.hasContacts()) loadContacts()
    }

    private fun loadContacts() {
        contactsJob?.cancel()
        val showLoading = !_state.value.contactsLoaded
        updateState { it.copy(contactsLoading = showLoading, contactsError = null) }
        contactsJob = scope.launch {
            val result = io { repository.loadContacts() }
            result.onSuccess { list ->
                updateState { st ->
                    val contacts = ContactSearch.sort(list)
                    st.copy(
                        contacts = contacts,
                        filteredContacts = ContactSearch.filter(contacts, st.contactsQuery),
                        dialMatches = DialMatcher.match(contacts, st.dialInput),
                        contactsLoaded = true,
                        contactsLoading = false,
                        contactsError = null,
                    ).rebuildCallLog()
                }
            }.onFailure { error ->
                if (error is SecurityException) {
                    updateState {
                        it.copy(
                            contactsLoading = false,
                            contactsPermission = PermissionUiState.DENIED,
                        )
                    }
                } else {
                    updateState {
                        it.copy(
                            contactsLoading = false,
                            contactsError = if (it.contacts.isEmpty()) "读取联系人失败，请稍后重试" else it.contactsError,
                        )
                    }
                }
            }
        }
    }

    // ---------- 权限 ----------

    fun requestCallLogPermission() {
        _events.tryEmit(PhoneEvent.RequestPermission(PhonePermissions.READ_CALL_LOG))
    }

    fun requestContactsPermission() {
        _events.tryEmit(PhoneEvent.RequestPermission(PhonePermissions.READ_CONTACTS))
    }

    /** 通话记录 / 联系人权限弹窗返回后调用。 */
    fun onReadPermissionResult(permission: String, granted: Boolean) {
        permissions.markRequested(permission)
        when (permission) {
            PhonePermissions.READ_CALL_LOG -> {
                updateState {
                    it.copy(callLogPermission = if (granted) PermissionUiState.GRANTED else PermissionUiState.DENIED)
                }
                if (granted) loadCallLogs()
            }
            PhonePermissions.READ_CONTACTS -> {
                updateState {
                    it.copy(contactsPermission = if (granted) PermissionUiState.GRANTED else PermissionUiState.DENIED)
                }
                if (granted) loadContacts()
            }
        }
    }

    fun openAppSettings() {
        permissions.openAppSettings()
    }

    // ---------- 呼叫 ----------

    /**
     * 发起呼叫：已有 CALL_PHONE 权限时直接拨出；否则先申请权限，
     * 授权后直接拨出、拒绝后降级为打开系统拨号盘（ACTION_DIAL）。
     */
    fun startCall(raw: String) {
        val target = PhoneNumber.dialTarget(raw)
        if (target.isEmpty() || !PhoneNumber.canDial(target)) {
            notify(if (raw.isBlank()) "请输入要拨打的号码" else "号码无效，无法拨打")
            return
        }
        if (permissions.hasCallPhone()) {
            when (val plan = CallCoordinator.plan(target, hasCallPhone = true)) {
                is CallPlan.Direct -> _events.tryEmit(PhoneEvent.LaunchDirectCall(plan.number))
                is CallPlan.Dial -> _events.tryEmit(PhoneEvent.LaunchDial(plan.number))
                CallPlan.Invalid -> notify("号码无效，无法拨打")
            }
        } else {
            pendingCall = target
            savedState?.set(PhoneSavedState.PENDING_CALL, target)
            _events.tryEmit(PhoneEvent.RequestPermission(PhonePermissions.CALL_PHONE))
        }
    }

    /** CALL_PHONE 权限弹窗返回后调用。 */
    fun onCallPermissionResult(granted: Boolean) {
        permissions.markRequested(PhonePermissions.CALL_PHONE)
        val target = pendingCall ?: return
        pendingCall = null
        savedState?.remove<String>(PhoneSavedState.PENDING_CALL)
        when (val plan = CallCoordinator.afterPermission(target, granted)) {
            is CallPlan.Direct -> _events.tryEmit(PhoneEvent.LaunchDirectCall(plan.number))
            is CallPlan.Dial -> _events.tryEmit(PhoneEvent.LaunchDial(plan.number))
            CallPlan.Invalid -> notify("号码无效，无法拨打")
        }
    }

    /** ACTION_CALL 启动失败（权限被收回 / 无可用拨号应用）时降级到系统拨号盘。 */
    fun fallbackToDial(number: String) {
        val plan = CallCoordinator.afterPermission(number, granted = false)
        if (plan is CallPlan.Dial) {
            _events.tryEmit(PhoneEvent.LaunchDial(plan.number))
        }
    }

    fun notify(text: String) {
        _events.tryEmit(PhoneEvent.Message(text))
    }

    // ---------- 工具 ----------

    private fun PhoneUiState.rebuildCallLog(): PhoneUiState {
        val directory = CallLogRules.directory(contacts)
        val contactDirectory = CallLogRules.contactDirectory(contacts)
        val merged = CallLogRules.merge(callLogs)
        val filtered = CallLogRules.filter(merged, callLogQuery, missedOnly, directory, contactDirectory)
        return copy(callLogSections = CallLogRules.group(filtered, nowMillis()))
    }

    private fun permissionState(granted: Boolean, permission: String): PermissionUiState = when {
        granted -> PermissionUiState.GRANTED
        permissions.wasRequested(permission) -> PermissionUiState.DENIED
        else -> PermissionUiState.ONBOARDING
    }

    private suspend fun <T> io(block: () -> T): Result<T> = withContext(ioDispatcher) {
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        fun factory(
            repository: PhoneRepository,
            permissions: PermissionGateway,
            speedDialStore: SpeedDialStore,
        ): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    PhoneViewModel(
                        repository = repository,
                        permissions = permissions,
                        savedState = createSavedStateHandle(),
                        speedDialStore = speedDialStore,
                    )
                }
            }
    }
}

// SavedStateHandle.get<T> 在存储类型不匹配时会抛出 ClassCastException，先按 Any? 读取再做类型判断。
private fun SavedStateHandle.readString(key: String): String? = get<Any?>(key) as? String

private fun SavedStateHandle.readInt(key: String): Int? = get<Any?>(key) as? Int

private fun SavedStateHandle.readBoolean(key: String): Boolean? = get<Any?>(key) as? Boolean
