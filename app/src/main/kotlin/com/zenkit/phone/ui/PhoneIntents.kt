package com.zenkit.phone.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Settings
import com.zenkit.phone.domain.format.PhoneNumber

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

    private fun start(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}
