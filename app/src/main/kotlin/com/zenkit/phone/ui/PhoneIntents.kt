package com.zenkit.phone.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.zenkit.phone.domain.format.PhoneNumber

/** 拨号 / 跳转系统拨号盘；没有可用应用或无权限时返回 false，由调用方降级提示。 */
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

    private fun start(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}
