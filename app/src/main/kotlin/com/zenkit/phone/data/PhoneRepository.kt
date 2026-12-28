package com.zenkit.phone.data

import com.zenkit.phone.domain.model.CallLogEntry
import com.zenkit.phone.domain.model.PhoneContact

/** 系统通话记录与联系人数据源。 */
interface PhoneRepository {
    fun loadCallLogs(limit: Int = DEFAULT_CALL_LOG_LIMIT): List<CallLogEntry>
    fun loadContacts(): List<PhoneContact>

    companion object {
        /** 一次最多读取的记录条数，避免超大通话记录占用过多内存。 */
        const val DEFAULT_CALL_LOG_LIMIT = 500
    }
}
