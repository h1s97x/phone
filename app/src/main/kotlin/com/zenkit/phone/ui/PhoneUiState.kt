package com.zenkit.phone.ui

import com.zenkit.phone.data.PhoneRepository
import com.zenkit.phone.domain.model.CallLogEntry
import com.zenkit.phone.domain.model.CallLogSection
import com.zenkit.phone.domain.model.CallType
import com.zenkit.phone.domain.model.PhoneContact

enum class PermissionUiState {
    /** 尚未检查权限（启动瞬间）。 */
    CHECKING,

    /** 首次进入：尚未拉起过系统权限弹窗。 */
    ONBOARDING,

    /** 已拉起过但未获得权限：展示重新授权与前往系统设置。 */
    DENIED,

    /** 已获得对应权限。 */
    GRANTED,
}

enum class PhoneTab(val label: String) {
    DIALER("拨号"),
    RECENTS("通话记录"),
    CONTACTS("联系人"),
}

data class PhoneUiState(
    val tab: PhoneTab = PhoneTab.DIALER,
    val dialInput: String = "",
    val dialMatches: List<PhoneContact> = emptyList(),
    val quickDials: Map<Char, String> = emptyMap(),
    val callLogPermission: PermissionUiState = PermissionUiState.CHECKING,
    val callLogs: List<CallLogEntry> = emptyList(),
    val callLogSections: List<CallLogSection> = emptyList(),
    val callLogLoading: Boolean = false,
    val callLogLoaded: Boolean = false,
    val callLogError: String? = null,
    val callLogLimit: Int = PhoneRepository.DEFAULT_CALL_LOG_LIMIT,
    val callLogQuery: String = "",
    val missedOnly: Boolean = false,
    val contactsPermission: PermissionUiState = PermissionUiState.CHECKING,
    val contacts: List<PhoneContact> = emptyList(),
    val filteredContacts: List<PhoneContact> = emptyList(),
    val contactsLoading: Boolean = false,
    val contactsLoaded: Boolean = false,
    val contactsError: String? = null,
    val contactsQuery: String = "",
) {
    val filteredCallCount: Int get() = callLogSections.sumOf { it.entries.size }
    val missedCount: Int get() = callLogs.count { it.type == CallType.MISSED }
    val callLogFiltersActive: Boolean get() = callLogQuery.isNotBlank() || missedOnly

    /** 已加载条数达到当前上限且未触及最大上限时，允许继续加载更多。 */
    val callLogCanLoadMore: Boolean
        get() = callLogLoaded && callLogs.size >= callLogLimit && callLogLimit < PhoneRepository.MAX_CALL_LOG_LIMIT
}

/** 底部导航未接来电角标文案：0 不显示，超过 99 显示 99+。 */
fun missedBadgeText(count: Int): String? = when {
    count <= 0 -> null
    count > 99 -> "99+"
    else -> count.toString()
}

sealed interface PhoneEvent {
    data class Message(val text: String) : PhoneEvent
    data class RequestPermission(val permission: String) : PhoneEvent
    data class LaunchDirectCall(val number: String) : PhoneEvent
    data class LaunchDial(val number: String) : PhoneEvent
}

/** 进程重建时保存的轻量界面状态键（页签、拨号输入、筛选与分页上限）。 */
internal object PhoneSavedState {
    const val TAB = "phone.tab"
    const val DIAL_INPUT = "phone.dialInput"
    const val CALL_LOG_QUERY = "phone.callLogQuery"
    const val MISSED_ONLY = "phone.missedOnly"
    const val CONTACTS_QUERY = "phone.contactsQuery"
    const val CALL_LOG_LIMIT = "phone.callLogLimit"
    const val PENDING_CALL = "phone.pendingCall"
}
