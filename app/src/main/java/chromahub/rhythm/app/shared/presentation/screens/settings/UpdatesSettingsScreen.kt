/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.screens.settings

import android.content.Intent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import chromahub.rhythm.app.R
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.shared.presentation.components.common.CollapsibleHeaderScreen
import chromahub.rhythm.app.ui.LocalMiniPlayerPadding
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.infrastructure.audio.rememberBpmGlowPulse
import chromahub.rhythm.app.shared.presentation.infinity.InfinityAmbientHeaderGlow
import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonSize
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinCatEmptyBadge
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinCatMood
import chromahub.rhythm.app.shared.presentation.infinity.rememberLivingAmbientPalette
import chromahub.rhythm.app.shared.presentation.viewmodel.rememberMusicViewModel
import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonTone
import chromahub.rhythm.app.shared.presentation.infinity.InfinityHapticKind
import chromahub.rhythm.app.shared.presentation.infinity.InfinityIconBadge
import chromahub.rhythm.app.shared.presentation.infinity.InfinityMotion
import chromahub.rhythm.app.shared.presentation.infinity.InfinityPillButton
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySectionCard
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurface
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurfaceVariant
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySwitch
import chromahub.rhythm.app.shared.presentation.infinity.InfinityTokens
import chromahub.rhythm.app.shared.presentation.infinity.performInfinityHaptic
import chromahub.rhythm.app.shared.presentation.viewmodel.AppUpdaterViewModel
import chromahub.rhythm.app.shared.presentation.viewmodel.rememberAppUpdaterViewModel
import java.util.Locale

private const val REPO_RELEASES_URL = "https://github.com/POKO-dev/Oxytocin/releases"

/**
 * HyperOS-inspired Software Update screen wired strictly to
 * `POKO-dev/Oxytocin` GitHub Releases.
 */
@Composable
fun UpdatesSettingsScreen(onBackClick: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val palette = InfinityTokens.palette()
    val appSettings = remember(context) { AppSettings.getInstance(context) }
    val updaterViewModel: AppUpdaterViewModel = rememberAppUpdaterViewModel()
    val musicViewModel = rememberMusicViewModel()
    val currentSong by musicViewModel.currentSong.collectAsState()
    val isPlaying by musicViewModel.isPlaying.collectAsState()
    val bpmPulse by rememberBpmGlowPulse(isPlaying = isPlaying)
    val trackAmbient = rememberLivingAmbientPalette(currentSong?.artworkUri)

    val currentVersion by updaterViewModel.currentVersion.collectAsState()
    val latestVersion by updaterViewModel.latestVersion.collectAsState()
    val isChecking by updaterViewModel.isCheckingForUpdates.collectAsState()
    val updateAvailable by updaterViewModel.updateAvailable.collectAsState()
    val isDownloading by updaterViewModel.isDownloading.collectAsState()
    val downloadProgress by updaterViewModel.downloadProgress.collectAsState()
    val downloadedFile by updaterViewModel.downloadedFile.collectAsState()
    val downloadState by updaterViewModel.downloadState.collectAsState()
    val errorMessage by updaterViewModel.error.collectAsState()
    val autoCheck by appSettings.autoCheckForUpdates.collectAsState()
    val updateChannel by appSettings.updateChannel.collectAsState()

    val includeBeta = updateChannel.equals("beta", ignoreCase = true)

    LaunchedEffect(Unit) {
        if (latestVersion == null && !isChecking) {
            updaterViewModel.checkForUpdates(force = true)
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "updater_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "updater_pulse_scale",
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "updater_pulse_alpha",
    )

    val animatedProgress by animateFloatAsState(
        targetValue = (downloadProgress / 100f).coerceIn(0f, 1f),
        animationSpec = InfinityMotion.tactileSpring(),
        label = "updater_dl_progress",
    )

    val statusText = when {
        isDownloading -> "Downloading update..."
        downloadedFile != null -> "Ready to install"
        isChecking -> "Checking for updates..."
        !errorMessage.isNullOrBlank() -> "Check failed"
        updateAvailable && latestVersion != null -> latestVersion?.let { "Update available: ${it.versionName}" } ?: "Update available"
        else -> "Up to date"
    }

    val statusTint = when {
        isDownloading || updateAvailable || downloadedFile != null -> palette.accent
        !errorMessage.isNullOrBlank() -> palette.danger
        else -> palette.foreground.copy(alpha = 0.85f)
    }

    fun openReleases() {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, REPO_RELEASES_URL.toUri()).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(palette.background)) {
        InfinityAmbientHeaderGlow(
            modifier = Modifier.fillMaxWidth(),
            leftColor = if (currentSong?.artworkUri != null) trackAmbient.seamLeft else null,
            rightColor = if (currentSong?.artworkUri != null) trackAmbient.accent else null,
            depth = 320.dp,
            pulse = { if (updateAvailable || isChecking) (bpmPulse * 0.85f + 0.15f).coerceIn(0f, 1f) else bpmPulse },
        )

        CollapsibleHeaderScreen(
            title = "Software Update",
            containerColor = Color.Transparent,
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
                // Hero Smoked-Glass Version Card (HyperOS-inspired)
                item {
                    InfinitySurface(
                        variant = InfinitySurfaceVariant.CARD,
                        shape = RoundedCornerShape(24.dp),
                        strongBorder = false,
                        borderWidth = 0.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            palette.accent.copy(alpha = if (updateAvailable) 0.14f else 0.06f),
                                            Color.Transparent,
                                        )
                                    )
                                )
                                .padding(horizontal = 22.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            val catsEnabled by appSettings.cuteCatsEnabled.collectAsState()
                            val isUpToDate = !isChecking && !updateAvailable && downloadedFile == null && !isDownloading && errorMessage.isNullOrBlank()
                            if (isUpToDate && catsEnabled) {
                                OxytocinCatEmptyBadge(
                                    message = "",
                                    mood = OxytocinCatMood.SPARKLE,
                                    size = 96.dp,
                                )
                            } else {
                            Box(
                                modifier = Modifier.size(116.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isChecking || updateAvailable) {
                                    Box(
                                        modifier = Modifier
                                            .size(96.dp)
                                            .graphicsLayer {
                                                scaleX = if (isChecking) pulseScale else 1.1f
                                                scaleY = if (isChecking) pulseScale else 1.1f
                                                alpha = if (isChecking) pulseAlpha else 0.20f
                                            }
                                            .clip(CircleShape)
                                            .background(palette.accent),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(82.dp)
                                        .clip(RoundedCornerShape(InfinityTokens.RadiusCard))
                                        .background(Color.White),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.ic_launcher_foreground),
                                        contentDescription = "Oxytocin",
                                        modifier = Modifier.size(72.dp),
                                    )
                                }
                            }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Text(
                                text = "Oxytocin",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.foreground,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Version ${currentVersion.versionName}",
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = palette.foreground.copy(alpha = 0.85f),
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Build ${currentVersion.versionCode}  ${currentVersion.releaseDate}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = palette.mutedForeground,
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // Borderless Frosted Status Pill
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(statusTint.copy(alpha = 0.14f), CircleShape)
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = statusTint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            if (!errorMessage.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.danger.copy(alpha = 0.9f),
                                    textAlign = TextAlign.Center,
                                )
                            }

                            if (isDownloading) {
                                Spacer(modifier = Modifier.height(18.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                        .background(palette.foreground.copy(alpha = 0.12f)),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(animatedProgress)
                                            .fillMaxHeight()
                                            .clip(CircleShape)
                                            .background(palette.accent),
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    val ds = downloadState
                                    val bytesLabel = if (ds != null && ds.totalBytes > 0L) {
                                        "${updaterViewModel.getReadableFileSize(ds.downloadedBytes)} / ${updaterViewModel.getReadableFileSize(ds.totalBytes)}"
                                    } else {
                                        "Downloading APK..."
                                    }
                                    Text(
                                        text = bytesLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = palette.mutedForeground,
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.0f%%", downloadProgress),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = palette.accent,
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            when {
                                isDownloading -> {
                                    InfinityPillButton(
                                        onClick = {
                                            performInfinityHaptic(view, InfinityHapticKind.TICK)
                                            updaterViewModel.cancelDownload()
                                        },
                                        tone = InfinityButtonTone.DANGER,
                                        size = InfinityButtonSize.LG,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = "Cancel Download",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                                downloadedFile != null -> {
                                    InfinityPillButton(
                                        onClick = {
                                            performInfinityHaptic(view, InfinityHapticKind.CONFIRM)
                                            updaterViewModel.installDownloadedApk()
                                        },
                                        tone = InfinityButtonTone.ACCENT,
                                        size = InfinityButtonSize.LG,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Icon(
                                            imageVector = MaterialSymbolIcon("install_mobile", filled = true),
                                            contentDescription = null,
                                            tint = palette.onPrimary,
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Install Update",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.onPrimary,
                                        )
                                    }
                                }
                                updateAvailable && latestVersion != null -> {
                                    InfinityPillButton(
                                        onClick = {
                                            performInfinityHaptic(view, InfinityHapticKind.CONFIRM)
                                            updaterViewModel.downloadUpdate()
                                        },
                                        tone = InfinityButtonTone.ACCENT,
                                        size = InfinityButtonSize.LG,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Icon(
                                            imageVector = MaterialSymbolIcon("system_update", filled = true),
                                            contentDescription = null,
                                            tint = palette.onPrimary,
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Download & Install",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.onPrimary,
                                        )
                                    }
                                }
                                else -> {
                                    InfinityPillButton(
                                        onClick = {
                                            performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                                            updaterViewModel.clearError()
                                            updaterViewModel.checkForUpdates(force = true)
                                        },
                                        enabled = !isChecking,
                                        tone = InfinityButtonTone.ACCENT,
                                        size = InfinityButtonSize.LG,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Icon(
                                            imageVector = MaterialSymbolIcon("refresh", filled = true),
                                            contentDescription = null,
                                            tint = palette.onPrimary,
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (isChecking) "Checking..." else "Check for Updates",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.onPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // What's New Card
                item {
                    val release = latestVersion
                    val notes = release?.whatsNew?.takeIf { it.isNotEmpty() }
                        ?: listOf(
                            "Obsidian Infinity UI design system with Rebound spring segments",
                            "Progressive depth-of-field blur on synced and word-by-word lyrics",
                            "Native stereo Freeverb slowed + reverb DSP and lo-fi filter",
                            "Offline Dynamic Covers, High-Res Artwork, Lyrics & Metadata downloads",
                        )
                    InfinitySectionCard(
                        title = if (release != null && updateAvailable) "What's New in ${release.versionName}" else "Release Highlights",
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            notes.forEach { line ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 7.dp)
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(palette.accent),
                                    )
                                    Text(
                                        text = line,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.foreground.copy(alpha = 0.9f),
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            InfinityPillButton(
                                onClick = {
                                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                                    openReleases()
                                },
                                tone = InfinityButtonTone.SURFACE,
                                size = InfinityButtonSize.SM,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "View Release on GitHub",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.foreground,
                                )
                            }
                        }
                    }
                }

                // Update Preferences Card
                item {
                    InfinitySectionCard(
                        title = "Update Preferences",
                        contentPadding = PaddingValues(16.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(InfinityTokens.RadiusInner))
                                .clickable {
                                    appSettings.setAutoCheckForUpdates(!autoCheck)
                                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            InfinityIconBadge(
                                icon = MaterialSymbolIcon("autorenew", filled = autoCheck),
                                size = 34.dp,
                                iconSize = 18.dp,
                                tint = if (autoCheck) palette.accent else palette.foreground,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Auto-Check on Launch",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.foreground,
                                )
                                Text(
                                    text = "Silently look for new Oxytocin builds",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.mutedForeground,
                                )
                            }
                            InfinitySwitch(
                                checked = autoCheck,
                                onCheckedChange = { appSettings.setAutoCheckForUpdates(it) },
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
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
                                    appSettings.setUpdateChannel(if (includeBeta) "stable" else "beta")
                                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            InfinityIconBadge(
                                icon = MaterialSymbolIcon("science", filled = includeBeta),
                                size = 34.dp,
                                iconSize = 18.dp,
                                tint = if (includeBeta) palette.accent else palette.foreground,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Include Pre-Releases (Beta)",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.foreground,
                                )
                                Text(
                                    text = "Receive early builds before stable release",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.mutedForeground,
                                )
                            }
                            InfinitySwitch(
                                checked = includeBeta,
                                onCheckedChange = { on ->
                                    appSettings.setUpdateChannel(if (on) "beta" else "stable")
                                },
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = "Updates are delivered directly from github.com/POKO-dev/Oxytocin",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.sp,
                        color = palette.mutedForeground,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}
