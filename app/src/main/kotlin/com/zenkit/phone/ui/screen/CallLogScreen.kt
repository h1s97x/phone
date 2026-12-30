package com.zenkit.phone.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.zenkit.phone.domain.calllog.CallLogRules
import com.zenkit.phone.domain.format.PhoneNumber
import com.zenkit.phone.domain.model.CallLogEntry
import com.zenkit.phone.domain.model.CallType
import com.zenkit.phone.domain.model.PhoneContact
import com.zenkit.phone.ui.PermissionUiState
import com.zenkit.phone.ui.PhoneIntents
import com.zenkit.phone.ui.PhoneUiState
import com.zenkit.phone.ui.PhoneViewModel
import com.zenkit.phone.ui.components.AppIcon
import com.zenkit.phone.ui.components.ContactAvatar
import com.zenkit.phone.ui.components.FilterPill
import com.zenkit.phone.ui.components.ListCenteredState
import com.zenkit.phone.ui.components.ListLoadingSkeleton
import com.zenkit.phone.ui.components.ListSectionHeader
import com.zenkit.phone.ui.components.PhoneIconKind
import com.zenkit.phone.ui.components.PhoneSearchField
import com.zenkit.phone.ui.components.PillButton
import com.zenkit.phone.ui.components.Reveal
import com.zenkit.phone.ui.components.RowCallButton
import com.zenkit.phone.ui.components.ScreenHeader
import com.zenkit.phone.ui.components.StateBadge
import com.zenkit.phone.ui.components.pressScale
import com.zenkit.phone.ui.components.rememberPhoneHaptics
import com.zenkit.phone.ui.theme.LocalPhonePalette
import com.zenkit.phone.ui.theme.PhonePalette
import com.zenkit.phone.ui.theme.PhoneShapes

private enum class CallLogContentState { LOADING, ERROR, EMPTY, NO_RESULT, LIST }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CallLogScreen(
    state: PhoneUiState,
    viewModel: PhoneViewModel,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPhonePalette.current
    val granted = state.callLogPermission == PermissionUiState.GRANTED
    val context = LocalContext.current
    val directory = remember(state.contacts) { CallLogRules.directory(state.contacts) }
    val contactDirectory = remember(state.contacts) { CallLogRules.contactDirectory(state.contacts) }
    val animatedIds = remember { hashSetOf<Long>() }
    var detailEntry by remember { mutableStateOf<CallLogEntry?>(null) }
    var fallbackContact by remember { mutableStateOf<PhoneContact?>(null) }
    var expandedIds by remember { mutableStateOf(setOf<Long>()) }
    val openContact: (PhoneContact) -> Unit = { contact ->
        if (!PhoneIntents.openContact(context, contact)) fallbackContact = contact
    }

    val contentState = when {
        state.callLogLoading && state.callLogs.isEmpty() -> CallLogContentState.LOADING
        state.callLogError != null && state.callLogs.isEmpty() -> CallLogContentState.ERROR
        state.callLogs.isEmpty() -> CallLogContentState.EMPTY
        state.callLogSections.isEmpty() -> CallLogContentState.NO_RESULT
        else -> CallLogContentState.LIST
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                ScreenHeader(
                    title = "通话记录",
                    subtitle = when (state.callLogPermission) {
                        PermissionUiState.GRANTED -> "共 ${state.callLogs.size} 条记录"
                        PermissionUiState.CHECKING -> "正在检查权限…"
                        PermissionUiState.ONBOARDING, PermissionUiState.DENIED -> "需要访问系统通话记录"
                    },
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                HeaderActionButton(
                    icon = PhoneIconKind.Settings,
                    description = "系统通话设置",
                    onClick = {
                        if (!PhoneIntents.openCallSettings(context)) {
                            viewModel.notify("无法打开系统通话设置")
                        }
                    },
                )
            }
            if (granted) {
                Spacer(Modifier.height(12.dp))
                PhoneSearchField(
                    query = state.callLogQuery,
                    onQueryChange = viewModel::onCallLogQueryChange,
                    placeholder = "按姓名、拼音或号码筛选",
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
                PermissionUiState.CHECKING -> PermissionCheckingView(icon = PhoneIconKind.Recents)
                PermissionUiState.ONBOARDING, PermissionUiState.DENIED -> PermissionGuideView(
                    icon = PhoneIconKind.Recents,
                    mode = state.callLogPermission,
                    onboardingTitle = "查看通话记录",
                    onboardingDescription = "允许访问系统通话记录后，这里会按时间分组展示来电、去电和未接来电，并支持按姓名、拼音首字母、T9 数字或号码筛选。",
                    deniedTitle = "需要通话记录权限",
                    deniedDescription = "你之前拒绝了通话记录权限，暂时无法显示通话记录。可以点击下方按钮重新授权，或前往系统设置开启「电话」权限。",
                    points = listOf(
                        "读取通话记录" to "展示来电、去电与未接来电，按今天 / 昨天 / 日期分组",
                        "匹配本机联系人" to "用本地联系人补全号码姓名，支持按姓名、拼音、T9 或全部号码筛选",
                        "完全离线" to "不申请网络权限，通话记录不会离开本机",
                    ),
                    allowLabel = "允许访问通话记录",
                    note = "权限仅用于本机读取系统通话记录，可随时在系统设置中关闭。",
                    onAllow = viewModel::requestCallLogPermission,
                    onOpenSettings = viewModel::openAppSettings,
                )

                PermissionUiState.GRANTED -> AnimatedContent(
                    targetState = contentState,
                    transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(140)) },
                    modifier = Modifier.fillMaxSize(),
                    label = "calllog-content",
                ) { target ->
                    Box(Modifier.fillMaxSize()) {
                        when (target) {
                            CallLogContentState.LOADING -> ListLoadingSkeleton(rows = 7, avatarSize = 38)

                            CallLogContentState.ERROR -> ListCenteredState {
                                StateBadge(PhoneIconKind.Recents)
                                Spacer(Modifier.height(16.dp))
                                Text("读取通话记录失败", style = MaterialTheme.typography.titleMedium, color = palette.text)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    state.callLogError.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.muted,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(20.dp))
                                PillButton(
                                    label = "重试",
                                    primary = true,
                                    icon = PhoneIconKind.Check,
                                    onClick = viewModel::retryCallLogs,
                                )
                            }

                            CallLogContentState.EMPTY -> ListCenteredState {
                                StateBadge(PhoneIconKind.Recents)
                                Spacer(Modifier.height(16.dp))
                                Text("还没有通话记录", style = MaterialTheme.typography.titleMedium, color = palette.text)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "拨打或接听电话后，记录会按时间显示在这里。",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.muted,
                                    textAlign = TextAlign.Center,
                                )
                            }

                            CallLogContentState.NO_RESULT -> ListCenteredState {
                                StateBadge(PhoneIconKind.Search)
                                Spacer(Modifier.height(16.dp))
                                Text("没有匹配的通话记录", style = MaterialTheme.typography.titleMedium, color = palette.text)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "没有符合当前筛选条件的记录，试试姓名、拼音、T9 或号码关键词。",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.muted,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(20.dp))
                                PillButton(
                                    label = "清除筛选",
                                    primary = false,
                                    icon = PhoneIconKind.Close,
                                    onClick = viewModel::clearCallLogFilters,
                                )
                            }

                            CallLogContentState.LIST -> LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(bottom = 110.dp),
                            ) {
                                state.callLogSections.forEach { section ->
                                    stickyHeader(key = "calllog-header-${section.title}") {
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
                                        val animateIn = remember(entry.id) { animatedIds.add(entry.id) }
                                        val matchedContact = CallLogRules.contactOf(entry, contactDirectory)
                                        val expandable = CallLogRules.hasCallDetails(entry)
                                        val expanded = entry.id in expandedIds
                                        Column(Modifier.fillMaxWidth()) {
                                            Reveal(
                                                shown = true,
                                                delayMs = minOf(index, 8) * 24,
                                                fromHidden = animateIn,
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                CallLogRow(
                                                    entry = entry,
                                                    directory = directory,
                                                    matchedContact = matchedContact,
                                                    shape = PhoneShapes.groupedRow(first, last),
                                                    expandable = expandable,
                                                    expanded = expanded,
                                                    onToggleDetails = {
                                                        expandedIds = if (expanded) {
                                                            expandedIds - entry.id
                                                        } else {
                                                            expandedIds + entry.id
                                                        }
                                                    },
                                                    onCall = { viewModel.startCall(entry.number) },
                                                    onOpenContact = { matchedContact?.let(openContact) },
                                                    onLongPress = { detailEntry = entry },
                                                )
                                            }
                                            AnimatedVisibility(
                                                visible = expandable && expanded,
                                                enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                                                exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
                                            ) {
                                                CallLogCallDetails(entry = entry)
                                            }
                                        }
                                    }
                                }
                                if (state.callLogCanLoadMore) {
                                    item(key = "calllog-load-more") {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 10.dp, bottom = 4.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            PillButton(
                                                label = if (state.callLogLoading) "加载中…" else "加载更多",
                                                primary = false,
                                                icon = PhoneIconKind.Recents,
                                                enabled = !state.callLogLoading,
                                                onClick = viewModel::loadMoreCallLogs,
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
    }

    detailEntry?.let { entry ->
        val matchedContact = CallLogRules.contactOf(entry, contactDirectory)
        CallLogDetailDialog(
            entry = entry,
            directory = directory,
            matchedContact = matchedContact,
            viewModel = viewModel,
            onOpenContact = { matchedContact?.let(openContact) },
            onCall = {
                detailEntry = null
                viewModel.startCall(entry.number)
            },
            onDismiss = { detailEntry = null },
        )
    }

    fallbackContact?.let { contact ->
        ContactDetailDialog(
            contact = contact,
            onCall = { number ->
                fallbackContact = null
                viewModel.startCall(number)
            },
            onNotify = viewModel::notify,
            onDismiss = { fallbackContact = null },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CallLogRow(
    entry: CallLogEntry,
    directory: Map<String, String>,
    matchedContact: PhoneContact?,
    shape: Shape,
    expandable: Boolean,
    expanded: Boolean,
    onToggleDetails: () -> Unit,
    onCall: () -> Unit,
    onOpenContact: () -> Unit,
    onLongPress: () -> Unit,
) {
    val palette = LocalPhonePalette.current
    val haptics = rememberPhoneHaptics()
    val interaction = remember { MutableInteractionSource() }
    val dialable = PhoneNumber.canDial(entry.number)
    val missed = entry.type == CallType.MISSED
    val title = CallLogRules.displayTitle(entry, directory)
    val subtitle = CallLogRules.subtitle(entry)
    val (iconBg, iconTint) = typeIconColors(entry.type, palette)
    val openContact = {
        haptics.tick()
        onOpenContact()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp)
            .height(64.dp)
            .pressScale(interaction, pressedScale = 0.978f)
            .clip(shape)
            .background(palette.surface)
            .combinedClickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onLongClick = {
                    haptics.longPress()
                    onLongPress()
                },
                onClick = {
                    haptics.tick()
                    if (dialable) onCall() else onLongPress()
                },
            )
            .padding(start = 12.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (matchedContact != null) {
            Box(
                modifier = Modifier.size(38.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = openContact),
                ) {
                    ContactAvatar(name = matchedContact.name, size = 38.dp, photoUri = matchedContact.photoUri)
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(iconBg),
                    contentAlignment = Alignment.Center,
                ) {
                    AppIcon(
                        kind = typeIcon(entry.type),
                        contentDescription = CallLogRules.typeLabel(entry.type),
                        modifier = Modifier.size(9.dp),
                        tint = iconTint,
                        strokeWidth = 1.8.dp,
                    )
                }
            }
        } else {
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
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium, lineHeight = 21.sp),
                color = if (missed) palette.danger else palette.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = if (matchedContact != null) {
                    Modifier.clickable(role = Role.Button, onClick = openContact)
                } else {
                    Modifier
                },
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                color = if (missed) palette.danger.copy(alpha = 0.8f) else palette.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (expandable) {
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) {
                        haptics.tick()
                        onToggleDetails()
                    },
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    kind = PhoneIconKind.ChevronRight,
                    contentDescription = if (expanded) "收起通话明细" else "展开 ${entry.repeatCount} 次通话明细",
                    modifier = Modifier
                        .size(16.dp)
                        .rotate(if (expanded) 90f else 0f),
                    tint = palette.muted,
                    strokeWidth = 2.dp,
                )
            }
        }
        Spacer(Modifier.width(4.dp))
        RowCallButton(
            description = if (dialable) "拨打 $title" else "号码不可拨打",
            onClick = onCall,
            enabled = dialable,
        )
    }
}

/** 合并记录展开后的每次通话明细：时间 + 当次通话结果 / 时长。 */
@Composable
private fun CallLogCallDetails(
    entry: CallLogEntry,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPhonePalette.current
    val lines = remember(entry) { CallLogRules.callTexts(entry) }
    val detailColor = if (entry.type == CallType.MISSED) palette.danger else palette.text
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(PhoneShapes.CardSmall)
            .background(palette.surfaceAlt)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        lines.forEachIndexed { index, line ->
            if (index > 0) Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = line.time,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = palette.muted,
                    modifier = Modifier.width(48.dp),
                )
                Text(
                    text = line.detail,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = detailColor,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CallLogDetailDialog(
    entry: CallLogEntry,
    directory: Map<String, String>,
    matchedContact: PhoneContact?,
    viewModel: PhoneViewModel,
    onOpenContact: () -> Unit,
    onCall: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPhonePalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val haptics = rememberPhoneHaptics()
    val rawNumber = entry.number.trim()
    val hasNumber = rawNumber.isNotEmpty() && !PhoneNumber.isUnknownNumber(rawNumber)
    val dialable = PhoneNumber.canDial(entry.number)
    val title = CallLogRules.displayTitle(entry, directory)
    val contactName = entry.cachedName?.trim()?.takeIf { it.isNotEmpty() }
        ?: directory[PhoneNumber.canonicalKey(entry.number)]
    val items = remember(entry) { CallLogRules.detailItems(entry) }
    val callTexts = remember(entry) { CallLogRules.callTexts(entry) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            shape = PhoneShapes.Card,
            color = palette.surface,
            contentColor = palette.text,
            tonalElevation = 0.dp,
            border = BorderStroke(1.dp, palette.hairline),
            shadowElevation = if (palette.isDark) 0.dp else 18.dp,
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 18.dp, vertical = 18.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (matchedContact != null) {
                    val openContact = {
                        haptics.tick()
                        onDismiss()
                        onOpenContact()
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(role = Role.Button, onClick = openContact),
                        ) {
                            ContactAvatar(
                                name = matchedContact.name,
                                size = 44.dp,
                                photoUri = matchedContact.photoUri,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.text,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .clickable(role = Role.Button, onClick = openContact),
                        )
                    }
                } else {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.text,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(PhoneShapes.CardSmall)
                        .background(palette.surfaceAlt)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    items.forEachIndexed { index, (label, value) ->
                        if (index > 0) Spacer(Modifier.height(7.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                color = palette.muted,
                                modifier = Modifier.width(68.dp),
                            )
                            Text(
                                text = value,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.text,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (callTexts.size > 1) {
                    Spacer(Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(PhoneShapes.CardSmall)
                            .background(palette.surfaceAlt)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = "通话明细",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
                            color = palette.text,
                        )
                        Spacer(Modifier.height(7.dp))
                        callTexts.forEachIndexed { index, line ->
                            if (index > 0) Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = line.time,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                    color = palette.muted,
                                    modifier = Modifier.width(48.dp),
                                )
                                Text(
                                    text = line.detail,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (entry.type == CallType.MISSED) palette.danger else palette.text,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                if (matchedContact != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PillButton(
                            label = "查看联系人",
                            primary = false,
                            icon = PhoneIconKind.Person,
                            onClick = {
                                haptics.tick()
                                onDismiss()
                                onOpenContact()
                            },
                            modifier = Modifier.weight(1f),
                        )
                        PillButton(
                            label = "编辑联系人",
                            primary = false,
                            icon = PhoneIconKind.Edit,
                            onClick = {
                                if (PhoneIntents.editContact(context, matchedContact)) {
                                    onDismiss()
                                } else {
                                    viewModel.notify("没有可用的通讯录应用")
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PillButton(
                        label = "拨打",
                        primary = true,
                        icon = PhoneIconKind.Call,
                        enabled = dialable,
                        onClick = onCall,
                        modifier = Modifier.weight(1f),
                    )
                    PillButton(
                        label = "发短信",
                        primary = false,
                        icon = PhoneIconKind.Message,
                        enabled = hasNumber && dialable,
                        onClick = {
                            if (PhoneIntents.sendSms(context, entry.number)) {
                                onDismiss()
                            } else {
                                viewModel.notify("没有可用的短信应用")
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PillButton(
                        label = "复制号码",
                        primary = false,
                        icon = PhoneIconKind.Copy,
                        enabled = hasNumber,
                        onClick = {
                            clipboard.setText(AnnotatedString(rawNumber))
                            viewModel.notify("已复制号码")
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f),
                    )
                    PillButton(
                        label = "新建联系人",
                        primary = false,
                        icon = PhoneIconKind.PersonAdd,
                        enabled = hasNumber && dialable,
                        onClick = {
                            if (PhoneIntents.addContact(context, entry.number, contactName)) {
                                onDismiss()
                            } else {
                                viewModel.notify("没有可用的通讯录应用")
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(PhoneShapes.Pill)
                        .clickable(
                            role = Role.Button,
                            onClick = onDismiss,
                        )
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "关闭",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.muted,
                    )
                }
            }
        }
    }
}

private fun typeIconColors(type: CallType, palette: PhonePalette): Pair<Color, Color> = when (type) {
    CallType.INCOMING -> palette.accentSoft to palette.onAccentSoft
    CallType.OUTGOING -> palette.surfaceAlt to palette.muted
    CallType.MISSED, CallType.REJECTED -> palette.dangerSoft to palette.danger
    CallType.BLOCKED, CallType.UNKNOWN -> palette.surfaceAlt to palette.muted
    CallType.ANSWERED_EXTERNALLY -> palette.accentSoft to palette.onAccentSoft
    CallType.VOICEMAIL -> palette.accentSoft to palette.onAccentSoft
}

private fun typeIcon(type: CallType): PhoneIconKind = when (type) {
    CallType.INCOMING -> PhoneIconKind.Incoming
    CallType.OUTGOING -> PhoneIconKind.Outgoing
    CallType.MISSED -> PhoneIconKind.Missed
    CallType.REJECTED -> PhoneIconKind.Rejected
    CallType.BLOCKED -> PhoneIconKind.Blocked
    CallType.ANSWERED_EXTERNALLY -> PhoneIconKind.AnsweredElsewhere
    CallType.VOICEMAIL -> PhoneIconKind.Voicemail
    CallType.UNKNOWN -> PhoneIconKind.Call
}

@Composable
private fun HeaderActionButton(
    icon: PhoneIconKind,
    description: String,
    onClick: () -> Unit,
) {
    val palette = LocalPhonePalette.current
    val haptics = rememberPhoneHaptics()
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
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
