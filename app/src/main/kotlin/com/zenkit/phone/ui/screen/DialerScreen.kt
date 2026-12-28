package com.zenkit.phone.ui.screen

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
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
import com.zenkit.phone.ui.PhoneUiState
import com.zenkit.phone.ui.PhoneViewModel
import com.zenkit.phone.ui.components.AppIcon
import com.zenkit.phone.ui.components.ContactAvatar
import com.zenkit.phone.ui.components.PhoneIconKind
import com.zenkit.phone.ui.components.RowCallButton
import com.zenkit.phone.ui.theme.LocalPhonePalette

@Composable
fun DialerScreen(
    state: PhoneUiState,
    viewModel: PhoneViewModel,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPhonePalette.current
    val canDial = DialerInput.canDial(state.dialInput)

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
                        val shape = RoundedCornerShape(
                            topStart = if (first) 18.dp else 5.dp,
                            topEnd = if (first) 18.dp else 5.dp,
                            bottomStart = if (last) 18.dp else 5.dp,
                            bottomEnd = if (last) 18.dp else 5.dp,
                        )
                        DialMatchRow(
                            contact = contact,
                            shape = shape,
                            onSelect = { viewModel.selectContact(contact) },
                            onCall = { viewModel.startCall(contact.number) },
                        )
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
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .alpha(if (canDial) 1f else 0.4f)
                    .clip(CircleShape)
                    .background(palette.accent)
                    .clickable(enabled = canDial) { viewModel.startCall(state.dialInput) },
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    kind = PhoneIconKind.Call,
                    contentDescription = "拨打电话",
                    modifier = Modifier.size(28.dp),
                    tint = palette.onAccent,
                )
            }
            Spacer(Modifier.weight(1f))
            val hasInput = state.dialInput.isNotEmpty()
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .alpha(if (hasInput) 1f else 0.35f)
                    .clip(CircleShape)
                    .combinedClickable(
                        enabled = hasInput,
                        onClick = viewModel::onBackspace,
                        onLongClick = viewModel::onClearDial,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(
                    kind = PhoneIconKind.Backspace,
                    contentDescription = "删除一位，长按清空",
                    modifier = Modifier.size(26.dp),
                    tint = palette.text,
                    strokeWidth = 1.9.dp,
                )
            }
        }

        // 底部为悬浮导航胶囊留出空间，避免遮挡拨号键与操作行。
        Spacer(Modifier.height(96.dp))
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
        if (matchedName != null) {
            Text(
                text = matchedName,
                style = MaterialTheme.typography.titleMedium,
                color = palette.onAccentSoft,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
        }
        if (input.isEmpty()) {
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

@OptIn(ExperimentalFoundationApi::class)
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
    Box(
        modifier = Modifier
            .size(66.dp)
            .clip(CircleShape)
            .background(palette.surface)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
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

@Composable
private fun DialMatchRow(
    contact: PhoneContact,
    shape: Shape,
    onSelect: () -> Unit,
    onCall: () -> Unit,
) {
    val palette = LocalPhonePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 2.dp)
            .height(60.dp)
            .clip(shape)
            .background(palette.surface)
            .clickable(onClick = onSelect)
            .padding(start = 12.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ContactAvatar(name = contact.name, size = 38.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = contact.name,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium, lineHeight = 21.sp),
                color = palette.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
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
