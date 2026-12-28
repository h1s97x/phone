package com.zenkit.phone.data

/** 权限状态与设置跳转的抽象，便于在 JVM 单测中替换。 */
interface PermissionGateway {
    fun hasCallLog(): Boolean
    fun hasContacts(): Boolean
    fun hasCallPhone(): Boolean

    /** 是否已经拉起过某个权限的系统弹窗（用于区分首次引导与已被拒绝）。 */
    fun wasRequested(permission: String): Boolean
    fun markRequested(permission: String)

    fun openAppSettings()
}
