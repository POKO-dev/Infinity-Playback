/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.screens.settings

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import chromahub.rhythm.app.infrastructure.service.OxytocinLiveUpdateController
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.shared.presentation.components.common.CollapsibleHeaderScreen
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.infinity.InfinityAmbientHeaderGlow
import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonSize
import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonTone
import chromahub.rhythm.app.shared.presentation.infinity.InfinityHapticKind
import chromahub.rhythm.app.shared.presentation.infinity.InfinityIconBadge
import chromahub.rhythm.app.shared.presentation.infinity.InfinityPillButton
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySectionCard
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySwitch
import chromahub.rhythm.app.shared.presentation.infinity.InfinityTokens
import chromahub.rhythm.app.shared.presentation.infinity.performInfinityHaptic
import chromahub.rhythm.app.ui.LocalMiniPlayerPadding

/**
 * Pure Infinity UI Settings screen for Android 16/17 Live Updates, HyperOS Super Island,
 * background keep-alive, Autostart shortcut, and 120Hz display refresh preference.
 */
@Composable
fun HyperOsSettingsScreen(onBackClick: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val palette = InfinityTokens.palette()
    val appSettings = remember(context) { AppSettings.getInstance(context) }

    val stopOnClose by appSettings.stopPlaybackOnAppClose.collectAsState()
    val statusBarTicker by appSettings.uiPrefs.statusBarTickerEnabled.collectAsState()
    val liveSleepTimer by appSettings.liveUpdateSleepTimerEnabled.collectAsState()
    val liveOfflineDownload by appSettings.liveUpdateOfflineDownloadEnabled.collectAsState()
    val hyperOsFocus by appSettings.hyperOsFocusLyricsEnabled.collectAsState()
    val highRefreshHint by appSettings.highRefreshRateHint.collectAsState()

    val promoSupported = remember { OxytocinLiveUpdateController.isPromotionSupported() }
    var promoGranted by remember {
        mutableStateOf(OxytocinLiveUpdateController.canPostPromotedNotifications(context))
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                promoGranted = OxytocinLiveUpdateController.canPostPromotedNotifications(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val keepPlayingAfterSwipe = !stopOnClose

    fun openBackgroundPermissions() {
        val miuiIntent = Intent().apply {
            component = ComponentName(
                "com.miui.securitycenter",
                "com.miui.permcenter.autostart.AutoStartManagementActivity",
            )
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val openedMiui = runCatching { context.startActivity(miuiIntent) }.isSuccess
        if (openedMiui) return

        val batteryIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val openedBattery = runCatching { context.startActivity(batteryIntent) }.isSuccess
        if (openedBattery) return

        val appDetailsIntent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(appDetailsIntent) }
    }

    Box(modifier = Modifier.fillMaxSize().background(palette.background)) {
        InfinityAmbientHeaderGlow(
            modifier = Modifier.fillMaxWidth(),
            depth = 220.dp,
            peakAlpha = 0.22f,
        )

        CollapsibleHeaderScreen(
            title = "System & HyperOS",
            showBackButton = true,
            onBackClick = onBackClick,
        ) { modifier ->
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(
                    top = 8.dp,
                    bottom = 32.dp + LocalMiniPlayerPadding.current.calculateBottomPadding(),
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    InfinitySectionCard(
                        title = "Background Playback",
                        subtitle = "Keep audio alive when you leave or swipe the app away",
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        HyperOsToggleRow(
                            icon = MaterialSymbolIcon("play_circle", filled = keepPlayingAfterSwipe),
                            title = "Keep Playing After Swiping Away",
                            subtitle = "Prevent playback from stopping when closing from recents",
                            checked = keepPlayingAfterSwipe,
                            onCheckedChange = { keep ->
                                performInfinityHaptic(view, InfinityHapticKind.TICK)
                                appSettings.setStopPlaybackOnAppClose(!keep)
                            },
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        InfinityPillButton(
                            onClick = {
                                performInfinityHaptic(view, InfinityHapticKind.CONFIRM)
                                openBackgroundPermissions()
                            },
                            tone = InfinityButtonTone.SURFACE,
                            size = InfinityButtonSize.MD,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                imageVector = MaterialSymbolIcon("battery_saver", filled = true),
                                contentDescription = null,
                                tint = palette.foreground,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Autostart & Battery Settings",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.foreground,
                            )
                        }
                    }
                }

                item {
                    InfinitySectionCard(
                        title = "Super Island & Live Updates",
                        subtitle = if (promoSupported) {
                            if (promoGranted) "Android 16/17 Live Updates active · bridges natively to HyperOS Super Island"
                            else "Grant Live Updates permission so pills pin directly into Super Island"
                        } else {
                            "Opt-in live status-bar pills for Xiaomi HyperOS, Flyme & Android 16+"
                        },
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        if (promoSupported) {
                            if (promoGranted) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFF4ADE80).copy(alpha = 0.14f))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = MaterialSymbolIcon("check_circle", filled = true),
                                        contentDescription = null,
                                        tint = Color(0xFF4ADE80),
                                    )
                                    Text(
                                        text = "Live Updates Permission Granted",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.foreground,
                                    )
                                }
                            } else {
                                InfinityPillButton(
                                    onClick = {
                                        performInfinityHaptic(view, InfinityHapticKind.CONFIRM)
                                        runCatching {
                                            context.startActivity(
                                                OxytocinLiveUpdateController.createPromotedPermissionIntent(context)
                                            )
                                        }
                                    },
                                    tone = InfinityButtonTone.ACCENT,
                                    size = InfinityButtonSize.MD,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(
                                        imageVector = MaterialSymbolIcon("notifications", filled = true),
                                        contentDescription = null,
                                        tint = Color.White,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Grant Live Updates Permission",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                        }

                        HyperOsToggleRow(
                            icon = MaterialSymbolIcon("subtitles", filled = statusBarTicker),
                            title = "Live Synced Lyrics",
                            subtitle = "Show the active lyric line in a status-bar pill; tap to open Now Playing",
                            checked = statusBarTicker,
                            onCheckedChange = { enabled ->
                                performInfinityHaptic(view, InfinityHapticKind.TICK)
                                appSettings.uiPrefs.setStatusBarTickerEnabled(enabled)
                                if (!enabled) OxytocinLiveUpdateController.cancelLyricLiveUpdate(context)
                            },
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        HyperOsToggleRow(
                            icon = MaterialSymbolIcon("timer", filled = liveSleepTimer),
                            title = "Live Sleep Timer",
                            subtitle = "Countdown pill with quick +10 min and Cancel buttons",
                            checked = liveSleepTimer,
                            onCheckedChange = { enabled ->
                                performInfinityHaptic(view, InfinityHapticKind.TICK)
                                appSettings.setLiveUpdateSleepTimerEnabled(enabled)
                                if (!enabled) OxytocinLiveUpdateController.cancelSleepTimerLiveUpdate(context)
                            },
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        HyperOsToggleRow(
                            icon = MaterialSymbolIcon("download", filled = liveOfflineDownload),
                            title = "Offline Download Progress",
                            subtitle = "Show progress percentage and a Stop button while saving covers and lyrics",
                            checked = liveOfflineDownload,
                            onCheckedChange = { enabled ->
                                performInfinityHaptic(view, InfinityHapticKind.TICK)
                                appSettings.setLiveUpdateOfflineDownloadEnabled(enabled)
                                if (!enabled) OxytocinLiveUpdateController.cancelOfflineDownloadLiveUpdate(context)
                            },
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        HyperOsToggleRow(
                            icon = MaterialSymbolIcon("dynamic_feed", filled = hyperOsFocus),
                            title = "HyperOS Focus Bridge",
                            subtitle = "Also attach miui.focus metadata for older HyperOS builds",
                            checked = hyperOsFocus,
                            onCheckedChange = { enabled ->
                                performInfinityHaptic(view, InfinityHapticKind.TICK)
                                appSettings.setHyperOsFocusLyricsEnabled(enabled)
                            },
                        )
                    }
                }

                item {
                    InfinitySectionCard(
                        title = "Display & Feel",
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        HyperOsToggleRow(
                            icon = MaterialSymbolIcon("speed", filled = highRefreshHint),
                            title = "120Hz Smooth Display Hint",
                            subtitle = "Request highest supported display refresh rate for physics springs",
                            checked = highRefreshHint,
                            onCheckedChange = { enabled ->
                                performInfinityHaptic(view, InfinityHapticKind.TICK)
                                appSettings.setHighRefreshRateHint(enabled)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HyperOsToggleRow(
    icon: MaterialSymbolIcon,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val palette = InfinityTokens.palette()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(InfinityTokens.RadiusInner))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        InfinityIconBadge(
            icon = icon,
            size = 36.dp,
            iconSize = 18.dp,
            tint = if (checked) palette.accent else palette.foreground,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = palette.foreground,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedForeground,
            )
        }
        InfinitySwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
