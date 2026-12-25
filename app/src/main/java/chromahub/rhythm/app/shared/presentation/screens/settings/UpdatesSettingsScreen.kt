/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.screens.settings

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.core.text.HtmlCompat
import chromahub.rhythm.app.R
import chromahub.rhythm.app.infrastructure.audio.rememberBpmGlowPulse
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.shared.presentation.components.common.CollapsibleHeaderScreen
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.infinity.InfinityAmbientHeaderGlow
import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonSize
import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonTone
import chromahub.rhythm.app.shared.presentation.infinity.InfinityHapticKind
import chromahub.rhythm.app.shared.presentation.infinity.InfinityMotion
import chromahub.rhythm.app.shared.presentation.infinity.InfinityPillButton
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurface
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurfaceVariant
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySwitch
import chromahub.rhythm.app.shared.presentation.infinity.InfinityTokens
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinBlurAnimatedText
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinCatEmptyBadge
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinCatMood
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinPullToRefreshIndicator
import chromahub.rhythm.app.shared.presentation.infinity.infinityPress
import chromahub.rhythm.app.shared.presentation.infinity.performInfinityHaptic
import chromahub.rhythm.app.shared.presentation.infinity.rememberLivingAmbientPalette
import chromahub.rhythm.app.shared.presentation.viewmodel.AppUpdaterViewModel
import chromahub.rhythm.app.shared.presentation.viewmodel.rememberAppUpdaterViewModel
import chromahub.rhythm.app.shared.presentation.viewmodel.rememberMusicViewModel
import chromahub.rhythm.app.ui.LocalMiniPlayerPadding
import java.util.Locale

private const val REPO_RELEASES_URL = "https://github.com/POKO-dev/Oxytocin/releases"

internal data class OxytocinChangelogEntry(
    val title: String,
    val detail: String,
    val iconName: String,
)

/**
 * Parses release notes into structured highlight cards so updates never look like plain text dumps.
 */
internal fun parseOxytocinChangelog(rawLines: List<String>): List<OxytocinChangelogEntry> {
    val cleaned = rawLines
        .map { raw ->
            HtmlCompat.fromHtml(raw, HtmlCompat.FROM_HTML_MODE_COMPACT).toString().trim()
                .removePrefix("•")
                .removePrefix("-")
                .removePrefix("*")
                .trim()
        }
        .filter { it.isNotBlank() }

    return cleaned.map { line ->
        val splitIdx = line.indexOf(':')
        val (title, detail) = if (splitIdx in 3..58) {
            line.substring(0, splitIdx).replace("**", "").trim() to
                line.substring(splitIdx + 1).replace("**", "").trim()
        } else {
            val clean = line.replace("**", "")
            val words = clean.split(' ')
            if (words.size > 7) {
                words.take(4).joinToString(" ") to clean
            } else {
                clean to ""
            }
        }
        val lower = "$title $detail".lowercase(Locale.ROOT)
        val icon = when {
            lower.contains("3d") || lower.contains("stage") || lower.contains("spatial") || lower.contains("drum") || lower.contains("piano") -> "spatial_audio"
            lower.contains("lyric") -> "lyrics"
            lower.contains("cat") -> "pets"
            lower.contains("glow") || lower.contains("blur") || lower.contains("ambient") -> "blur_on"
            lower.contains("icon") || lower.contains("design") || lower.contains("border") || lower.contains("theme") -> "palette"
            lower.contains("setting") -> "settings"
            lower.contains("home") -> "home"
            lower.contains("library") -> "library_music"
            lower.contains("update") || lower.contains("install") || lower.contains("download") -> "system_update"
            lower.contains("fix") || lower.contains("bug") || lower.contains("crash") -> "check_circle"
            else -> "auto_awesome"
        }
        OxytocinChangelogEntry(title = title, detail = detail, iconName = icon)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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
    val cuteCatsEnabled by appSettings.cuteCatsEnabled.collectAsState()

    val includeBeta = updateChannel.equals("beta", ignoreCase = true)
    var showBuildNumber by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (latestVersion == null && !isChecking) {
            updaterViewModel.checkForUpdates(force = true)
        }
    }

    val ringTransition = rememberInfiniteTransition(label = "oxytocin_updater_rings")
    val ringPhase by ringTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "oxytocin_updater_ring_phase",
    )

    val animatedProgress by animateFloatAsState(
        targetValue = (downloadProgress / 100f).coerceIn(0f, 1f),
        animationSpec = InfinityMotion.tactileSpring(),
        label = "updater_dl_progress",
    )

    val quietStatus = when {
        isDownloading -> "Downloading update · ${downloadProgress.toInt()}%"
        downloadedFile != null -> "Ready to install — tap below to update"
        isChecking -> "Checking for updates…"
        !errorMessage.isNullOrBlank() -> "Couldn't reach the server — tap the cat to try again"
        updateAvailable && latestVersion != null -> "Oxytocin ${latestVersion?.versionName.orEmpty()} is available"
        else -> "You're up to date · Tap the cat to check again"
    }

    val hasActionableUpdate = isDownloading || downloadedFile != null || (updateAvailable && latestVersion != null)
    val isUpToDate = !isChecking && !hasActionableUpdate && errorMessage.isNullOrBlank()

    val changelogEntries = remember(latestVersion?.whatsNew) {
        val source = latestVersion?.whatsNew?.takeIf { it.isNotEmpty() } ?: listOf(
            "3D Studio Stage: Live Drums, 3-octave Live Piano, and 14 FFT/HPSS instrument detectors",
            "Unified Custom Icons: Softly-rounded icons across every screen with zero sharp relics",
            "Flagship Updater: Clean pull-to-check updates with tap-to-swap version and build readout",
            "Animated Text Transitions: Silky blur-fade typography across player, headers, and updates",
        )
        parseOxytocinChangelog(source)
    }

    fun triggerCheck() {
        if (!isChecking && !isDownloading) {
            performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
            updaterViewModel.clearError()
            updaterViewModel.checkForUpdates(force = true)
        }
    }

    fun openReleases() {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, REPO_RELEASES_URL.toUri()).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    val pullState = rememberPullToRefreshState()

    Box(modifier = Modifier.fillMaxSize().background(palette.background)) {
        InfinityAmbientHeaderGlow(
            modifier = Modifier.fillMaxWidth(),
            leftColor = if (currentSong?.artworkUri != null) trackAmbient.seamLeft else null,
            rightColor = if (currentSong?.artworkUri != null) trackAmbient.accent else null,
            depth = 340.dp,
            pulse = { if (hasActionableUpdate || isChecking) (bpmPulse * 0.72f + 0.28f).coerceIn(0f, 1f) else bpmPulse },
        )

        CollapsibleHeaderScreen(
            title = "Software Update",
            containerColor = Color.Transparent,
            showBackButton = true,
            onBackClick = onBackClick,
        ) { modifier ->
            PullToRefreshBox(
                isRefreshing = isChecking,
                onRefresh = { triggerCheck() },
                state = pullState,
                modifier = modifier.fillMaxSize(),
                indicator = {
                    OxytocinPullToRefreshIndicator(
                        isRefreshing = isChecking,
                        state = pullState,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                },
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    contentPadding = PaddingValues(
                        top = 14.dp,
                        bottom = 36.dp + LocalMiniPlayerPadding.current.calculateBottomPadding(),
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Chinese-flagship open hero (NO box, NO eyebrow pill, NO date, NO Check button!)
                    item(key = "updater_hero") {
                        val emblemSrc = remember { MutableInteractionSource() }
                        val verSrc = remember { MutableInteractionSource() }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp, bottom = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(164.dp)
                                    .infinityPress(emblemSrc, pressedScale = 0.92f)
                                    .clickable(
                                        interactionSource = emblemSrc,
                                        indication = null,
                                    ) { triggerCheck() },
                                contentAlignment = Alignment.Center,
                            ) {
                                // Expanding luminous concentric ripple rings
                                val showPulse = isChecking || hasActionableUpdate || isPlaying
                                if (showPulse) {
                                    Box(
                                        modifier = Modifier
                                            .size(106.dp)
                                            .graphicsLayer {
                                                val s = if (isChecking) 1f + ringPhase * 0.56f else 1f + bpmPulse * 0.34f
                                                scaleX = s
                                                scaleY = s
                                                alpha = if (isChecking) (1f - ringPhase) * 0.42f else (0.10f + bpmPulse * 0.28f)
                                            }
                                            .clip(CircleShape)
                                            .background(
                                                Brush.radialGradient(
                                                    listOf(palette.accent.copy(alpha = 0.8f), Color.Transparent),
                                                ),
                                            ),
                                    )
                                }

                                val updateCatMood = when {
                                    isDownloading -> OxytocinCatMood.VIBE
                                    isChecking -> OxytocinCatMood.DETECTIVE
                                    !errorMessage.isNullOrBlank() -> OxytocinCatMood.COZY
                                    hasActionableUpdate -> OxytocinCatMood.BOX
                                    else -> OxytocinCatMood.SPARKLE
                                }
                                androidx.compose.animation.AnimatedContent(
                                    targetState = updateCatMood,
                                    transitionSpec = {
                                        (fadeIn(InfinityMotion.fastTween()) +
                                            androidx.compose.animation.scaleIn(initialScale = 0.86f, animationSpec = InfinityMotion.tactileSpring())) togetherWith
                                            fadeOut(InfinityMotion.fastTween())
                                    },
                                    label = "updater_cat_mood",
                                ) { mood ->
                                    OxytocinCatEmptyBadge(
                                        message = "",
                                        mood = mood,
                                        size = 122.dp,
                                        alwaysShow = true,
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = "Oxytocin",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.7).sp,
                                ),
                                color = palette.foreground,
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            // Tap Version <-> Build swap with animated text blur (ZERO release date!)
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(
                                        interactionSource = verSrc,
                                        indication = null,
                                    ) {
                                        showBuildNumber = !showBuildNumber
                                        performInfinityHaptic(view, InfinityHapticKind.TICK)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                OxytocinBlurAnimatedText(
                                    text = if (showBuildNumber) {
                                        "Build ${currentVersion.versionCode}"
                                    } else {
                                        "Version ${currentVersion.versionName}"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = palette.foreground.copy(alpha = 0.78f),
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Calm plain status caption (zero pill/eyebrow container!)
                            OxytocinBlurAnimatedText(
                                text = quietStatus,
                                style = MaterialTheme.typography.bodySmall,
                                color = when {
                                    !errorMessage.isNullOrBlank() -> palette.danger.copy(alpha = 0.90f)
                                    hasActionableUpdate -> palette.accent
                                    else -> palette.mutedForeground
                                },
                                maxLines = 2,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp),
                            )

                            // Live download progress bar + cancel dock (only when active/available)
                            AnimatedVisibility(
                                visible = hasActionableUpdate,
                                enter = expandVertically(InfinityMotion.tactileSpring()) + fadeIn(),
                                exit = shrinkVertically() + fadeOut(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 20.dp),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    if (isDownloading) {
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
                                        val ds = downloadState
                                        if (ds != null && ds.totalBytes > 0L) {
                                            Text(
                                                text = "${updaterViewModel.getReadableFileSize(ds.downloadedBytes)} / ${updaterViewModel.getReadableFileSize(ds.totalBytes)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                color = palette.mutedForeground,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                    }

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
                                                Text("Cancel Download", fontWeight = FontWeight.SemiBold)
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
                                                    modifier = Modifier.size(19.dp),
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("Install Update", fontWeight = FontWeight.SemiBold, color = palette.onPrimary)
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
                                                    imageVector = MaterialSymbolIcon("download", filled = true),
                                                    contentDescription = null,
                                                    tint = palette.onPrimary,
                                                    modifier = Modifier.size(19.dp),
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("Download Update", fontWeight = FontWeight.SemiBold, color = palette.onPrimary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Structured Premium Changelog Cards
                    item(key = "changelog_header") {
                        Text(
                            text = if (updateAvailable && latestVersion != null) {
                                "What's new in ${latestVersion?.versionName.orEmpty()}"
                            } else {
                                "Release highlights"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.2).sp,
                            ),
                            color = palette.foreground,
                            modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                        )
                    }

                    items(
                        items = changelogEntries,
                        key = { "${it.title}_${it.iconName}" },
                    ) { entry ->
                        ChangelogHighlightCard(entry = entry)
                    }

                    // Quiet Update Preferences
                    item(key = "updater_prefs") {
                        InfinitySurface(
                            variant = InfinitySurfaceVariant.CARD,
                            shape = RoundedCornerShape(24.dp),
                            borderWidth = 0.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            appSettings.setAutoCheckForUpdates(!autoCheck)
                                            performInfinityHaptic(view, InfinityHapticKind.TICK)
                                        }
                                        .padding(horizontal = 18.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(palette.foreground.copy(alpha = 0.08f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = MaterialSymbolIcon("autorenew", filled = autoCheck),
                                            contentDescription = null,
                                            tint = if (autoCheck) palette.accent else palette.foreground,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Auto-check on launch",
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                            color = palette.foreground,
                                        )
                                        Text(
                                            text = "Silently look for new releases",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.mutedForeground,
                                        )
                                    }
                                    InfinitySwitch(
                                        checked = autoCheck,
                                        onCheckedChange = { appSettings.setAutoCheckForUpdates(it) },
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 66.dp, end = 18.dp)
                                        .height(0.5.dp)
                                        .background(palette.dividerHairline),
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            appSettings.setUpdateChannel(if (includeBeta) "stable" else "beta")
                                            performInfinityHaptic(view, InfinityHapticKind.TICK)
                                        }
                                        .padding(horizontal = 18.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(palette.foreground.copy(alpha = 0.08f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = MaterialSymbolIcon("science", filled = includeBeta),
                                            contentDescription = null,
                                            tint = if (includeBeta) palette.accent else palette.foreground,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Include beta builds",
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                            color = palette.foreground,
                                        )
                                        Text(
                                            text = "Receive early pre-releases",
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
                    }

                    item(key = "updater_github_link") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "View all releases on GitHub",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.mutedForeground,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        performInfinityHaptic(view, InfinityHapticKind.TICK)
                                        openReleases()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ChangelogHighlightCard(
    entry: OxytocinChangelogEntry,
    modifier: Modifier = Modifier,
) {
    val palette = InfinityTokens.palette()
    InfinitySurface(
        variant = InfinitySurfaceVariant.CARD,
        shape = RoundedCornerShape(22.dp),
        borderWidth = 0.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(palette.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MaterialSymbolIcon(entry.iconName, filled = true),
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(19.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.15).sp,
                    ),
                    color = palette.foreground,
                )
                if (entry.detail.isNotBlank()) {
                    Text(
                        text = entry.detail,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp,
                        ),
                        color = palette.mutedForeground,
                    )
                }
            }
        }
    }
}
