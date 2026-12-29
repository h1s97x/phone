package com.zenkit.phone.ui.screen

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkit.phone.ui.PermissionUiState
import com.zenkit.phone.ui.components.AppIcon
import com.zenkit.phone.ui.components.PhoneIconKind
import com.zenkit.phone.ui.components.PillButton
import com.zenkit.phone.ui.components.Reveal
import com.zenkit.phone.ui.components.blendToAccent
import com.zenkit.phone.ui.theme.LocalPhonePalette
import com.zenkit.phone.ui.theme.PhoneShapes

/** 权限检查中：中心图标外两圈扩散脉冲，替代静态转圈。 */
@Composable
fun PermissionCheckingView(icon: PhoneIconKind) {
    val palette = LocalPhonePalette.current
    val transition = rememberInfiniteTransition(label = "checkingPulse")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse",
    )
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.size(136.dp),
                contentAlignment = Alignment.Center,
            ) {
                PulseRing(progress = pulse, color = palette.accent)
                PulseRing(progress = (pulse + 0.5f) % 1f, color = palette.accent)
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(palette.accentSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    AppIcon(
                        kind = icon,
                        contentDescription = null,
                        modifier = Modifier.size(38.dp),
                        tint = palette.onAccentSoft,
                        strokeWidth = 1.8.dp,
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("正在检查权限…", style = MaterialTheme.typography.bodyMedium, color = palette.muted)
        }
    }
}

@Composable
private fun PulseRing(progress: Float, color: Color) {
    Box(
        modifier = Modifier
            .size(84.dp)
            .graphicsLayer {
                val scale = 1f + progress * 0.62f
                scaleX = scale
                scaleY = scale
                alpha = (1f - progress) * 0.38f
            }
            .border(1.5.dp, color, CircleShape),
    )
}

/**
 * 单个页签内的权限引导视图：首次进入显示「允许访问…」，拒绝后显示「重新授权」与「前往系统设置」。
 * 拨号盘本身不需要权限，因此不在整个应用入口设置阻塞式的权限页。
 */
@Composable
fun PermissionGuideView(
    icon: PhoneIconKind,
    mode: PermissionUiState,
    onboardingTitle: String,
    onboardingDescription: String,
    deniedTitle: String,
    deniedDescription: String,
    points: List<Pair<String, String>>,
    allowLabel: String,
    note: String,
    onAllow: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPhonePalette.current
    val denied = mode == PermissionUiState.DENIED
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val buttonDelay = 180 + points.size * 40 + 20

    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Reveal(shown = shown) {
                val heroGradient = remember(palette) {
                    Brush.linearGradient(
                        colors = listOf(
                            palette.accentSoft,
                            blendToAccent(palette.accentSoft, palette.accent, 0.22f),
                        ),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .shadow(
                            elevation = 14.dp,
                            shape = CircleShape,
                            clip = false,
                            ambientColor = palette.accent.copy(alpha = 0.25f),
                            spotColor = palette.accent.copy(alpha = 0.35f),
                        )
                        .clip(CircleShape)
                        .background(heroGradient)
                        .border(1.dp, palette.accent.copy(alpha = 0.16f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    AppIcon(
                        kind = icon,
                        contentDescription = null,
                        modifier = Modifier.size(42.dp),
                        tint = palette.onAccentSoft,
                        strokeWidth = 1.8.dp,
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Reveal(shown = shown, delayMs = 60, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (denied) deniedTitle else onboardingTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.text,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(10.dp))
            Reveal(shown = shown, delayMs = 100, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (denied) deniedDescription else onboardingDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(20.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(PhoneShapes.Card)
                    .background(palette.surface)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                points.forEachIndexed { index, (title, description) ->
                    if (index > 0) Spacer(Modifier.height(12.dp))
                    Reveal(
                        shown = shown,
                        delayMs = 140 + index * 40,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        PermissionPoint(title = title, description = description)
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            Reveal(shown = shown, delayMs = buttonDelay, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    PillButton(
                        label = if (denied) "重新授权" else allowLabel,
                        primary = true,
                        icon = PhoneIconKind.Check,
                        onClick = onAllow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    )
                    if (denied) {
                        Spacer(Modifier.height(10.dp))
                        PillButton(
                            label = "前往系统设置",
                            primary = false,
                            icon = PhoneIconKind.Settings,
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Reveal(shown = shown, delayMs = buttonDelay + 40, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun PermissionPoint(title: String, description: String) {
    val palette = LocalPhonePalette.current
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .size(28.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(palette.accentSoft),
            contentAlignment = Alignment.Center,
        ) {
            AppIcon(
                kind = PhoneIconKind.Check,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = palette.onAccentSoft,
                strokeWidth = 2.2.dp,
            )
        }
        Spacer(Modifier.width(11.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = palette.text,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = palette.muted,
            )
        }
    }
}
