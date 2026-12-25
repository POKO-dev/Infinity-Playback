/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.screens.settings

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import chromahub.rhythm.app.infrastructure.offline.OfflineCategory
import chromahub.rhythm.app.infrastructure.offline.OfflineMediaDownloadManager
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.shared.presentation.components.common.CollapsibleHeaderScreen
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.infinity.InfinityAmbientHeaderGlow
import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonSize
import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonTone
import chromahub.rhythm.app.shared.presentation.infinity.InfinityHapticKind
import chromahub.rhythm.app.shared.presentation.infinity.InfinityIconBadge
import chromahub.rhythm.app.shared.presentation.infinity.InfinityMotion
import chromahub.rhythm.app.shared.presentation.infinity.InfinityPillButton
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySectionCard
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySwitch
import chromahub.rhythm.app.shared.presentation.infinity.InfinityTokens
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinCatEmptyBadge
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinCatMood
import chromahub.rhythm.app.shared.presentation.infinity.performInfinityHaptic
import chromahub.rhythm.app.ui.LocalMiniPlayerPadding
import java.util.Locale

private fun formatStorageSize(bytes: Long): String = when {
    bytes >= 1024L * 1024L * 1024L -> String.format(Locale.US, "%.2f GB", bytes / (1024f * 1024f * 1024f))
    bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f))
    bytes >= 1024L -> String.format(Locale.US, "%.0f KB", bytes / 1024f)
    else -> "0 KB"
}

/**
 * Pure Infinity UI Settings tab for caching Dynamic Covers, High-Res Artwork,
 * Word-Synced Lyrics, and Track Metadata individually or all at once for offline use.
 */
@Composable
fun OfflineDownloadsSettingsScreen(onBackClick: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val palette = InfinityTokens.palette()
    val appSettings = remember(context) { AppSettings.getInstance(context) }
    val manager = remember(context) { OfflineMediaDownloadManager.getInstance(context) }
    val state by manager.state.collectAsState()
    val wifiOnly by appSettings.offlineDownloadsWifiOnly.collectAsState()

    LaunchedEffect(Unit) { manager.refreshStats() }

    val progressFraction by animateFloatAsState(
        targetValue = if (state.totalCount > 0) {
            (state.completedCount.toFloat() / state.totalCount.toFloat()).coerceIn(0f, 1f)
        } else 0f,
        animationSpec = InfinityMotion.tactileSpring(),
        label = "offline_progress",
    )

    Box(modifier = Modifier.fillMaxSize().background(palette.background)) {
        InfinityAmbientHeaderGlow(
            modifier = Modifier.fillMaxWidth(),
            depth = 220.dp,
            peakAlpha = 0.22f,
        )

        CollapsibleHeaderScreen(
            title = "Offline & Downloads",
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
                // Hero Master Download All Card
                item {
                    InfinitySectionCard(contentPadding = PaddingValues(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            InfinityIconBadge(
                                icon = MaterialSymbolIcon("cloud_download", filled = true),
                                size = 44.dp,
                                iconSize = 22.dp,
                                tint = palette.accent,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Complete Offline Library",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.foreground,
                                )
                                Text(
                                    text = "${formatStorageSize(state.totalBytes)} cached across ${state.totalLibrarySongs} songs",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.mutedForeground,
                                )
                            }
                        }

                        val catsEnabled by appSettings.cuteCatsEnabled.collectAsState()
                        if (!state.isRunning && catsEnabled) {
                            Spacer(modifier = Modifier.height(10.dp))
                            OxytocinCatEmptyBadge(
                                message = if (state.downloadedCovers > 0) "All cozy & saved offline" else "Ready when you are",
                                mood = OxytocinCatMood.COZY,
                                size = 82.dp,
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                            )
                        }

                        if (state.isRunning || state.statusMessage.isNotBlank()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            if (state.isRunning) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(palette.foreground.copy(alpha = 0.12f)),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(progressFraction)
                                            .fillMaxHeight()
                                            .clip(CircleShape)
                                            .background(palette.accent),
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = state.statusMessage.ifBlank { state.activeCategory?.displayName.orEmpty() },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (state.isRunning && state.totalCount > 0) {
                                    Text(
                                        text = "${state.completedCount}/${state.totalCount}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                        color = palette.mutedForeground,
                                    )
                                }
                            }
                            if (state.currentTrackLabel.isNotBlank()) {
                                Text(
                                    text = state.currentTrackLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.mutedForeground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        if (state.totalAlbums > 0 || state.downloadedCovers > 0 || state.skippedCovers > 0) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(
                                    "Scanned" to "${state.scannedAlbums}/${state.totalAlbums.coerceAtLeast(state.scannedAlbums)}",
                                    "Saved" to "${state.downloadedCovers}",
                                    "Unavailable" to "${state.skippedCovers}",
                                ).forEach { (label, value) ->
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(palette.fillControl, RoundedCornerShape(14.dp))
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = value,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFeatureSettings = "tnum",
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = palette.foreground,
                                        )
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.mutedForeground,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (state.isRunning) {
                                InfinityPillButton(
                                    onClick = {
                                        performInfinityHaptic(view, InfinityHapticKind.TICK)
                                        manager.togglePause()
                                    },
                                    tone = InfinityButtonTone.SURFACE,
                                    size = InfinityButtonSize.MD,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = if (state.isPaused) "Resume" else "Pause",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.foreground,
                                    )
                                }
                                InfinityPillButton(
                                    onClick = {
                                        performInfinityHaptic(view, InfinityHapticKind.CONFIRM)
                                        manager.cancel()
                                    },
                                    tone = InfinityButtonTone.DANGER,
                                    size = InfinityButtonSize.MD,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = "Cancel",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            } else {
                                InfinityPillButton(
                                    onClick = {
                                        performInfinityHaptic(view, InfinityHapticKind.CONFIRM)
                                        manager.start(OfflineCategory.ALL)
                                    },
                                    tone = InfinityButtonTone.ACCENT,
                                    size = InfinityButtonSize.MD,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(
                                        imageVector = MaterialSymbolIcon("download_for_offline", filled = true),
                                        contentDescription = null,
                                        tint = palette.onPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Download All for Offline",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.onPrimary,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(0.75.dp)
                                .background(palette.borderSubtle),
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(InfinityTokens.RadiusInner))
                                .clickable {
                                    appSettings.setOfflineDownloadsWifiOnly(!wifiOnly)
                                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            InfinityIconBadge(
                                icon = MaterialSymbolIcon("wifi", filled = wifiOnly),
                                size = 34.dp,
                                iconSize = 18.dp,
                                tint = if (wifiOnly) palette.accent else palette.foreground,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Wi-Fi Only",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.foreground,
                                )
                                Text(
                                    text = "Save mobile data while caching covers and lyrics",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.mutedForeground,
                                )
                            }
                            InfinitySwitch(
                                checked = wifiOnly,
                                onCheckedChange = { appSettings.setOfflineDownloadsWifiOnly(it) },
                            )
                        }
                    }
                }

                // Individual Category Cards
                item {
                    OfflineCategoryCard(
                        icon = MaterialSymbolIcon("motion_photos_on", filled = true),
                        title = "Dynamic Covers",
                        subtitle = "Scans your entire library and links looping covers to albums & tracks offline",
                        stats = if (state.totalAlbums > 0) {
                            "${state.canvasCount}/${state.totalAlbums} albums cached · ${formatStorageSize(state.canvasBytes)}"
                        } else {
                            "${state.canvasCount} cached · ${formatStorageSize(state.canvasBytes)}"
                        },
                        busy = state.isRunning,
                        active = state.activeCategory == OfflineCategory.DYNAMIC_COVERS,
                        onDownload = {
                            performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                            manager.start(OfflineCategory.DYNAMIC_COVERS)
                        },
                        onClear = {
                            performInfinityHaptic(view, InfinityHapticKind.TICK)
                            manager.clearCategory(OfflineCategory.DYNAMIC_COVERS)
                        },
                    )
                }

                item {
                    OfflineCategoryCard(
                        icon = MaterialSymbolIcon("image", filled = true),
                        title = "High-Res Artwork",
                        subtitle = "Pre-fetch crisp album and track artwork into local disk cache",
                        stats = "${state.artworkCount} covers  ${formatStorageSize(state.artworkBytes)}",
                        busy = state.isRunning,
                        active = state.activeCategory == OfflineCategory.ARTWORK,
                        onDownload = {
                            performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                            manager.start(OfflineCategory.ARTWORK)
                        },
                        onClear = {
                            performInfinityHaptic(view, InfinityHapticKind.TICK)
                            manager.clearCategory(OfflineCategory.ARTWORK)
                        },
                    )
                }

                item {
                    OfflineCategoryCard(
                        icon = MaterialSymbolIcon("lyrics", filled = true),
                        title = "Word-Synced Lyrics",
                        subtitle = "Save timed and word-by-word lyrics locally for offline playback",
                        stats = "${state.lyricsCount} songs  ${formatStorageSize(state.lyricsBytes)}",
                        busy = state.isRunning,
                        active = state.activeCategory == OfflineCategory.WORD_SYNCED_LYRICS,
                        onDownload = {
                            performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                            manager.start(OfflineCategory.WORD_SYNCED_LYRICS)
                        },
                        onClear = {
                            performInfinityHaptic(view, InfinityHapticKind.TICK)
                            manager.clearCategory(OfflineCategory.WORD_SYNCED_LYRICS)
                        },
                    )
                }

                item {
                    OfflineCategoryCard(
                        icon = MaterialSymbolIcon("database", filled = true),
                        title = "Track Metadata",
                        subtitle = "Extract codec, bitrate, sample rate and channel info offline",
                        stats = "${state.metadataReadyCount}/${state.totalLibrarySongs} tracks ready",
                        busy = state.isRunning,
                        active = state.activeCategory == OfflineCategory.METADATA,
                        onDownload = {
                            performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                            manager.start(OfflineCategory.METADATA)
                        },
                        onClear = null,
                    )
                }
            }
        }
    }
}

@Composable
private fun OfflineCategoryCard(
    icon: MaterialSymbolIcon,
    title: String,
    subtitle: String,
    stats: String,
    busy: Boolean,
    active: Boolean,
    onDownload: () -> Unit,
    onClear: (() -> Unit)?,
) {
    val palette = InfinityTokens.palette()
    InfinitySectionCard(contentPadding = PaddingValues(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            InfinityIconBadge(
                icon = icon,
                size = 40.dp,
                iconSize = 20.dp,
                tint = if (active) palette.accent else palette.foreground,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.foreground,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedForeground,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stats,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = if (active) palette.accent else palette.foreground.copy(alpha = 0.72f),
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            InfinityPillButton(
                onClick = onDownload,
                enabled = !busy,
                tone = if (active) InfinityButtonTone.ACCENT else InfinityButtonTone.SURFACE,
                size = InfinityButtonSize.SM,
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = if (active) "Downloading..." else "Download",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (active) palette.onPrimary else palette.foreground,
                )
            }

            if (onClear != null) {
                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(CircleShape)
                        .background(palette.foreground.copy(alpha = 0.08f), CircleShape)
                        .clickable(enabled = !busy, onClick = onClear)
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Clear",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = palette.mutedForeground,
                    )
                }
            }
        }
    }
}
