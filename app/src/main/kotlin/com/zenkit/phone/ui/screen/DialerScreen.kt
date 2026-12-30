package com.zenkit.phone.ui.screen

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import com.zenkit.phone.domain.dialer.DialKey
import com.zenkit.phone.domain.dialer.DialKeypad
import com.zenkit.phone.domain.dialer.DialerInput
import com.zenkit.phone.domain.format.PhoneNumber
import com.zenkit.phone.domain.model.PhoneContact
import com.zenkit.phone.ui.PermissionUiState
import com.zenkit.phone.ui.PhoneIntents
import com.zenkit.phone.ui.PhoneUiState
import com.zenkit.phone.ui.PhoneViewModel
import com.zenkit.phone.ui.components.AppIcon
import com.zenkit.phone.ui.components.ContactAvatar
import com.zenkit.phone.ui.components.PhoneIconKind
import com.zenkit.phone.ui.components.PhoneMotion
import com.zenkit.phone.ui.components.Reveal
import com.zenkit.phone.ui.components.RowCallButton
import com.zenkit.phone.ui.components.pressScale
import com.zenkit.phone.ui.components.rememberPhoneHaptics
import com.zenkit.phone.ui.theme.LocalPhonePalette
import com.zenkit.phone.ui.theme.PhoneShapes

@Composable
fun DialerScreen(
    state: PhoneUiState,
    viewModel: PhoneViewModel,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPhonePalette.current
    val haptics = rememberPhoneHaptics()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val canDial = DialerInput.canDial(state.dialInput)
    val numberReady = canDial && PhoneNumber.isStandardLength(state.dialInput)
    val animatedIds = remember { hashSetOf<Long>() }
    var fallbackContact by remember { mutableStateOf<PhoneContact?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            DialDisplay(state = state)

            if (state.dialMatches.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 8.dp),
                ) {
                    itemsIndexed(
                        items = state.dialMatches,
                        key = { _, contact -> "dial-match-${contact.id}" },
                    ) { index, contact ->
                        val first = index == 0
                        val last = index == state.dialMatches.size - 1
                        val shape = PhoneShapes.groupedRow(first, last)
                        val animateIn = remember(contact.id) { animatedIds.add(contact.id) }
                        Reveal(
                            shown = true,
                            delayMs = minOf(index, 6) * 24,
                            fromHidden = animateIn,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            DialMatchRow(
                                contact = contact,
                                shape = shape,
                                onSelect = {
                                    haptics.tick()
                                    viewModel.selectContact(contact)
                                },
                                onCall = { viewModel.startCall(contact.number) },
                                onCopy = { viewModel.notify("已复制号码") },
                                onOpenContact = {
                                    if (!PhoneIntents.openContact(context, contact)) {
                                        fallbackContact = contact
                                    }
                                },
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val hint = when {
                        state.dialInput.isNotEmpty() -> "没有匹配的联系人"
                        state.contactsPermission == PermissionUiState.GRANTED -> "输入号码或拼音首字母联想联系人，长按 0 输入 +"
                        else -> "输入号码或拼音首字母联想联系人；允许联系人权限后可联想本地联系人"
                    }
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 19.sp),
                        color = palette.muted,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        DialQuickActions(
            numberReady = numberReady,
            onPaste = {
                // 仅在用户点击时读取剪贴板，避免启动与输入过程中后台读取。
                viewModel.onPasteNumber(clipboard.getText()?.text.orEmpty())
            },
            onAddContact = {
                if (!PhoneIntents.addContact(context, state.dialInput)) {
                    viewModel.notify("没有可用的通讯录应用")
                }
            },
            onSendSms = {
                if (!PhoneIntents.sendSms(context, state.dialInput)) {
                    viewModel.notify("没有可用的短信应用")
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 8.dp),
        )

        DialPad(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            onDigit = viewModel::onDigit,
            onZeroLongPress = viewModel::onZeroLongPress,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 36.dp)
                .height(78.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.weight(1f))
            CallActionButton(
                canDial = canDial,
                onClick = { viewModel.startCall(state.dialInput) },
            )
            Spacer(Modifier.weight(1f))
            BackspaceButton(
                enabled = state.dialInput.isNotEmpty(),
                onBackspace = viewModel::onBackspace,
                onClear = viewModel::onClearDial,
            )
        }

        // 底部为悬浮导航胶囊留出空间，避免遮挡拨号键与操作行。
        Spacer(Modifier.height(96.dp))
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
private fun DialQuickActions(
    numberReady: Boolean,
    onPaste: () -> Unit,
    onAddContact: () -> Unit,
    onSendSms: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DialQuickAction(
            label = "粘贴",
            icon = PhoneIconKind.Clipboard,
            enabled = true,
            onClick = onPaste,
            modifier = Modifier.weight(1f),
        )
        DialQuickAction(
            label = "新建联系人",
            icon = PhoneIconKind.PersonAdd,
            enabled = numberReady,
            onClick = onAddContact,
            modifier = Modifier.weight(1f),
        )
        DialQuickAction(
            label = "发短信",
            icon = PhoneIconKind.Message,
            enabled = numberReady,
            onClick = onSendSms,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun DialQuickAction(
    label: String,
    icon: PhoneIconKind,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPhonePalette.current
    val haptics = rememberPhoneHaptics()
    val interaction = remember { MutableInteractionSource() }
    val content = if (enabled) palette.text else palette.muted.copy(alpha = 0.45f)
    Row(
        modifier = modifier
            .height(34.dp)
            .pressScale(interaction, pressedScale = 0.95f, enabled = enabled)
            .clip(PhoneShapes.Pill)
            .background(palette.surface)
            .border(1.dp, palette.hairline, PhoneShapes.Pill)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
            ) {
                haptics.tick()
                onClick()
            }
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(
            kind = icon,
            contentDescription = null,
            modifier = Modifier.size(15.dp),
            tint = content,
            strokeWidth = 1.8.dp,
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, lineHeight = 14.sp),
            color = content,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
private fun CallActionButton(
    canDial: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalPhonePalette.current
    val haptics = rememberPhoneHaptics()
    val interaction = remember { MutableInteractionSource() }
    val container by animateColorAsState(
        targetValue = if (canDial) palette.accent else palette.surfaceAlt,
        animationSpec = tween(PhoneMotion.MEDIUM_MS),
        label = "call-button-container",
    )
    val content by animateColorAsState(
        targetValue = if (canDial) palette.onAccent else palette.muted,
        animationSpec = tween(PhoneMotion.MEDIUM_MS),
        label = "call-button-content",
    )
    Box(
        modifier = Modifier
            .pressScale(interaction, pressedScale = 0.9f, enabled = canDial)
            .size(64.dp)
            .shadow(
                elevation = if (canDial) 10.dp else 0.dp,
                shape = CircleShape,
                clip = false,
                ambientColor = palette.accent.copy(alpha = 0.4f),
                spotColor = palette.accent.copy(alpha = 0.5f),
            )
            .clip(CircleShape)
            .background(container)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = canDial,
                role = Role.Button,
            ) {
                haptics.confirm()
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        AppIcon(
            kind = PhoneIconKind.Call,
            contentDescription = "拨打电话",
            modifier = Modifier.size(28.dp),
            tint = content,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BackspaceButton(
    enabled: Boolean,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
) {
    val palette = LocalPhonePalette.current
    val haptics = rememberPhoneHaptics()
    val interaction = remember { MutableInteractionSource() }
    val content by animateColorAsState(
        targetValue = if (enabled) palette.text else palette.muted.copy(alpha = 0.4f),
        animationSpec = tween(PhoneMotion.FAST_MS),
        label = "backspace-content",
    )
    Box(
        modifier = Modifier
            .pressScale(interaction, pressedScale = 0.86f, enabled = enabled)
            .size(56.dp)
            .clip(CircleShape)
            .combinedClickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onLongClick = {
                    haptics.longPress()
                    onClear()
                },
                onClick = {
                    haptics.tick()
                    onBackspace()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        AppIcon(
            kind = PhoneIconKind.Backspace,
            contentDescription = "删除一位，长按清空",
            modifier = Modifier.size(26.dp),
            tint = content,
            strokeWidth = 1.9.dp,
        )
    }
}

@Composable
private fun DialDisplay(state: PhoneUiState) {
    val palette = LocalPhonePalette.current
    val input = state.dialInput
    val matchedName = if (input.isNotEmpty()) state.dialMatches.firstOrNull()?.name else null
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedContent(
            targetState = matchedName,
            transitionSpec = {
                (fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 3 }) togetherWith
                    (fadeOut(tween(110)) + slideOutVertically(tween(150)) { -it / 4 })
            },
            label = "dial-matched-name",
        ) { name ->
            Box(
                modifier = Modifier.height(28.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (name != null) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.onAccentSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        AnimatedContent(
            targetState = input.isEmpty(),
            transitionSpec = { fadeIn(tween(PhoneMotion.FAST_MS)) togetherWith fadeOut(tween(PhoneMotion.FAST_MS)) },
            label = "dial-number",
        ) { empty ->
            if (empty) {
                Text(
                    text = "输入号码",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.muted.copy(alpha = 0.55f),
                    maxLines = 1,
                )
            } else {
                Text(
                    text = PhoneNumber.formatDialInput(input),
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun DialPad(
    onDigit: (Char) -> Unit,
    onZeroLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        DialKeypad.ROWS.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                row.forEach { key ->
                    DialKeyButton(
                        key = key,
                        onClick = { onDigit(key.digit) },
                        onLongClick = if (key.digit == '0') onZeroLongPress else null,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DialKeyButton(
    key: DialKey,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
) {
    val palette = LocalPhonePalette.current
    val haptics = rememberPhoneHaptics()
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .pressScale(interaction, pressedScale = 0.9f)
            .size(66.dp)
            .clip(CircleShape)
            .background(palette.surface)
            .border(1.dp, palette.hairline, CircleShape)
            .combinedClickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onLongClick = if (onLongClick != null) {
                    {
                        haptics.longPress()
                        onLongClick()
                    }
                } else {
                    null
                },
                onClick = {
                    haptics.tick()
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = key.digit.toString(),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 26.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = palette.text,
            )
            if (key.letters.isNotEmpty()) {
                Text(
                    text = key.letters,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        lineHeight = 11.sp,
                        letterSpacing = 1.2.sp,
                    ),
                    color = palette.muted,
                    fontWeight = FontWeight.Normal,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DialMatchRow(
    contact: PhoneContact,
    shape: Shape,
    onSelect: () -> Unit,
    onCall: () -> Unit,
    onCopy: () -> Unit,
    onOpenContact: () -> Unit,
) {
    val palette = LocalPhonePalette.current
    val haptics = rememberPhoneHaptics()
    val clipboard = LocalClipboardManager.current
    val interaction = remember { MutableInteractionSource() }
    val openContact = {
        haptics.tick()
        onOpenContact()
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 2.dp)
            .height(60.dp)
            .pressScale(interaction, pressedScale = 0.978f)
            .clip(shape)
            .background(palette.surface)
            .combinedClickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onLongClick = {
                    haptics.longPress()
                    clipboard.setText(AnnotatedString(contact.number))
                    onCopy()
                },
                onClick = onSelect,
            )
            .padding(start = 12.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ContactAvatar(
            name = contact.name,
            size = 38.dp,
            photoUri = contact.photoUri,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = openContact),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = contact.name,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium, lineHeight = 21.sp),
                color = palette.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable(role = Role.Button, onClick = openContact),
            )
            Text(
                text = PhoneNumber.format(contact.number),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 17.sp),
                color = palette.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        RowCallButton(
            description = "拨打 ${contact.name}",
            onClick = onCall,
            enabled = PhoneNumber.canDial(contact.number),
        )
    }
}
