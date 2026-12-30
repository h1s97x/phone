package com.zenkit.phone.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.zenkit.phone.domain.contacts.ContactIndex
import com.zenkit.phone.domain.format.PhoneNumber
import com.zenkit.phone.domain.model.PhoneContact
import com.zenkit.phone.ui.PermissionUiState
import com.zenkit.phone.ui.PhoneIntents
import com.zenkit.phone.ui.PhoneUiState
import com.zenkit.phone.ui.PhoneViewModel
import com.zenkit.phone.ui.components.AppIcon
import com.zenkit.phone.ui.components.ContactAvatar
import com.zenkit.phone.ui.components.ListCenteredState
import com.zenkit.phone.ui.components.ListLoadingSkeleton
import com.zenkit.phone.ui.components.ListSectionHeader
import com.zenkit.phone.ui.components.PhoneIconKind
import com.zenkit.phone.ui.components.PhoneSearchField
import com.zenkit.phone.ui.components.PillButton
import com.zenkit.phone.ui.components.Reveal
import com.zenkit.phone.ui.components.RowCallButton
import com.zenkit.phone.ui.components.ScreenActionButton
import com.zenkit.phone.ui.components.ScreenHeader
import com.zenkit.phone.ui.components.StateBadge
import com.zenkit.phone.ui.components.pressScale
import com.zenkit.phone.ui.components.rememberPhoneHaptics
import com.zenkit.phone.ui.theme.LocalPhonePalette
import com.zenkit.phone.ui.theme.PhoneShapes
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private enum class ContactsContentState { LOADING, ERROR, EMPTY, NO_RESULT, LIST }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ContactsScreen(
    state: PhoneUiState,
    viewModel: PhoneViewModel,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPhonePalette.current
    val context = LocalContext.current
    val granted = state.contactsPermission == PermissionUiState.GRANTED
    val animatedIds = remember { hashSetOf<Long>() }
    var pickerContact by remember { mutableStateOf<PhoneContact?>(null) }
    var fallbackContact by remember { mutableStateOf<PhoneContact?>(null) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val haptics = rememberPhoneHaptics()
    var railHeight by remember { mutableStateOf(0) }
    var railPulse by remember { mutableStateOf<Char?>(null) }
    var railJob by remember { mutableStateOf<Job?>(null) }
    val openContact: (PhoneContact) -> Unit = { contact ->
        if (!PhoneIntents.openContact(context, contact)) fallbackContact = contact
    }

    val contentState = when {
        state.contactsLoading && state.contacts.isEmpty() -> ContactsContentState.LOADING
        state.contactsError != null && state.contacts.isEmpty() -> ContactsContentState.ERROR
        state.contacts.isEmpty() -> ContactsContentState.EMPTY
        state.filteredContacts.isEmpty() -> ContactsContentState.NO_RESULT
        else -> ContactsContentState.LIST
    }
    val sections = remember(state.filteredContacts) { ContactIndex.sections(state.filteredContacts) }
    val headerOffsets = remember(sections) { ContactIndex.headerOffsets(sections) }
    val hasIndex = remember(sections) {
        sections.any { it.title.length == 1 && it.title[0] in ContactIndex.LETTERS }
    }
    val visibleSectionTitle by remember(sections, listState) {
        derivedStateOf { ContactIndex.sectionAt(sections, listState.firstVisibleItemIndex)?.title }
    }
    val activeRailLetter = railPulse ?: visibleSectionTitle?.singleOrNull()?.takeIf { it in ContactIndex.LETTERS }

    LaunchedEffect(state.contactsQuery, state.contactsLoaded) {
        if (state.filteredContacts.isNotEmpty()) listState.scrollToItem(0)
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
                    title = "联系人",
                    subtitle = when (state.contactsPermission) {
                        PermissionUiState.GRANTED -> "共 ${state.contacts.size} 位联系人"
                        PermissionUiState.CHECKING -> "正在检查权限…"
                        PermissionUiState.ONBOARDING, PermissionUiState.DENIED -> "需要访问系统联系人"
                    },
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                ScreenActionButton(
                    icon = PhoneIconKind.Contacts,
                    description = "打开联系人应用",
                    onClick = {
                        if (!PhoneIntents.openContactsApp(context)) {
                            viewModel.notify("没有可用的联系人应用")
                        }
                    },
                )
            }
            if (granted) {
                Spacer(Modifier.height(12.dp))
                PhoneSearchField(
                    query = state.contactsQuery,
                    onQueryChange = viewModel::onContactsQueryChange,
                    placeholder = "搜索姓名、拼音首字母或号码",
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(top = 8.dp),
        ) {
            when (state.contactsPermission) {
                PermissionUiState.CHECKING -> PermissionCheckingView(icon = PhoneIconKind.Contacts)
                PermissionUiState.ONBOARDING, PermissionUiState.DENIED -> PermissionGuideView(
                    icon = PhoneIconKind.Contacts,
                    mode = state.contactsPermission,
                    onboardingTitle = "快速搜索与拨打",
                    onboardingDescription = "允许访问系统联系人后，这里会列出本机联系人，支持按姓名、拼音首字母或号码搜索，并一键呼叫。",
                    deniedTitle = "需要联系人权限",
                    deniedDescription = "你之前拒绝了联系人权限，暂时无法显示联系人。可以点击下方按钮重新授权，或前往系统设置开启「电话」权限。",
                    points = listOf(
                        "读取联系人" to "显示姓名与首选号码，在联系人页与拨号盘联想中使用",
                        "快速拨打" to "点按联系人即可呼叫，支持姓名、拼音首字母与号码搜索",
                        "完全离线" to "不申请网络权限，联系人不会离开本机",
                    ),
                    allowLabel = "允许访问联系人",
                    note = "权限仅用于本机读取系统联系人，可随时在系统设置中关闭。",
                    onAllow = viewModel::requestContactsPermission,
                    onOpenSettings = viewModel::openAppSettings,
                )

                PermissionUiState.GRANTED -> AnimatedContent(
                    targetState = contentState,
                    transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(140)) },
                    modifier = Modifier.fillMaxSize(),
                    label = "contacts-content",
                ) { target ->
                    Box(Modifier.fillMaxSize()) {
                        when (target) {
                            ContactsContentState.LOADING -> ListLoadingSkeleton(rows = 8, avatarSize = 40)

                            ContactsContentState.ERROR -> ListCenteredState {
                                StateBadge(PhoneIconKind.Contacts)
                                Spacer(Modifier.height(16.dp))
                                Text("读取联系人失败", style = MaterialTheme.typography.titleMedium, color = palette.text)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    state.contactsError.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.muted,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(20.dp))
                                PillButton(
                                    label = "重试",
                                    primary = true,
                                    icon = PhoneIconKind.Check,
                                    onClick = viewModel::retryContacts,
                                )
                            }

                            ContactsContentState.EMPTY -> ListCenteredState {
                                StateBadge(PhoneIconKind.Contacts)
                                Spacer(Modifier.height(16.dp))
                                Text("还没有联系人", style = MaterialTheme.typography.titleMedium, color = palette.text)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "系统通讯录中还没有保存联系人，保存后会显示在这里。",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.muted,
                                    textAlign = TextAlign.Center,
                                )
                            }

                            ContactsContentState.NO_RESULT -> ListCenteredState {
                                StateBadge(PhoneIconKind.Search)
                                Spacer(Modifier.height(16.dp))
                                Text("没有找到匹配的联系人", style = MaterialTheme.typography.titleMedium, color = palette.text)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "试试其他关键词：姓名、拼音首字母或号码片段。",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.muted,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(20.dp))
                                PillButton(
                                    label = "清除搜索",
                                    primary = false,
                                    icon = PhoneIconKind.Close,
                                    onClick = viewModel::clearContactsQuery,
                                )
                            }

                            ContactsContentState.LIST -> {
                                Box(Modifier.fillMaxSize()) {
                                    LazyColumn(
                                        state = listState,
                                        modifier = Modifier.fillMaxSize(),
                                        contentPadding = PaddingValues(
                                            bottom = 110.dp,
                                            end = if (hasIndex) 22.dp else 0.dp,
                                        ),
                                    ) {
                                        sections.forEach { section ->
                                            stickyHeader(key = "contact-header-${section.title}") {
                                                ListSectionHeader(
                                                    title = section.title,
                                                    count = section.contacts.size,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .background(palette.background),
                                                )
                                            }
                                            itemsIndexed(
                                                items = section.contacts,
                                                key = { _, contact -> "contact-${contact.id}" },
                                            ) { index, contact ->
                                                val animateIn = remember(contact.id) { animatedIds.add(contact.id) }
                                                Reveal(
                                                    shown = true,
                                                    delayMs = minOf(index, 8) * 24,
                                                    fromHidden = animateIn,
                                                    modifier = Modifier.fillMaxWidth(),
                                                ) {
                                                    ContactRow(
                                                        contact = contact,
                                                        shape = PhoneShapes.groupedRow(
                                                            first = index == 0,
                                                            last = index == section.contacts.lastIndex,
                                                        ),
                                                        onCall = {
                                                            if (contact.numbers.size > 1) {
                                                                pickerContact = contact
                                                            } else {
                                                                viewModel.startCall(contact.number)
                                                            }
                                                        },
                                                        onOpenContact = { openContact(contact) },
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (hasIndex) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.CenterEnd)
                                                .fillMaxHeight()
                                                .padding(top = 8.dp, bottom = 8.dp, end = 2.dp),
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxHeight()
                                                    .width(24.dp)
                                                    .clip(PhoneShapes.Pill)
                                                    .background(palette.surfaceAlt.copy(alpha = 0.72f))
                                                    .onSizeChanged { railHeight = it.height }
                                                    .pointerInput(sections, listState) {
                                                        var lastLetter: Char? = null
                                                        fun selectAt(y: Float) {
                                                            if (railHeight <= 0) return
                                                            val index = ((y / railHeight) * ContactIndex.LETTERS.size)
                                                                .toInt()
                                                                .coerceIn(0, ContactIndex.LETTERS.lastIndex)
                                                            val letter = ContactIndex.LETTERS[index]
                                                            val target = ContactIndex.letterHeaderIndex(sections, letter)
                                                            if (target < 0) return
                                                            if (letter != lastLetter) {
                                                                lastLetter = letter
                                                                railPulse = letter
                                                                haptics.tick()
                                                                railJob?.cancel()
                                                                railJob = scope.launch {
                                                                    listState.scrollToItem(target)
                                                                }
                                                            }
                                                        }
                                                        awaitEachGesture {
                                                            val down = awaitFirstDown(requireUnconsumed = false)
                                                            selectAt(down.position.y)
                                                            down.consume()
                                                            while (true) {
                                                                val event = awaitPointerEvent()
                                                                val change = event.changes
                                                                    .firstOrNull { it.id == down.id } ?: break
                                                                if (!change.pressed) break
                                                                selectAt(change.position.y)
                                                                change.consume()
                                                            }
                                                            lastLetter = null
                                                            railPulse = null
                                                        }
                                                    },
                                            ) {
                                                ContactIndex.LETTERS.forEach { letter ->
                                                    val available = headerOffsets.containsKey(letter.toString())
                                                    val active = activeRailLetter == letter
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .fillMaxWidth()
                                                            .semantics {
                                                                contentDescription = "跳转到 $letter 分组"
                                                            },
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        if (active) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(18.dp)
                                                                    .clip(CircleShape)
                                                                    .background(palette.accent),
                                                            )
                                                        }
                                                        Text(
                                                            text = letter.toString(),
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontSize = 10.sp,
                                                                fontWeight = if (active) {
                                                                    FontWeight.Bold
                                                                } else {
                                                                    FontWeight.Medium
                                                                },
                                                            ),
                                                            color = when {
                                                                active -> palette.onAccent
                                                                available -> palette.muted
                                                                else -> palette.muted.copy(alpha = 0.28f)
                                                            },
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    railPulse?.let { letter ->
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .size(64.dp)
                                                .clip(CircleShape)
                                                .background(palette.accent.copy(alpha = 0.92f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = letter.toString(),
                                                style = MaterialTheme.typography.headlineLarge.copy(
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = palette.onAccent,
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

    pickerContact?.let { contact ->
        ContactNumberPickerDialog(
            contact = contact,
            onCall = { number ->
                pickerContact = null
                viewModel.startCall(number)
            },
            onOpenContact = {
                pickerContact = null
                openContact(contact)
            },
            onDismiss = { pickerContact = null },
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

@Composable
private fun ContactNumberPickerDialog(
    contact: PhoneContact,
    onCall: (String) -> Unit,
    onOpenContact: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPhonePalette.current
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
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ContactAvatar(
                        name = contact.name,
                        size = 42.dp,
                        photoUri = contact.photoUri,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onOpenContact),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = contact.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.text,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(role = Role.Button, onClick = onOpenContact),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "选择要拨打的号码；点按头像或姓名查看联系人",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = palette.muted,
                )
                Spacer(Modifier.height(12.dp))
                contact.numbers.forEachIndexed { index, number ->
                    if (index > 0) Spacer(Modifier.height(6.dp))
                    val dialable = PhoneNumber.canDial(number)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(PhoneShapes.CardSmall)
                            .background(palette.surfaceAlt)
                            .clickable(
                                enabled = dialable,
                                role = Role.Button,
                            ) {
                                onCall(number)
                            }
                            .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = PhoneNumber.format(number),
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (index == 0) "首选号码" else "号码 ${index + 1}",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = palette.muted,
                            )
                        }
                        RowCallButton(
                            description = if (dialable) "拨打 ${PhoneNumber.format(number)}" else "号码不可拨打",
                            onClick = { onCall(number) },
                            enabled = dialable,
                        )
                    }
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
                        text = "取消",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.muted,
                    )
                }
            }
        }
    }
}

@Composable
private fun ContactRow(
    contact: PhoneContact,
    shape: Shape,
    onCall: () -> Unit,
    onOpenContact: () -> Unit,
) {
    val palette = LocalPhonePalette.current
    val haptics = rememberPhoneHaptics()
    val interaction = remember { MutableInteractionSource() }
    val dialable = PhoneNumber.canDial(contact.number)
    val openContact = {
        haptics.tick()
        onOpenContact()
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp)
            .height(62.dp)
            .pressScale(interaction, pressedScale = 0.978f, enabled = dialable)
            .clip(shape)
            .background(palette.surface)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = dialable,
                role = Role.Button,
            ) {
                haptics.tick()
                onCall()
            }
            .padding(start = 12.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ContactAvatar(
            name = contact.name,
            size = 40.dp,
            photoUri = contact.photoUri,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = openContact),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = contact.name,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium, lineHeight = 22.sp),
                    color = palette.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clickable(role = Role.Button, onClick = openContact),
                )
                if (contact.starred) {
                    Spacer(Modifier.width(4.dp))
                    AppIcon(
                        kind = PhoneIconKind.Star,
                        contentDescription = "收藏联系人",
                        modifier = Modifier.size(14.dp),
                        tint = palette.accent,
                        strokeWidth = 1.8.dp,
                    )
                }
            }
            Text(
                text = if (contact.numbers.size > 1) {
                    "${PhoneNumber.format(contact.number)} · 共 ${contact.numbers.size} 个号码"
                } else {
                    PhoneNumber.format(contact.number)
                },
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
                color = palette.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        RowCallButton(
            description = if (dialable) "拨打 ${contact.name}" else "号码不可拨打",
            onClick = onCall,
            enabled = dialable,
        )
    }
}
