package com.zenkit.phone.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.zenkit.phone.domain.format.PhoneNumber
import com.zenkit.phone.domain.model.PhoneContact
import com.zenkit.phone.ui.PhoneIntents
import com.zenkit.phone.ui.components.AppIcon
import com.zenkit.phone.ui.components.ContactAvatar
import com.zenkit.phone.ui.components.PhoneIconKind
import com.zenkit.phone.ui.components.PillButton
import com.zenkit.phone.ui.components.RowCallButton
import com.zenkit.phone.ui.theme.LocalPhonePalette
import com.zenkit.phone.ui.theme.PhoneShapes

/**
 * 应用内联系人详情（降级页）：优先打开 ZenKit 联系人应用详情，未安装或解析失败时回退到这里。
 * 数据来自系统 ContactsProvider 的同一份内存联系人，不额外保存副本。
 */
@Composable
internal fun ContactDetailDialog(
    contact: PhoneContact,
    onCall: (String) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPhonePalette.current
    val context = LocalContext.current
    val numbers = contact.numbers.ifEmpty { listOf(contact.number) }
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
                    ContactAvatar(name = contact.name, size = 44.dp, photoUri = contact.photoUri)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = contact.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.text,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (contact.starred) {
                                Spacer(Modifier.width(4.dp))
                                AppIcon(
                                    kind = PhoneIconKind.Star,
                                    contentDescription = "收藏联系人",
                                    modifier = Modifier
                                        .padding(top = 1.dp)
                                        .size(14.dp),
                                    tint = palette.accent,
                                    strokeWidth = 1.8.dp,
                                )
                            }
                        }
                        Text(
                            text = "应用内联系人详情",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = palette.muted,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                numbers.forEachIndexed { index, number ->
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
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PillButton(
                        label = "编辑联系人",
                        primary = true,
                        icon = PhoneIconKind.Edit,
                        onClick = {
                            if (PhoneIntents.editContact(context, contact)) {
                                onDismiss()
                            } else {
                                onNotify("没有可用的通讯录应用")
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    PillButton(
                        label = "发短信",
                        primary = false,
                        icon = PhoneIconKind.Message,
                        enabled = PhoneNumber.canDial(contact.number),
                        onClick = {
                            if (PhoneIntents.sendSms(context, contact.number)) {
                                onDismiss()
                            } else {
                                onNotify("没有可用的短信应用")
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
