package com.zenkit.phone.domain.calllog

import com.zenkit.phone.domain.format.PhoneNumber

/** 一次呼叫的落地方式：直接拨出、跳转系统拨号盘兜底、或号码无效。 */
sealed interface CallPlan {
    data class Direct(val number: String) : CallPlan
    data class Dial(val number: String) : CallPlan
    data object Invalid : CallPlan
}

/**
 * 拨号策略：已授予 CALL_PHONE 时直接拨出（ACTION_CALL），
 * 未授予或用户拒绝时降级到系统拨号盘（ACTION_DIAL），保证呼叫永远不会被权限卡死。
 */
object CallCoordinator {

    fun plan(raw: String, hasCallPhone: Boolean): CallPlan =
        afterPermission(raw, granted = hasCallPhone)

    fun afterPermission(raw: String, granted: Boolean): CallPlan {
        val target = PhoneNumber.dialTarget(raw)
        if (target.isEmpty() || !PhoneNumber.canDial(target)) return CallPlan.Invalid
        return if (granted) CallPlan.Direct(target) else CallPlan.Dial(target)
    }
}
