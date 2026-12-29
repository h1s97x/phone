package com.zenkit.phone.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Settings
import com.zenkit.phone.domain.contacts.ContactLinks
import com.zenkit.phone.domain.format.PhoneNumber
import com.zenkit.phone.domain.model.PhoneContact

/** 拨号 / 发短信 / 新建联系人等系统入口；没有可用应用或无权限时返回 false，由调用方降级提示。 */
object PhoneIntents {

    /** 直接拨出（需要 CALL_PHONE 权限）。 */
    fun placeCall(context: Context, number: String): Boolean {
        val target = PhoneNumber.dialTarget(number)
        if (target.isEmpty()) return false
        return start(context, Intent(Intent.ACTION_CALL, Uri.fromParts("tel", target, null)))
    }

    /** 打开系统拨号盘并填入号码（无需权限）。 */
    fun dial(context: Context, number: String): Boolean {
        val target = PhoneNumber.dialTarget(number)
        if (target.isEmpty()) return false
        return start(context, Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", target, null)))
    }

    /** 打开系统短信应用并带入收件人。 */
    fun sendSms(context: Context, number: String): Boolean {
        val target = PhoneNumber.dialTarget(number)
        if (target.isEmpty()) return false
        return start(context, Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", target, null)))
    }

    /** 打开系统联系人编辑页并预填号码与姓名。 */
    fun addContact(context: Context, number: String, name: String? = null): Boolean {
        val target = PhoneNumber.dialTarget(number)
        if (target.isEmpty()) return false
        val intent = Intent(Intent.ACTION_INSERT, ContactsContract.Contacts.CONTENT_URI).apply {
            putExtra(ContactsContract.Intents.Insert.PHONE, target)
            val trimmed = name?.trim().orEmpty()
            if (trimmed.isNotEmpty()) putExtra(ContactsContract.Intents.Insert.NAME, trimmed)
        }
        return start(context, intent)
    }

    /** 打开系统通话设置；优先 CALL_SETTINGS，不支持时依次回退到 SIM 卡管理与无线和网络设置。 */
    fun openCallSettings(context: Context): Boolean {
        val candidates = listOf(
            Intent("android.settings.CALL_SETTINGS"),
            Intent("android.telecom.action.CHANGE_PHONE_ACCOUNTS"),
            Intent(Settings.ACTION_WIRELESS_SETTINGS),
        )
        return candidates.any { start(context, it) }
    }

    const val CONTACTS_PACKAGE = "com.zenkit.contacts"
    const val CONTACTS_ACTIVITY = "com.zenkit.contacts.MainActivity"

    /** 打开联系人应用列表页：优先 ZenKit 联系人，未安装或启动失败回退系统联系人。 */
    fun openContactsApp(context: Context): Boolean {
        val zenkit = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(CONTACTS_PACKAGE, CONTACTS_ACTIVITY)
        }
        if (start(context, zenkit)) return true
        return start(context, Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI))
    }

    /**
     * 打开联系人详情页：
     * 1) 显式启动 ZenKit 联系人并携带自定义 scheme `zenkitcontact://contact/...` 与联系人 extras；
     * 2) 回退系统联系人隐式 VIEW lookup URI（无 lookupKey 时用联系人 id）；
     * 3) 都失败返回 false，由调用方降级到应用内详情。
     */
    fun openContact(context: Context, contact: PhoneContact): Boolean {
        val lookupKey = contact.lookupKey?.trim().orEmpty()
        val custom = Intent(Intent.ACTION_VIEW, Uri.parse(ContactLinks.customUri(contact.id, lookupKey))).apply {
            component = ComponentName(CONTACTS_PACKAGE, CONTACTS_ACTIVITY)
            putExtra(EXTRA_CONTACT_ID, contact.id)
            putExtra(EXTRA_CONTACT_LOOKUP_KEY, lookupKey)
            putExtra(EXTRA_CONTACT_NAME, contact.name)
            putExtra(EXTRA_CONTACT_NUMBER, contact.number)
        }
        if (start(context, custom)) return true
        val systemUri = if (lookupKey.isNotEmpty()) {
            ContactsContract.Contacts.CONTENT_LOOKUP_URI.buildUpon().appendPath(lookupKey).build()
        } else {
            Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_URI, contact.id.toString())
        }
        return start(context, Intent(Intent.ACTION_VIEW, systemUri))
    }

    /** 打开系统联系人编辑页（优先隐式 ACTION_EDIT，失败回退 ACTION_INSERT 预填）；调用方负责提示。 */
    fun editContact(context: Context, contact: PhoneContact): Boolean {
        val lookupKey = contact.lookupKey?.trim().orEmpty()
        val uri = if (lookupKey.isNotEmpty()) {
            ContactsContract.Contacts.CONTENT_LOOKUP_URI.buildUpon().appendPath(lookupKey).build()
        } else {
            Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_URI, contact.id.toString())
        }
        if (start(context, Intent(Intent.ACTION_EDIT, uri))) return true
        return addContact(context, contact.number, contact.name)
    }

    private const val EXTRA_CONTACT_ID = "zenkit.phone.extra.CONTACT_ID"
    private const val EXTRA_CONTACT_LOOKUP_KEY = "zenkit.phone.extra.CONTACT_LOOKUP_KEY"
    private const val EXTRA_CONTACT_NAME = "zenkit.phone.extra.CONTACT_NAME"
    private const val EXTRA_CONTACT_NUMBER = "zenkit.phone.extra.CONTACT_NUMBER"

    private fun start(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}
