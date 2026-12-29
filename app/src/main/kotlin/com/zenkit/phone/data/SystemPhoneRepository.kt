package com.zenkit.phone.data

import android.content.ContentResolver
import android.content.Context
import android.provider.CallLog
import android.provider.ContactsContract
import com.zenkit.phone.domain.model.CallLogEntry
import com.zenkit.phone.domain.model.PhoneContact

/** 基于系统 ContentProvider 的通话记录与联系人读取实现。 */
class SystemPhoneRepository(context: Context) : PhoneRepository {

    private val resolver: ContentResolver = context.applicationContext.contentResolver

    override fun loadCallLogs(limit: Int): List<CallLogEntry> {
        if (limit <= 0) return emptyList()
        val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.NUMBER,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION,
        )
        val rows = ArrayList<RawCallLogRow>()
        resolver.query(
            CallLog.Calls.CONTENT_URI,
            projection,
            null,
            null,
            "${CallLog.Calls.DATE} DESC",
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(CallLog.Calls._ID)
            val numberIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.NUMBER)
            val nameIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME)
            val typeIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.TYPE)
            val dateIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.DATE)
            val durationIdx = cursor.getColumnIndexOrThrow(CallLog.Calls.DURATION)
            while (cursor.moveToNext() && rows.size < limit) {
                rows += RawCallLogRow(
                    id = cursor.getLong(idIdx),
                    number = cursor.getString(numberIdx),
                    cachedName = cursor.getString(nameIdx),
                    typeCode = cursor.getInt(typeIdx),
                    dateMillis = cursor.getLong(dateIdx),
                    durationSeconds = cursor.getLong(durationIdx),
                )
            }
        }
        return CallLogAssembler.assemble(rows)
    }

    override fun loadContacts(): List<PhoneContact> {
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.Data.IS_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.STARRED,
            ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI,
            ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
        )
        val rows = ArrayList<RawPhoneRow>()
        resolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC",
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numberIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val primaryIdx = cursor.getColumnIndexOrThrow(ContactsContract.Data.IS_PRIMARY)
            val starredIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.STARRED)
            val photoIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI)
            val lookupIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY)
            while (cursor.moveToNext()) {
                rows += RawPhoneRow(
                    contactId = cursor.getLong(idIdx),
                    displayName = cursor.getString(nameIdx),
                    number = cursor.getString(numberIdx),
                    isPrimary = cursor.getInt(primaryIdx) == 1,
                    isStarred = cursor.getInt(starredIdx) == 1,
                    photoThumbnailUri = cursor.getString(photoIdx),
                    lookupKey = cursor.getString(lookupIdx),
                )
            }
        }
        return ContactAssembler.assemble(rows)
    }
}
