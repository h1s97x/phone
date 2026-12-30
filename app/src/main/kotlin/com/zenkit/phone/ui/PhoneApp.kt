package com.zenkit.phone.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zenkit.phone.permissions.PhonePermissions
import com.zenkit.phone.ui.components.AppIcon
import com.zenkit.phone.ui.components.PhoneIconKind
import com.zenkit.phone.ui.components.PhoneMotion
import com.zenkit.phone.ui.components.pressScale
import com.zenkit.phone.ui.components.rememberPhoneHaptics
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
    val stateHolder = rememberSaveableStateHolder()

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
        AnimatedContent(
            targetState = state.tab,
            transitionSpec = {
                val forward = targetState.ordinal > initialState.ordinal
                val inDir = if (forward) 1 else -1
                (
                    slideInHorizontally(
                        animationSpec = tween(PhoneMotion.SLOW_MS, easing = FastOutSlowInEasing),
                        initialOffsetX = { inDir * it / 7 },
                    ) + fadeIn(tween(240, delayMillis = 70))
                    ) togetherWith (
                    slideOutHorizontally(
                        animationSpec = tween(PhoneMotion.MEDIUM_MS, easing = FastOutSlowInEasing),
                        targetOffsetX = { -inDir * it / 9 },
                    ) + fadeOut(tween(170))
                    )
            },
            modifier = Modifier.fillMaxSize(),
            label = "phone-tab",
        ) { tab ->
            stateHolder.SaveableStateProvider(tab.name) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                ) {
                    when (tab) {
                        PhoneTab.DIALER -> DialerScreen(state = state, viewModel = viewModel)
                        PhoneTab.RECENTS -> CallLogScreen(state = state, viewModel = viewModel)
                        PhoneTab.CONTACTS -> ContactsScreen(state = state, viewModel = viewModel)
                    }
                }
            }
        }

        FloatingCapsuleNav(
            selected = state.tab,
            missedCount = state.missedCount,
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
                shape = RoundedCornerShape(18.dp),
                containerColor = if (palette.isDark) palette.surfaceAlt else palette.text,
                contentColor = if (palette.isDark) palette.text else palette.surface,
                actionColor = palette.accent,
                dismissActionContentColor = palette.muted,
            )
        }
    }
}

@Composable
private fun FloatingCapsuleNav(
    selected: PhoneTab,
    missedCount: Int,
    onSelected: (PhoneTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPhonePalette.current
    val haptics = rememberPhoneHaptics()
    Surface(
        modifier = modifier,
        shape = PhoneShapes.Pill,
        color = palette.surface,
        contentColor = palette.text,
        shadowElevation = if (palette.isDark) 0.dp else 14.dp,
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, palette.hairline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PhoneTab.entries.forEach { tab ->
                val isSelected = tab == selected
                val interaction = remember(tab) { MutableInteractionSource() }
                val container by animateColorAsState(
                    targetValue = if (isSelected) palette.accentSoft else Color.Transparent,
                    animationSpec = tween(PhoneMotion.MEDIUM_MS),
                    label = "nav-container",
                )
                val content by animateColorAsState(
                    targetValue = if (isSelected) palette.onAccentSoft else palette.muted,
                    animationSpec = tween(PhoneMotion.MEDIUM_MS),
                    label = "nav-content",
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.08f else 1f,
                    animationSpec = PhoneMotion.spatialSpring(dampingRatio = 0.6f, stiffness = 520f),
                    label = "nav-icon",
                )
                Column(
                    modifier = Modifier
                        .pressScale(interaction, pressedScale = 0.9f)
                        .clip(PhoneShapes.Pill)
                        .background(container)
                        .clickable(
                            interactionSource = interaction,
                            indication = ripple(bounded = true, color = palette.accent.copy(alpha = 0.2f)),
                            role = Role.Tab,
                            onClick = {
                                if (!isSelected) {
                                    haptics.select()
                                    onSelected(tab)
                                }
                            },
                        )
                        .padding(horizontal = 15.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        AppIcon(
                            kind = tabIcon(tab),
                            contentDescription = null,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                },
                            tint = content,
                        )
                        val badge = if (tab == PhoneTab.RECENTS) missedBadgeText(missedCount) else null
                        if (badge != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 11.dp, y = (-7).dp)
                                    .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                                    .clip(CircleShape)
                                    .background(palette.danger)
                                    .padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = badge,
                                    color = palette.onDanger,
                                    fontSize = 9.sp,
                                    lineHeight = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = content,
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
