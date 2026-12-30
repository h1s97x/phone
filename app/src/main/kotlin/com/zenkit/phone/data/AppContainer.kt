package com.zenkit.phone.data

import android.content.Context

/** 轻量手动依赖容器。 */
class AppContainer(context: Context) {
    val repository: PhoneRepository = SystemPhoneRepository(context)
    val permissions: PermissionGateway = AndroidPermissionGateway(context)
    val speedDialStore: SpeedDialStore = SharedPreferencesSpeedDialStore(context)
}
