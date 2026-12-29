package com.zenkit.phone.domain

import com.zenkit.phone.domain.calllog.CallCoordinator
import com.zenkit.phone.domain.calllog.CallPlan
import kotlin.test.Test
import kotlin.test.assertEquals

class CallCoordinatorTest {

    @Test
    fun planWithPermissionDirectCallsNormalizedNumber() {
        assertEquals(CallPlan.Direct("13800138000"), CallCoordinator.plan("138 0013 8000", hasCallPhone = true))
        assertEquals(CallPlan.Direct("+8613800138000"), CallCoordinator.plan("+86 138 0013 8000", hasCallPhone = true))
        assertEquals(CallPlan.Direct("*100#"), CallCoordinator.plan("*100#", hasCallPhone = true))
    }

    @Test
    fun planWithoutPermissionFallsBackToDial() {
        assertEquals(CallPlan.Dial("13800138000"), CallCoordinator.plan("138 0013 8000", hasCallPhone = false))
        assertEquals(CallPlan.Dial("*100#"), CallCoordinator.plan("*100#", hasCallPhone = false))
    }

    @Test
    fun afterPermissionGrantedDirectOtherwiseDial() {
        assertEquals(CallPlan.Direct("10086"), CallCoordinator.afterPermission("10086", granted = true))
        assertEquals(CallPlan.Dial("10086"), CallCoordinator.afterPermission("10086", granted = false))
    }

    @Test
    fun unknownNumberMinusOneNeverProducesCallPlan() {
        assertEquals(CallPlan.Invalid, CallCoordinator.plan("-1", hasCallPhone = true))
        assertEquals(CallPlan.Invalid, CallCoordinator.afterPermission("  -1 ", granted = false))
    }

    @Test
    fun invalidNumbersNeverProduceCallPlan() {
        assertEquals(CallPlan.Invalid, CallCoordinator.plan("", hasCallPhone = true))
        assertEquals(CallPlan.Invalid, CallCoordinator.plan("   ", hasCallPhone = false))
        assertEquals(CallPlan.Invalid, CallCoordinator.plan("abc", hasCallPhone = true))
        assertEquals(CallPlan.Invalid, CallCoordinator.plan("+-()", hasCallPhone = true))
        assertEquals(CallPlan.Invalid, CallCoordinator.afterPermission("#", granted = true))
    }
}
