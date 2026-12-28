package com.zenkit.phone.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkit.phone.domain.calllog.CallLogRules
import com.zenkit.phone.domain.format.PhoneNumber
import com.zenkit.phone.domain.model.CallLogEntry
import com.zenkit.phone.domain.model.CallType
import com.zenkit.phone.ui.PermissionUiState
import com.zenkit.phone.ui.PhoneUiState
import com.zenkit.phone.ui.PhoneViewModel
import com.zenkit.phone.ui.components.AppIcon
import com.zenkit.phone.ui.components.FilterPill
import com.zenkit.phone.ui.components.ListCenteredState
import com.zenkit.phone.ui.components.ListSectionHeader
import com.zenkit.phone.ui.components.PhoneIconKind
import com.zenkit.phone.ui.components.PhoneSearchField
import com.zenkit.phone.ui.components.PillButton
import com.zenkit.phone.ui.components.RowCallButton
import com.zenkit.phone.ui.components.ScreenHeader
import com.zenkit.phone.ui.components.StateBadge
import com.zenkit.phone.ui.theme.LocalPhonePalette
import com.zenkit.phone.ui.theme.PhonePalette

@Composable
fun CallLogScreen(
    state: PhoneUiState,
    viewModel: PhoneViewModel,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPhonePalette.current
    val granted = state.callLogPermission == PermissionUiState.GRANTED
    val directory = remember(state.contacts) { CallLogRules.directory(state.contacts) }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        ) {
            ScreenHeader(
                title = "通话记录",
                subtitle = when (state.callLogPermission) {
                    PermissionUiState.GRANTED -> "共 ${state.callLogs.size} 条记录"
                    PermissionUiState.CHECKING -> "正在检查权限…"
                    PermissionUiState.ONBOARDING, PermissionUiState.DENIED -> "需要访问系统通话记录"
                },
                modifier = Modifier.padding(top = 10.dp),
            )
            if (granted) {
                Spacer(Modifier.height(12.dp))
                PhoneSearchField(
                    query = state.callLogQuery,
                    onQueryChange = viewModel::onCallLogQueryChange,
                    placeholder = "按号码或姓名筛选",
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterPill(
                        label = "全部",
                        count = state.callLogs.size,
                        selected = !state.missedOnly,
                        onClick = { viewModel.onMissedOnlyChange(false) },
                    )
                    FilterPill(
                        label = "未接",
                        count = state.missedCount,
                        selected = state.missedOnly,
                        icon = PhoneIconKind.Missed,
                        onClick = { viewModel.onMissedOnlyChange(true) },
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(top = 8.dp),
        ) {
            when (state.callLogPermission) {
                PermissionUiState.CHECKING -> PermissionCheckingView()
                PermissionUiState.ONBOARDING, PermissionUiState.DENIED -> PermissionGuideView(
                    icon = PhoneIconKind.Recents,
                    mode = state.callLogPermission,
                    onboardingTitle = "查看通话记录",
                    onboardingDescription = "允许访问系统通话记录后，这里会按时间分组展示来电、去电和未接来电，并支持按号码或姓名筛选。",
                    deniedTitle = "需要通话记录权限",
                    deniedDescription = "你之前拒绝了通话记录权限，暂时无法显示通话记录。可以点击下方按钮重新授权，或前往系统设置开启「电话」权限。",
                    points = listOf(
                        "读取通话记录" to "展示来电、去电与未接来电，按今天 / 昨天 / 日期分组",
                        "匹配本机联系人" to "用本地联系人补全号码姓名，支持按号码或姓名筛选",
                        "完全离线" to "不申请网络权限，通话记录不会离开本机",
                    ),
                    allowLabel = "允许访问通话记录",
                    note = "权限仅用于本机读取系统通话记录，可随时在系统设置中关闭。",
                    onAllow = viewModel::requestCallLogPermission,
                    onOpenSettings = viewModel::openAppSettings,
                )
                PermissionUiState.GRANTED -> when {
                    state.callLogLoading && state.callLogs.isEmpty() -> {
                        ListCenteredState {
                            CircularProgressIndicator(color = palette.accent, strokeWidth = 3.dp)
                            Spacer(Modifier.height(14.dp))
                            Text("正在读取通话记录…", style = MaterialTheme.typography.bodyMedium, color = palette.muted)
                        }
                    }

                    state.callLogError != null && state.callLogs.isEmpty() -> {
                        ListCenteredState {
                            StateBadge(PhoneIconKind.Recents)
                            Spacer(Modifier.height(14.dp))
                            Text("读取通话记录失败", style = MaterialTheme.typography.titleMedium, color = palette.text)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                state.callLogError,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.muted,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(18.dp))
                            PillButton(label = "重试", primary = true, onClick = viewModel::retryCallLogs)
                        }
                    }

                    state.callLogs.isEmpty() -> {
                        ListCenteredState {
                            StateBadge(PhoneIconKind.Recents)
                            Spacer(Modifier.height(14.dp))
                            Text("还没有通话记录", style = MaterialTheme.typography.titleMedium, color = palette.text)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "拨打或接听电话后，记录会按时间显示在这里。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.muted,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    state.callLogSections.isEmpty() -> {
                        ListCenteredState {
                            StateBadge(PhoneIconKind.Search)
                            Spacer(Modifier.height(14.dp))
                            Text("没有匹配的通话记录", style = MaterialTheme.typography.titleMedium, color = palette.text)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "没有符合当前筛选条件的记录，试试其他号码或姓名关键词。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.muted,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(18.dp))
                            PillButton(label = "清除筛选", primary = false, onClick = viewModel::clearCallLogFilters)
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 110.dp),
                        ) {
                            state.callLogSections.forEach { section ->
                                item(key = "calllog-header-${section.title}") {
                                    ListSectionHeader(
                                        title = section.title,
                                        count = section.entries.size,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(palette.background),
                                    )
                                }
                                itemsIndexed(
                                    items = section.entries,
                                    key = { _, entry -> "calllog-${entry.id}" },
                                ) { index, entry ->
                                    val first = index == 0
                                    val last = index == section.entries.size - 1
                                    val shape = RoundedCornerShape(
                                        topStart = if (first) 18.dp else 5.dp,
                                        topEnd = if (first) 18.dp else 5.dp,
                                        bottomStart = if (last) 18.dp else 5.dp,
                                        bottomEnd = if (last) 18.dp else 5.dp,
                                    )
                                    CallLogRow(
                                        entry = entry,
                                        directory = directory,
                                        shape = shape,
                                        onCall = { viewModel.startCall(entry.number) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CallLogRow(
    entry: CallLogEntry,
    directory: Map<String, String>,
    shape: Shape,
    onCall: () -> Unit,
) {
    val palette = LocalPhonePalette.current
    val dialable = PhoneNumber.canDial(entry.number)
    val missed = entry.type == CallType.MISSED
    val title = CallLogRules.displayTitle(entry, directory)
    val subtitle = buildSubtitle(entry)
    val (iconBg, iconTint) = typeIconColors(entry.type, palette)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp)
            .height(64.dp)
            .clip(shape)
            .background(palette.surface)
            .clickable(enabled = dialable, onClick = onCall)
            .padding(start = 12.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center,
        ) {
            AppIcon(
                kind = typeIcon(entry.type),
                contentDescription = CallLogRules.typeLabel(entry.type),
                modifier = Modifier.size(19.dp),
                tint = iconTint,
                strokeWidth = 2.dp,
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium, lineHeight = 21.sp),
                color = if (missed) palette.danger else palette.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                color = if (missed) palette.danger.copy(alpha = 0.8f) else palette.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        RowCallButton(
            description = if (dialable) "拨打 $title" else "号码不可拨打",
            onClick = onCall,
            enabled = dialable,
        )
    }
}

private fun typeIconColors(type: CallType, palette: PhonePalette): Pair<Color, Color> {
    return when (type) {
        CallType.INCOMING -> palette.accentSoft to palette.onAccentSoft
        CallType.OUTGOING -> palette.surfaceAlt to palette.muted
        CallType.MISSED, CallType.REJECTED -> palette.dangerSoft to palette.danger
        CallType.BLOCKED, CallType.UNKNOWN -> palette.surfaceAlt to palette.muted
        CallType.VOICEMAIL -> palette.accentSoft to palette.onAccentSoft
    }
}

private fun typeIcon(type: CallType): PhoneIconKind = when (type) {
    CallType.INCOMING -> PhoneIconKind.Incoming
    CallType.OUTGOING -> PhoneIconKind.Outgoing
    CallType.MISSED -> PhoneIconKind.Missed
    CallType.REJECTED -> PhoneIconKind.Rejected
    CallType.BLOCKED -> PhoneIconKind.Blocked
    CallType.VOICEMAIL -> PhoneIconKind.Voicemail
    CallType.UNKNOWN -> PhoneIconKind.Call
}

private fun buildSubtitle(entry: CallLogEntry): String {
    val detail = when (entry.type) {
        CallType.INCOMING, CallType.OUTGOING -> "${CallLogRules.typeLabel(entry.type)} · ${CallLogRules.detailText(entry)}"
        else -> CallLogRules.detailText(entry)
    }
    return "$detail · ${CallLogRules.timeText(entry.dateMillis)}"
}
