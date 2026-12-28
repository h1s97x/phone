package com.zenkit.phone.data

import android.content.Context
import com.zenkit.phone.permissions.PhonePermissions

class AndroidPermissionGateway(context: Context) : PermissionGateway {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun hasCallLog(): Boolean =
        PhonePermissions.isGranted(appContext, PhonePermissions.READ_CALL_LOG)

    override fun hasContacts(): Boolean =
        PhonePermissions.isGranted(appContext, PhonePermissions.READ_CONTACTS)

    override fun hasCallPhone(): Boolean =
        PhonePermissions.isGranted(appContext, PhonePermissions.CALL_PHONE)

    override fun wasRequested(permission: String): Boolean =
        prefs.getBoolean(keyFor(permission), false)

    override fun markRequested(permission: String) {
        prefs.edit().putBoolean(keyFor(permission), true).apply()
    }

    override fun openAppSettings() {
        PhonePermissions.openAppSettings(appContext)
    }

    private fun keyFor(permission: String): String = "requested_$permission"

    companion object {
        private const val PREFS_NAME = "phone_prefs"
    }
}
