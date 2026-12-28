package com.zenkit.phone.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zenkit.phone.permissions.PhonePermissions
import com.zenkit.phone.ui.components.AppIcon
import com.zenkit.phone.ui.components.PhoneIconKind
import com.zenkit.phone.ui.screen.CallLogScreen
import com.zenkit.phone.ui.screen.ContactsScreen
import com.zenkit.phone.ui.screen.DialerScreen
import com.zenkit.phone.ui.theme.LocalPhonePalette
import com.zenkit.phone.ui.theme.PhoneShapes

@Composable
fun PhoneApp(viewModel: PhoneViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalPhonePalette.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val callLogLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onReadPermissionResult(PhonePermissions.READ_CALL_LOG, granted)
    }
    val contactsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onReadPermissionResult(PhonePermissions.READ_CONTACTS, granted)
    }
    val callLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onCallPermissionResult(granted)
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is PhoneEvent.Message -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(event.text)
                }

                is PhoneEvent.RequestPermission -> {
                    runCatching {
                        when (event.permission) {
                            PhonePermissions.READ_CALL_LOG -> callLogLauncher.launch(PhonePermissions.READ_CALL_LOG)
                            PhonePermissions.READ_CONTACTS -> contactsLauncher.launch(PhonePermissions.READ_CONTACTS)
                            PhonePermissions.CALL_PHONE -> callLauncher.launch(PhonePermissions.CALL_PHONE)
                        }
                    }
                }

                is PhoneEvent.LaunchDirectCall -> {
                    if (!PhoneIntents.placeCall(context, event.number)) {
                        // 直接拨出失败（权限被收回或没有拨号能力）时降级到系统拨号盘。
                        viewModel.fallbackToDial(event.number)
                    }
                }

                is PhoneEvent.LaunchDial -> {
                    if (!PhoneIntents.dial(context, event.number)) {
                        viewModel.notify("没有可用的拨号应用")
                    }
                }
            }
        }
    }

    BackHandler(enabled = state.tab != PhoneTab.DIALER) {
        viewModel.selectTab(PhoneTab.DIALER)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            when (state.tab) {
                PhoneTab.DIALER -> DialerScreen(state = state, viewModel = viewModel)
                PhoneTab.RECENTS -> CallLogScreen(state = state, viewModel = viewModel)
                PhoneTab.CONTACTS -> ContactsScreen(state = state, viewModel = viewModel)
            }
        }

        FloatingCapsuleNav(
            selected = state.tab,
            onSelected = viewModel::selectTab,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 12.dp),
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 92.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                shape = RoundedCornerShape(16.dp),
                containerColor = palette.text,
                contentColor = palette.surface,
                actionColor = palette.accent,
                dismissActionContentColor = palette.muted,
            )
        }
    }
}

@Composable
private fun FloatingCapsuleNav(
    selected: PhoneTab,
    onSelected: (PhoneTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPhonePalette.current
    Surface(
        modifier = modifier,
        shape = PhoneShapes.Pill,
        color = palette.surface,
        contentColor = palette.text,
        shadowElevation = 12.dp,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PhoneTab.entries.forEach { tab ->
                val isSelected = tab == selected
                val contentColor = if (isSelected) palette.onAccentSoft else palette.muted
                Column(
                    modifier = Modifier
                        .clip(PhoneShapes.Pill)
                        .background(if (isSelected) palette.accentSoft else Color.Transparent)
                        .clickable { onSelected(tab) }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AppIcon(
                        kind = tabIcon(tab),
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        tint = contentColor,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = contentColor,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

private fun tabIcon(tab: PhoneTab): PhoneIconKind = when (tab) {
    PhoneTab.DIALER -> PhoneIconKind.Keypad
    PhoneTab.RECENTS -> PhoneIconKind.Recents
    PhoneTab.CONTACTS -> PhoneIconKind.Contacts
}
