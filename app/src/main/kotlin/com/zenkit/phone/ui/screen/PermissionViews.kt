package com.zenkit.phone.ui.screen

import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkit.phone.ui.PermissionUiState
import com.zenkit.phone.ui.components.AppIcon
import com.zenkit.phone.ui.components.PhoneIconKind
import com.zenkit.phone.ui.components.PillButton
import com.zenkit.phone.ui.theme.PhoneShapes
import com.zenkit.phone.ui.theme.LocalPhonePalette

@Composable
fun PermissionCheckingView() {
    val palette = LocalPhonePalette.current
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(color = palette.accent, strokeWidth = 3.dp)
    }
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
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(palette.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    kind = icon,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = palette.onAccentSoft,
                    strokeWidth = 1.8.dp,
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = if (denied) deniedTitle else onboardingTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = palette.text,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = if (denied) deniedDescription else onboardingDescription,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.muted,
                textAlign = TextAlign.Center,
            )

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
                    PermissionPoint(title = title, description = description)
                }
            }

            Spacer(Modifier.height(22.dp))
            PillButton(
                label = if (denied) "重新授权" else allowLabel,
                primary = true,
                onClick = onAllow,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            )
            if (denied) {
                Spacer(Modifier.height(10.dp))
                PillButton(
                    label = "前往系统设置",
                    primary = false,
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun PermissionPoint(title: String, description: String) {
    val palette = LocalPhonePalette.current
    Row(verticalAlignment = Alignment.Top) {
        AppIcon(
            kind = PhoneIconKind.Check,
            contentDescription = null,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp),
            tint = palette.onAccentSoft,
            strokeWidth = 2.2.dp,
        )
        Spacer(Modifier.width(10.dp))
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
