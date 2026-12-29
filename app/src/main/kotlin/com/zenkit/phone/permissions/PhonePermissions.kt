package com.zenkit.phone.permissions

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings

/** 应用用到的三个运行时权限与系统设置跳转。 */
object PhonePermissions {
    const val READ_CALL_LOG = Manifest.permission.READ_CALL_LOG
    const val READ_CONTACTS = Manifest.permission.READ_CONTACTS
    const val CALL_PHONE = Manifest.permission.CALL_PHONE

    fun isGranted(context: Context, permission: String): Boolean =
        context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    fun openAppSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            // 部分定制系统没有应用详情页，忽略即可。
        } catch (_: SecurityException) {
            // 个别系统限制从应用内启动该设置页，忽略即可，避免崩溃。
        }
    }
}
