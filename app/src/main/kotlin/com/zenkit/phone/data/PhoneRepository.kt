package com.zenkit.phone.data

import com.zenkit.phone.domain.model.CallLogEntry
import com.zenkit.phone.domain.model.PhoneContact

/** 系统通话记录与联系人数据源。 */
interface PhoneRepository {
    fun loadCallLogs(limit: Int = DEFAULT_CALL_LOG_LIMIT): List<CallLogEntry>
    fun loadContacts(): List<PhoneContact>

    companion object {
        /** 首次读取的记录条数，避免超大通话记录一次性占用过多内存。 */
        const val DEFAULT_CALL_LOG_LIMIT = 500

        /** 点击「加载更多」后允许读取的最大记录条数。 */
        const val MAX_CALL_LOG_LIMIT = 5000
    }
}
