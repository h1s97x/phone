package com.zenkit.phone.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 全应用共用的动效时长与弹簧参数，保证各页面缓动节奏一致。 */
object PhoneMotion {
    const val FAST_MS = 150
    const val MEDIUM_MS = 260
    const val SLOW_MS = 420

    fun <T> spatialSpring(dampingRatio: Float = 0.78f, stiffness: Float = 420f) =
        spring<T>(dampingRatio = dampingRatio, stiffness = stiffness)

    val bouncySpring = spring<Float>(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
}

/**
 * 轻量触感反馈：统一走系统 HapticFeedbackConstants，设备关闭触感时自动静默。
 * - [tick]：点按 / 切换
 * - [select]：导航切换、键盘选字
 * - [longPress]：长按（如长按 0 输入 +、长按退格清空）
 * - [confirm] / [reject]：拨打 / 无效操作
 */
class PhoneHaptics internal constructor(private val view: View) {

    private fun perform(constant: Int) {
        runCatching { view.performHapticFeedback(constant) }
    }

    fun tick() {
        perform(HapticFeedbackConstants.CONTEXT_CLICK)
    }

    fun select() {
        perform(HapticFeedbackConstants.CLOCK_TICK)
    }

    fun longPress() {
        perform(HapticFeedbackConstants.LONG_PRESS)
    }

    fun confirm() {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        perform(constant)
    }

    fun reject() {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.REJECT
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        perform(constant)
    }
}

@Composable
fun rememberPhoneHaptics(): PhoneHaptics {
    val view = LocalView.current
    return remember(view) { PhoneHaptics(view) }
}

/** 按压缩放：配合 clickable / combinedClickable 的 [interactionSource] 使用，松手回弹。 */
@Composable
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f,
    enabled: Boolean = true,
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "pressScale",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * 入场动效：淡入并自下而上归位，布局占位保持不变。
 * [shown] 变为 true 后延迟 [delayMs] 播放；列表项可按 index 设置错峰延迟。
 * [fromHidden] 为 false 时直接从终态开始（列表项滚动回屏时不重播入场）。
 */
@Composable
fun Reveal(
    shown: Boolean,
    delayMs: Int = 0,
    modifier: Modifier = Modifier,
    slide: Int = 22,
    fromHidden: Boolean = true,
    content: @Composable () -> Unit,
) {
    val alpha = remember { Animatable(if (fromHidden) 0f else 1f) }
    val offsetY = remember { Animatable(if (fromHidden) slide.toFloat() else 0f) }
    LaunchedEffect(shown) {
        if (shown && alpha.value < 1f) {
            if (delayMs > 0) delay(delayMs.toLong())
            coroutineScope {
                launch { alpha.animateTo(1f, tween(durationMillis = 300, easing = FastOutSlowInEasing)) }
                launch { offsetY.animateTo(0f, tween(durationMillis = 340, easing = FastOutSlowInEasing)) }
            }
        }
    }
    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha.value
            translationY = offsetY.value.dp.toPx()
        },
    ) {
        content()
    }
}
