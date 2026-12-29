package com.zenkit.phone.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkit.phone.ui.theme.LocalPhonePalette
import com.zenkit.phone.ui.theme.PhoneShapes

/** 通用胶囊按钮：主按钮为强调色底并带柔和投影，次按钮为白底细描边。 */
@Composable
fun PillButton(
    label: String,
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: PhoneIconKind? = null,
    enabled: Boolean = true,
) {
    val palette = LocalPhonePalette.current
    val haptics = rememberPhoneHaptics()
    val interaction = remember { MutableInteractionSource() }
    val contentColor = when {
        primary && enabled -> palette.onAccent
        primary -> palette.onAccent.copy(alpha = 0.6f)
        enabled -> palette.text
        else -> palette.muted
    }
    val containerColor by animateColorAsState(
        targetValue = when {
            primary && enabled -> palette.accent
            primary -> palette.accent.copy(alpha = 0.35f)
            else -> palette.surface
        },
        animationSpec = tween(PhoneMotion.MEDIUM_MS),
        label = "pill-container",
    )
    Row(
        modifier = modifier
            .pressScale(interaction, pressedScale = 0.96f, enabled = enabled)
            .then(
                if (primary && enabled) {
                    Modifier.shadow(
                        elevation = 8.dp,
                        shape = PhoneShapes.Pill,
                        clip = false,
                        ambientColor = palette.accent.copy(alpha = 0.35f),
                        spotColor = palette.accent.copy(alpha = 0.45f),
                    )
                } else {
                    Modifier
                },
            )
            .clip(PhoneShapes.Pill)
            .background(containerColor)
            .then(if (primary) Modifier else Modifier.border(1.dp, palette.hairline, PhoneShapes.Pill))
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
            ) {
                haptics.tick()
                onClick()
            }
            .padding(horizontal = 20.dp, vertical = 11.dp)
            .alpha(if (enabled) 1f else 0.8f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            AppIcon(
                kind = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = contentColor,
                strokeWidth = 1.9.dp,
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(text = label, style = MaterialTheme.typography.labelLarge, color = contentColor)
    }
}

/** 筛选胶囊：选中时强调色底，右侧带数量，切换时底色与文字平滑过渡。 */
@Composable
fun FilterPill(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: PhoneIconKind? = null,
) {
    val palette = LocalPhonePalette.current
    val haptics = rememberPhoneHaptics()
    val interaction = remember { MutableInteractionSource() }
    val container by animateColorAsState(
        targetValue = if (selected) palette.accent else palette.surface,
        animationSpec = tween(PhoneMotion.MEDIUM_MS),
        label = "filter-container",
    )
    val content by animateColorAsState(
        targetValue = if (selected) palette.onAccent else palette.text,
        animationSpec = tween(PhoneMotion.MEDIUM_MS),
        label = "filter-content",
    )
    val countColor by animateColorAsState(
        targetValue = if (selected) palette.onAccent.copy(alpha = 0.72f) else palette.muted,
        animationSpec = tween(PhoneMotion.MEDIUM_MS),
        label = "filter-count",
    )
    Row(
        modifier = modifier
            .pressScale(interaction, pressedScale = 0.94f)
            .clip(PhoneShapes.Pill)
            .background(container)
            .then(if (selected) Modifier else Modifier.border(1.dp, palette.hairline, PhoneShapes.Pill))
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Tab,
            ) {
                haptics.tick()
                onClick()
            }
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected && icon != null) {
            AppIcon(
                kind = icon,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = palette.onAccent,
            )
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = content,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = countColor,
        )
    }
}

/** 通话记录 / 联系人页顶部的胶囊搜索框，聚焦时描边渐显强调色。 */
@Composable
fun PhoneSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPhonePalette.current
    val haptics = rememberPhoneHaptics()
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val borderColor by animateColorAsState(
        targetValue = if (focused) palette.accent.copy(alpha = 0.55f) else Color.Transparent,
        animationSpec = tween(PhoneMotion.FAST_MS),
        label = "search-border",
    )
    val clearInteraction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(PhoneShapes.Pill)
            .background(palette.surface)
            .border(1.dp, borderColor, PhoneShapes.Pill)
            .padding(start = 14.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(
            kind = PhoneIconKind.Search,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = if (focused) palette.accent else palette.muted,
        )
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted,
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, color = palette.text),
                cursorBrush = SolidColor(palette.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                interactionSource = interaction,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .pressScale(clearInteraction, pressedScale = 0.85f)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(palette.surfaceAlt)
                    .clickable(
                        interactionSource = clearInteraction,
                        indication = LocalIndication.current,
                        role = Role.Button,
                    ) {
                        haptics.tick()
                        onQueryChange("")
                    },
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    kind = PhoneIconKind.Close,
                    contentDescription = "清空搜索",
                    modifier = Modifier.size(14.dp),
                    tint = palette.muted,
                )
            }
        } else {
            Spacer(Modifier.width(6.dp))
        }
    }
}

/** 列表行尾的圆形拨号按钮：浅绿底 + 绿色听筒，按压缩放回弹。 */
@Composable
fun RowCallButton(
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 38.dp,
) {
    val palette = LocalPhonePalette.current
    val haptics = rememberPhoneHaptics()
    val interaction = remember { MutableInteractionSource() }
    val container by animateColorAsState(
        targetValue = if (enabled) palette.accentSoft else palette.surfaceAlt,
        animationSpec = tween(PhoneMotion.MEDIUM_MS),
        label = "row-call-container",
    )
    Box(
        modifier = modifier
            .pressScale(interaction, pressedScale = 0.86f, enabled = enabled)
            .size(size)
            .clip(CircleShape)
            .background(container)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
            ) {
                haptics.tick()
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        AppIcon(
            kind = PhoneIconKind.Call,
            contentDescription = description,
            modifier = Modifier.size(size * 0.46f),
            tint = if (enabled) palette.onAccentSoft else palette.muted,
        )
    }
}

/** 空态 / 错误态的圆形图标徽章：强调色渐变底 + 细描边。 */
@Composable
fun StateBadge(icon: PhoneIconKind) {
    val palette = LocalPhonePalette.current
    val brush = remember(palette) {
        Brush.linearGradient(
            colors = listOf(
                palette.accentSoft,
                blendToAccent(palette.accentSoft, palette.accent, 0.16f),
            ),
        )
    }
    Box(
        modifier = Modifier
            .size(78.dp)
            .clip(CircleShape)
            .background(brush)
            .border(1.dp, palette.accent.copy(alpha = 0.14f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        AppIcon(
            kind = icon,
            contentDescription = null,
            modifier = Modifier.size(34.dp),
            tint = palette.onAccentSoft,
            strokeWidth = 1.8.dp,
        )
    }
}

internal fun blendToAccent(soft: Color, accent: Color, ratio: Float): Color = Color(
    red = soft.red * (1f - ratio) + accent.red * ratio,
    green = soft.green * (1f - ratio) + accent.green * ratio,
    blue = soft.blue * (1f - ratio) + accent.blue * ratio,
    alpha = 1f,
)

/** 内容区居中的空态 / 加载态 / 错误态容器，首次出现时淡入并轻微放大。 */
@Composable
fun ListCenteredState(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(PhoneMotion.SLOW_MS, delayMillis = 40),
        label = "state-alpha",
    )
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.9f,
        animationSpec = PhoneMotion.spatialSpring(dampingRatio = 0.68f, stiffness = 240f),
        label = "state-scale",
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                this.alpha = alpha
                scaleX = scale
                scaleY = scale
            }
            .padding(horizontal = 32.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            content()
        }
    }
}

/** 页面标题 + 副标题，如「通话记录 / 共 12 条记录」。 */
@Composable
fun ScreenHeader(title: String, subtitle: String, modifier: Modifier = Modifier) {
    val palette = LocalPhonePalette.current
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            color = palette.text,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            color = palette.muted,
        )
    }
}

/** 列表分组小标题：强调色竖条 + 标题 + 计数。 */
@Composable
fun ListSectionHeader(title: String, count: Int, modifier: Modifier = Modifier) {
    val palette = LocalPhonePalette.current
    Row(
        modifier = modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(width = 3.dp, height = 12.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(palette.accent),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
            color = palette.text,
        )
        Spacer(Modifier.width(6.dp))
        Text(text = count.toString(), style = MaterialTheme.typography.labelSmall, color = palette.muted)
    }
}

/** 页面标题行右侧的圆形图标按钮（如系统通话设置、打开联系人应用）。 */
@Composable
fun ScreenActionButton(
    icon: PhoneIconKind,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPhonePalette.current
    val haptics = rememberPhoneHaptics()
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .padding(top = 6.dp)
            .pressScale(interaction, pressedScale = 0.86f)
            .size(40.dp)
            .clip(CircleShape)
            .background(palette.surface)
            .border(1.dp, palette.hairline, CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
            ) {
                haptics.tick()
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        AppIcon(
            kind = icon,
            contentDescription = description,
            modifier = Modifier.size(19.dp),
            tint = palette.muted,
            strokeWidth = 1.9.dp,
        )
    }
}
