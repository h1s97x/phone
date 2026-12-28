package com.zenkit.phone.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkit.phone.ui.theme.PhoneShapes
import com.zenkit.phone.ui.theme.LocalPhonePalette

/** 通用胶囊按钮：主按钮为强调色底，次按钮为白底。 */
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
    val background = when {
        primary && enabled -> palette.accent
        primary -> palette.accent.copy(alpha = 0.35f)
        else -> palette.surface
    }
    val contentColor = when {
        primary && enabled -> palette.onAccent
        primary -> palette.onAccent.copy(alpha = 0.6f)
        enabled -> palette.text
        else -> palette.muted
    }
    Row(
        modifier = modifier
            .clip(PhoneShapes.Pill)
            .background(background)
            .clickable(enabled = enabled, onClick = onClick)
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

/** 筛选胶囊：选中时强调色底，右侧带数量。 */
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
    Row(
        modifier = modifier
            .clip(PhoneShapes.Pill)
            .background(if (selected) palette.accent else palette.surface)
            .clickable(onClick = onClick)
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
            color = if (selected) palette.onAccent else palette.text,
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) palette.onAccent.copy(alpha = 0.72f) else palette.muted,
        )
    }
}

/** 通话记录 / 联系人页顶部的胶囊搜索框。 */
@Composable
fun PhoneSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPhonePalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(PhoneShapes.Pill)
            .background(palette.surface)
            .padding(start = 14.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(
            kind = PhoneIconKind.Search,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = palette.muted,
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
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable { onQueryChange("") },
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    kind = PhoneIconKind.Close,
                    contentDescription = "清空搜索",
                    modifier = Modifier.size(15.dp),
                    tint = palette.muted,
                )
            }
        } else {
            Spacer(Modifier.width(6.dp))
        }
    }
}

/** 列表行尾的圆形拨号按钮：浅绿底 + 绿色听筒。 */
@Composable
fun RowCallButton(
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 38.dp,
) {
    val palette = LocalPhonePalette.current
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (enabled) palette.accentSoft else palette.surfaceAlt)
            .clickable(enabled = enabled, onClick = onClick),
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

/** 空态 / 错误态的圆形图标徽章。 */
@Composable
fun StateBadge(icon: PhoneIconKind) {
    val palette = LocalPhonePalette.current
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(palette.accentSoft),
        contentAlignment = Alignment.Center,
    ) {
        AppIcon(
            kind = icon,
            contentDescription = null,
            modifier = Modifier.size(32.dp),
            tint = palette.onAccentSoft,
            strokeWidth = 1.8.dp,
        )
    }
}

/** 内容区居中的空态 / 加载态 / 错误态容器。 */
@Composable
fun ListCenteredState(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxSize()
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
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = palette.muted,
        )
    }
}

/** 列表分组小标题（今天 / 昨天 / 日期）。 */
@Composable
fun ListSectionHeader(title: String, count: Int, modifier: Modifier = Modifier) {
    val palette = LocalPhonePalette.current
    Row(
        modifier = modifier
            .padding(start = 28.dp, end = 30.dp, top = 8.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
            color = palette.onAccentSoft,
        )
        Spacer(Modifier.width(6.dp))
        Text(text = count.toString(), style = MaterialTheme.typography.labelSmall, color = palette.muted)
    }
}
