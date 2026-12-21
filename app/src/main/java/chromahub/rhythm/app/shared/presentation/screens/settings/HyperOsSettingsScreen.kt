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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.shared.presentation.components.common.CollapsibleHeaderScreen
import chromahub.rhythm.app.shared.presentation.ui.LocalMiniPlayerPadding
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

/**
 * Pure Infinity UI Settings screen for HyperOS / Xiaomi system enhancements
 * (Super Island focus lyrics, keep-alive after swiping away, Autostart shortcut,
 * and 120Hz display refresh preference) with safe fallbacks on all Android devices.
 */
@Composable
fun HyperOsSettingsScreen(onBackClick: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val palette = InfinityTokens.palette()
    val appSettings = remember(context) { AppSettings.getInstance(context) }

    val stopOnClose by appSettings.stopPlaybackOnAppClose.collectAsState()
    val statusBarTicker by appSettings.uiPrefs.statusBarTickerEnabled.collectAsState()
    val hyperOsFocus by appSettings.hyperOsFocusLyricsEnabled.collectAsState()
    val highRefreshHint by appSettings.highRefreshRateHint.collectAsState()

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
            peakAlpha = 0.20f,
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
                        title = "Super Island & Live Lyrics",
                        subtitle = "Opt-in bridges for Xiaomi HyperOS, Flyme and Android 16+",
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        HyperOsToggleRow(
                            icon = MaterialSymbolIcon("subtitles", filled = statusBarTicker),
                            title = "Status-Bar Lyric Ticker",
                            subtitle = "Broadcast current lyric line via status-bar ticker flags",
                            checked = statusBarTicker,
                            onCheckedChange = { enabled ->
                                performInfinityHaptic(view, InfinityHapticKind.TICK)
                                appSettings.uiPrefs.setStatusBarTickerEnabled(enabled)
                            },
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(0.75.dp)
                                .background(palette.borderSubtle),
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        HyperOsToggleRow(
                            icon = MaterialSymbolIcon("dynamic_feed", filled = hyperOsFocus),
                            title = "HyperOS Focus Lyrics",
                            subtitle = "Attach opt-in miui.focus.param extras for Super Island",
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
