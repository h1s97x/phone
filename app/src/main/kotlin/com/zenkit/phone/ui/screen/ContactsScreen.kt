package com.zenkit.phone.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zenkit.phone.domain.format.PhoneNumber
import com.zenkit.phone.domain.model.PhoneContact
import com.zenkit.phone.ui.PermissionUiState
import com.zenkit.phone.ui.PhoneUiState
import com.zenkit.phone.ui.PhoneViewModel
import com.zenkit.phone.ui.components.ContactAvatar
import com.zenkit.phone.ui.components.ListCenteredState
import com.zenkit.phone.ui.components.PhoneIconKind
import com.zenkit.phone.ui.components.PhoneSearchField
import com.zenkit.phone.ui.components.PillButton
import com.zenkit.phone.ui.components.RowCallButton
import com.zenkit.phone.ui.components.ScreenHeader
import com.zenkit.phone.ui.components.StateBadge
import com.zenkit.phone.ui.theme.LocalPhonePalette

@Composable
fun ContactsScreen(
    state: PhoneUiState,
    viewModel: PhoneViewModel,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPhonePalette.current
    val granted = state.contactsPermission == PermissionUiState.GRANTED

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        ) {
            ScreenHeader(
                title = "联系人",
                subtitle = when (state.contactsPermission) {
                    PermissionUiState.GRANTED -> "共 ${state.contacts.size} 位联系人"
                    PermissionUiState.CHECKING -> "正在检查权限…"
                    PermissionUiState.ONBOARDING, PermissionUiState.DENIED -> "需要访问系统联系人"
                },
                modifier = Modifier.padding(top = 10.dp),
            )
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
                PermissionUiState.CHECKING -> PermissionCheckingView()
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
                PermissionUiState.GRANTED -> when {
                    state.contactsLoading && state.contacts.isEmpty() -> {
                        ListCenteredState {
                            CircularProgressIndicator(color = palette.accent, strokeWidth = 3.dp)
                            Spacer(Modifier.height(14.dp))
                            Text("正在读取联系人…", style = MaterialTheme.typography.bodyMedium, color = palette.muted)
                        }
                    }

                    state.contactsError != null && state.contacts.isEmpty() -> {
                        ListCenteredState {
                            StateBadge(PhoneIconKind.Contacts)
                            Spacer(Modifier.height(14.dp))
                            Text("读取联系人失败", style = MaterialTheme.typography.titleMedium, color = palette.text)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                state.contactsError,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.muted,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(18.dp))
                            PillButton(label = "重试", primary = true, onClick = viewModel::retryContacts)
                        }
                    }

                    state.contacts.isEmpty() -> {
                        ListCenteredState {
                            StateBadge(PhoneIconKind.Contacts)
                            Spacer(Modifier.height(14.dp))
                            Text("还没有联系人", style = MaterialTheme.typography.titleMedium, color = palette.text)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "系统通讯录中还没有保存联系人，保存后会显示在这里。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.muted,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    state.filteredContacts.isEmpty() -> {
                        ListCenteredState {
                            StateBadge(PhoneIconKind.Search)
                            Spacer(Modifier.height(14.dp))
                            Text("没有找到匹配的联系人", style = MaterialTheme.typography.titleMedium, color = palette.text)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "试试其他关键词：姓名、拼音首字母或号码片段。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.muted,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(18.dp))
                            PillButton(label = "清除搜索", primary = false, onClick = viewModel::clearContactsQuery)
                        }
                    }

                    else -> {
                        val shape = RoundedCornerShape(18.dp)
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = 110.dp),
                        ) {
                            itemsIndexed(
                                items = state.filteredContacts,
                                key = { _, contact -> "contact-${contact.id}" },
                            ) { _, contact ->
                                ContactRow(
                                    contact = contact,
                                    shape = shape,
                                    onCall = { viewModel.startCall(contact.number) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactRow(
    contact: PhoneContact,
    shape: RoundedCornerShape,
    onCall: () -> Unit,
) {
    val palette = LocalPhonePalette.current
    val dialable = PhoneNumber.canDial(contact.number)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp)
            .height(62.dp)
            .clip(shape)
            .background(palette.surface)
            .clickable(enabled = dialable, onClick = onCall)
            .padding(start = 12.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ContactAvatar(name = contact.name, size = 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = contact.name,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium, lineHeight = 22.sp),
                color = palette.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = PhoneNumber.format(contact.number),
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
