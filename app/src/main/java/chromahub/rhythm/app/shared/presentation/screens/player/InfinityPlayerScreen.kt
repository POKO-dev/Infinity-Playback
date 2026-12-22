/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.screens.player

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import chromahub.rhythm.app.R
import chromahub.rhythm.app.features.local.presentation.viewmodel.MusicViewModel
import chromahub.rhythm.app.infrastructure.service.MediaPlaybackService
import chromahub.rhythm.app.network.CanvasArtwork
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.shared.data.model.LyricsData
import chromahub.rhythm.app.shared.data.model.PlaybackLocation
import chromahub.rhythm.app.shared.data.model.Song
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.PlaybackQualityBottomSheet
import chromahub.rhythm.app.shared.presentation.components.common.AutoScrollingTextOnDemand
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.shared.presentation.components.lyrics.RhythmPlayerLyricsPanel
import chromahub.rhythm.app.shared.presentation.components.player.AmbientBackdrop
import chromahub.rhythm.app.shared.presentation.components.player.CanvasArtworkPlayer
import chromahub.rhythm.app.shared.presentation.components.player.PlayerArtworkColorPolicy
import chromahub.rhythm.app.shared.presentation.infinity.InfinityColors
import chromahub.rhythm.app.shared.presentation.infinity.InfinityHapticKind
import chromahub.rhythm.app.shared.presentation.infinity.InfinityIconBadge
import chromahub.rhythm.app.shared.presentation.infinity.InfinityMotion
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurface
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurfaceVariant
import chromahub.rhythm.app.shared.presentation.infinity.InfinityTokens
import chromahub.rhythm.app.shared.presentation.infinity.LocalInfinityHazeState
import chromahub.rhythm.app.shared.presentation.infinity.infinityPress
import chromahub.rhythm.app.shared.presentation.infinity.performInfinityHaptic
import chromahub.rhythm.app.shared.presentation.screens.settings.AudioRoutingDialog
import chromahub.rhythm.app.util.ImageUtils
import chromahub.rhythm.app.util.LyricsParser
import chromahub.rhythm.app.util.M3ImageUtils
import coil.compose.AsyncImage
import coil.request.ImageRequest
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Full-bleed Mochy + Infinity Rebound flagship player screen:
 * - Edge-to-edge fading artwork / Dynamic Cover canvas extending behind the status bar.
 * - Editorial inline title + micro quality badge + minimal `Heart` and `Expand` glass pills.
 * - Thick knob-less capsule progress bar that expands gracefully while scrubbing.
 * - Large iconic borderless white transport controls (zero 2012 circles or boxes).
 * - Bottom peeking frosted capsule showing the live lyric line (tap to open full-stage blurred lyrics).
 * - Frosted quick-actions sheet overlay for Lyrics, Speed & Space, Queue, Output, Shuffle, Repeat, EQ, Timer, Share, More.
 */
@SuppressLint("RestrictedApi")
@Composable
fun InfinityPlayerScreen(
    song: Song?,
    isPlaying: Boolean,
    isFavorite: Boolean,
    progress: () -> Float,
    currentTimeStr: String,
    totalTimeStr: String,
    queuePosition: Int,
    queueTotal: Int,
    isShuffleEnabled: Boolean,
    repeatMode: Int,
    showLyricsView: Boolean,
    showLyrics: Boolean,
    lyrics: LyricsData?,
    isLoadingLyrics: Boolean,
    onlineOnlyLyrics: Boolean,
    onLyricsSeek: ((Long) -> Unit)?,
    onRetryLyrics: () -> Unit,
    onShowLyricsEditor: () -> Unit,
    onPickLyricsFile: () -> Unit,
    isMediaLoading: Boolean,
    isSeeking: Boolean,
    onPlayPause: () -> Unit,
    onSeek: (Float) -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onToggleLyrics: () -> Unit,
    onSongInfoClick: () -> Unit,
    onShowAlbumBottomSheet: () -> Unit,
    onShowArtist: () -> Unit,
    onMoreClick: () -> Unit,
    onDeviceClick: () -> Unit,
    onQueueClick: () -> Unit,
    onBack: () -> Unit,
    location: PlaybackLocation?,
    appSettings: AppSettings,
    modifier: Modifier = Modifier,
    canvasArtwork: CanvasArtwork? = null,
    canvasLoading: Boolean = false,
    onTotalTimeClick: () -> Unit = {},
    musicViewModel: MusicViewModel? = null,
    onOpenFullScreenLyrics: () -> Unit = {},
    isStreamingMode: Boolean = false,
    swipeToDismissEnabled: Boolean = true,
    expansionFraction: Float = 1f,
    expansionFractionProvider: () -> Float = { expansionFraction },
    onNavigateToLyricsSettings: (() -> Unit)? = null,
    onPlaybackSpeed: () -> Unit = {},
    onPlaybackPitch: () -> Unit = {},
    onEqualizer: () -> Unit = {},
    onSleepTimer: () -> Unit = {},
    onAddToPlaylist: () -> Unit = {},
    onShareFile: () -> Unit = {},
    onEditBottomButtons: () -> Unit = {},
    onShowBookmarks: () -> Unit = {},
    onVisibleBottomButtonsChange: (Set<String>) -> Unit = {},
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val density = LocalDensity.current
    val palette = InfinityTokens.palette()
    val playerHazeState = rememberHazeState()

    val playerAmbientBackdropEnabled by appSettings.playerAmbientBackdropEnabled.collectAsState()
    val playerAmbientBackdropIntensity by appSettings.playerAmbientBackdropIntensity.collectAsState()
    val playerShowAudioQualityBadges by appSettings.playerShowAudioQualityBadges.collectAsState()
    val playerLyricsTextSize by appSettings.playerLyricsTextSize.collectAsState()
    val showLyricsTranslation by appSettings.showLyricsTranslation.collectAsState()
    val showLyricsRomanization by appSettings.showLyricsRomanization.collectAsState()
    val playerLyricsAlignment by appSettings.playerLyricsAlignment.collectAsState()
    val gesturePlayerSwipeTracks by appSettings.gesturePlayerSwipeTracks.collectAsState()
    val currentPlaybackQuality by (musicViewModel?.currentPlaybackQuality ?: MediaPlaybackService.currentPlaybackQuality).collectAsState()
    val reverbConfig by appSettings.infinityReverbConfig.collectAsState()
    val playbackSpeed by appSettings.playbackSpeed.collectAsState()
    val playbackPitch by appSettings.playbackPitch.collectAsState()
    val spaceEffectsActive = reverbConfig.enabled || abs(playbackSpeed - 1f) > 0.01f || abs(playbackPitch - 1f) > 0.01f

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubProgress by remember { mutableFloatStateOf(0f) }
    var showPlaybackQualitySheet by remember { mutableStateOf(false) }
    var showAudioRoutingDialog by remember { mutableStateOf(false) }
    var showQuickActions by remember { mutableStateOf(false) }
    var swipeDismissDragY by remember { mutableFloatStateOf(0f) }
    var horizontalSwipeOffset by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        onVisibleBottomButtonsChange(setOf("LYRICS", "SPEED", "QUEUE", "DEVICE", "FAVORITE"))
    }

    // Extract rich cover color for deep obsidian blend
    val artworkColor by produceState<Color?>(null, song?.artworkUri) {
        val artworkUri = song?.artworkUri ?: return@produceState
        value = withContext(Dispatchers.IO) {
            runCatching {
                val bitmap = ImageUtils.loadArtworkBitmap(context, artworkUri, 48)
                    ?: return@runCatching null
                PlayerArtworkColorPolicy.computeAverageColor(bitmap).first
            }.getOrNull()
        }
    }

    val deepBase = remember(artworkColor) {
        if (artworkColor != null) {
            lerp(InfinityColors.ObsidianBg, artworkColor!!, 0.22f)
        } else {
            InfinityColors.ObsidianBg
        }
    }

    val progressValue = progress().coerceIn(0f, 1f)
    val resolvedDurationMs = musicViewModel?.duration?.collectAsState()?.value ?: 0L
    val totalTimeMs = song?.duration?.takeIf { it > 0 } ?: resolvedDurationMs.takeIf { it > 0 } ?: 0L
    val currentTimeMs = musicViewModel?.currentPositionMs?.collectAsState()?.value
        ?: (progressValue * totalTimeMs).toLong()

    // Parse synced lines once per song/lyrics for the peeking bottom live lyric pill
    val parsedSyncedLines by produceState(initialValue = emptyList<Pair<Long, String>>(), lyrics?.syncedLyrics) {
        val raw = lyrics?.syncedLyrics
        if (raw.isNullOrBlank()) {
            value = emptyList()
            return@produceState
        }
        value = withContext(Dispatchers.Default) {
            runCatching {
                LyricsParser.parseLyrics(raw).map { it.timestamp to it.text }
            }.getOrDefault(emptyList())
        }
    }
    val activePeekLyric = remember(parsedSyncedLines, currentTimeMs) {
        if (parsedSyncedLines.isEmpty()) null
        else parsedSyncedLines.lastOrNull { currentTimeMs >= it.first }?.second?.takeIf { it.isNotBlank() }
    }

    val lyricsVisible = showLyricsView && showLyrics
    val lyricsAlign = when (playerLyricsAlignment) {
        "CENTER" -> TextAlign.Center
        "END" -> TextAlign.End
        else -> TextAlign.Start
    }

    val qualityBadgeText = remember(song, currentPlaybackQuality) {
        val codec = currentPlaybackQuality?.sourceCodec?.takeIf { it.isNotBlank() } ?: song?.codec.orEmpty()
        val upper = codec.uppercase()
        when {
            upper.contains("FLAC") -> "FLAC"
            upper.contains("ALAC") -> "ALAC"
            upper.contains("WAV") -> "WAV"
            upper.contains("DSD") -> "DSD"
            upper.contains("OPUS") -> "OPUS"
            (song?.sampleRate ?: 0) >= 88_200 -> "HI-RES"
            (song?.bitrate ?: 0) >= 500_000 -> "HD"
            upper.isNotBlank() && upper.length <= 5 -> upper
            else -> null
        }
    }

    val deviceIcon = when {
        location?.id?.startsWith("bt_") == true -> RhythmIcons.BluetoothFilled
        location?.id == "wired_headset" -> RhythmIcons.HeadphonesFilled
        location?.id == "speaker" -> RhythmIcons.SpeakerFilled
        else -> RhythmIcons.Location
    }

    val swipeDismissThresholdPx = with(density) { 110.dp.toPx() }
    val swipeTrackThresholdPx = with(density) { 80.dp.toPx() }

    CompositionLocalProvider(LocalInfinityHazeState provides playerHazeState) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(deepBase)
                .then(
                    if (swipeToDismissEnabled && !showQuickActions) {
                        Modifier.pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (swipeDismissDragY > swipeDismissThresholdPx) {
                                        performInfinityHaptic(view, InfinityHapticKind.TICK)
                                        onBack()
                                    }
                                    swipeDismissDragY = 0f
                                },
                                onDragCancel = { swipeDismissDragY = 0f },
                                onVerticalDrag = { change, dragAmount ->
                                    if (dragAmount > 0f || swipeDismissDragY > 0f) {
                                        change.consume()
                                        swipeDismissDragY = (swipeDismissDragY + dragAmount).coerceAtLeast(0f)
                                    }
                                },
                            )
                        }
                    } else Modifier
                ),
        ) {
            // === Layer 1: Full-Bleed Blurred Ambient Aura Backdrop ===
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = playerHazeState),
            ) {
                AmbientBackdrop(
                    artworkUri = song?.artworkUri,
                    accentColor = artworkColor ?: palette.accent,
                    intensity = if (playerAmbientBackdropEnabled) playerAmbientBackdropIntensity else 0.72f,
                    baseColor = deepBase,
                    blurAlpha = 1f,
                    animateMotion = isPlaying,
                    modifier = Modifier.fillMaxSize(),
                )
                if (song?.artworkUri != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(song.artworkUri)
                            .crossfade(300)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(if (lyricsVisible) 80.dp else 56.dp)
                            .graphicsLayer {
                                alpha = if (lyricsVisible) 0.42f else 0.34f
                                scaleX = 1.2f
                                scaleY = 1.2f
                            },
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to deepBase.copy(alpha = 0.25f),
                                0.5f to deepBase.copy(alpha = 0.55f),
                                1f to deepBase.copy(alpha = 0.90f),
                            )
                        ),
                )
            }

            // === Layer 2: Full-Bleed Edge-to-Edge Artwork (Artwork Mode Only) ===
            AnimatedVisibility(
                visible = !lyricsVisible,
                enter = fadeIn(InfinityMotion.baseTween()),
                exit = fadeOut(InfinityMotion.fastTween()),
                modifier = Modifier.fillMaxWidth().fillMaxHeight(0.64f),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (gesturePlayerSwipeTracks) {
                                Modifier.pointerInput(song?.id) {
                                    detectHorizontalDragGestures(
                                        onDragEnd = {
                                            when {
                                                horizontalSwipeOffset < -swipeTrackThresholdPx -> {
                                                    performInfinityHaptic(view, InfinityHapticKind.CONFIRM)
                                                    onSkipNext()
                                                }
                                                horizontalSwipeOffset > swipeTrackThresholdPx -> {
                                                    performInfinityHaptic(view, InfinityHapticKind.CONFIRM)
                                                    onSkipPrevious()
                                                }
                                            }
                                            horizontalSwipeOffset = 0f
                                        },
                                        onDragCancel = { horizontalSwipeOffset = 0f },
                                        onHorizontalDrag = { change, dragAmount ->
                                            change.consume()
                                            horizontalSwipeOffset += dragAmount
                                        },
                                    )
                                }
                            } else Modifier
                        ),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                translationX = (horizontalSwipeOffset * 0.25f).coerceIn(-90f, 90f)
                            },
                    ) {
                        if (song?.artworkUri != null) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(song.artworkUri)
                                    .crossfade(320)
                                    .build(),
                                contentDescription = song.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            M3ImageUtils.TrackImage(
                                imageUrl = null,
                                trackName = song?.title,
                                applyExpressiveShape = false,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        if (canvasArtwork?.preferredAnimationUrl != null) {
                            CanvasArtworkPlayer(
                                primaryUrl = canvasArtwork.animated,
                                fallbackUrl = canvasArtwork.videoUrl,
                                isPlaying = isPlaying,
                                alwaysPlay = true,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }

                    // Silky top vignette for status bar readability
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 0.42f),
                                    1f to Color.Transparent,
                                )
                            ),
                    )

                    // Seamless organic bottom melt into the obsidian deck
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .fillMaxHeight(0.60f)
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    0.42f to deepBase.copy(alpha = 0.35f),
                                    0.76f to deepBase.copy(alpha = 0.80f),
                                    1f to deepBase,
                                )
                            ),
                    )
                }
            }

            // === Layer 3: Foreground Mochy + Rebound Interactive Layout ===
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                if (lyricsVisible) {
                    // Compact Lyrics Mode Header (matching Mochy m_01.jpg)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 40.dp, height = 4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.34f)),
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                            .clickable {
                                performInfinityHaptic(view, InfinityHapticKind.TICK)
                                onToggleLyrics()
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(BorderStroke(0.75.dp, Color.White.copy(alpha = 0.16f)), RoundedCornerShape(10.dp)),
                        ) {
                            M3ImageUtils.TrackImage(
                                imageUrl = song?.artworkUri,
                                trackName = song?.title,
                                shape = RoundedCornerShape(10.dp),
                                applyExpressiveShape = false,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = song?.title ?: stringResource(R.string.unknown_track),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = song?.artist ?: stringResource(R.string.unknown_artist),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.70f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        GlassCircleButton(
                            icon = RhythmIcons.Navigation.KeyboardArrowDown,
                            contentDescription = "Back to cover",
                            size = 36.dp,
                            iconSize = 20.dp,
                            onClick = {
                                performInfinityHaptic(view, InfinityHapticKind.TICK)
                                onToggleLyrics()
                            },
                        )
                    }

                    // Full-stage Progressive-Blur Lyrics + floating right-side Heart & Expand pills
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        RhythmPlayerLyricsPanel(
                            lyrics = lyrics,
                            isLoadingLyrics = isLoadingLyrics,
                            onlineOnlyLyrics = onlineOnlyLyrics,
                            currentTimeMs = currentTimeMs,
                            isPlaying = isPlaying,
                            positionProvider = {
                                musicViewModel?.currentPositionSnapshot() ?: currentTimeMs
                            },
                            onLyricsSeek = onLyricsSeek,
                            onTapLyricsView = { onOpenFullScreenLyrics() },
                            textSizeMultiplier = playerLyricsTextSize * 1.12f,
                            onRetryLyrics = onRetryLyrics,
                            onShowLyricsEditor = onShowLyricsEditor,
                            showTranslation = showLyricsTranslation,
                            showRomanization = showLyricsRomanization,
                            textAlignment = lyricsAlign,
                            textColor = Color.White.copy(alpha = 0.62f),
                            subtitleColor = Color.White.copy(alpha = 0.48f),
                            activeColor = Color.White,
                            onNavigateToLyricsSettings = onNavigateToLyricsSettings,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp),
                        )

                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 18.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            GlassCircleButton(
                                icon = MaterialSymbolIcon("keyboard_arrow_up", filled = true),
                                contentDescription = "More controls",
                                size = 38.dp,
                                iconSize = 20.dp,
                                active = showQuickActions,
                                onClick = {
                                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                                    showQuickActions = !showQuickActions
                                },
                            )
                            GlassCircleButton(
                                icon = MaterialSymbolIcon("favorite", filled = isFavorite, defaultWeight = 500),
                                contentDescription = stringResource(R.string.expressiveplayerscreen_favorite),
                                size = 38.dp,
                                iconSize = 19.dp,
                                tint = if (isFavorite) Color(0xFFFF5E7E) else Color.White,
                                onClick = {
                                    performInfinityHaptic(view, InfinityHapticKind.CONFIRM)
                                    onToggleFavorite()
                                },
                            )
                        }
                    }
                } else {
                    // Minimal Artwork Mode Top Chrome (grab handle + subtle back pill)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        GlassCircleButton(
                            icon = RhythmIcons.Navigation.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.cd_back),
                            size = 36.dp,
                            iconSize = 20.dp,
                            onClick = {
                                performInfinityHaptic(view, InfinityHapticKind.TICK)
                                onBack()
                            },
                            modifier = Modifier.align(Alignment.CenterStart),
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(width = 40.dp, height = 4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.36f)),
                        )
                    }

                    // Let the full-bleed cover shine unobstructed!
                    Spacer(modifier = Modifier.weight(1f))

                    // Editorial Song Info Row riding over the artwork fade seam
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp)
                            .padding(bottom = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                AutoScrollingTextOnDemand(
                                    text = song?.title ?: stringResource(R.string.unknown_track),
                                    gradientEdgeColor = deepBase,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        letterSpacing = (-0.4).sp,
                                    ),
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .clickable {
                                            performInfinityHaptic(view, InfinityHapticKind.TICK)
                                            onSongInfoClick()
                                        },
                                )
                                if (playerShowAudioQualityBadges && qualityBadgeText != null) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .border(
                                                BorderStroke(0.75.dp, Color.White.copy(alpha = 0.55f)),
                                                RoundedCornerShape(5.dp),
                                            )
                                            .clickable {
                                                performInfinityHaptic(view, InfinityHapticKind.TICK)
                                                showPlaybackQualitySheet = true
                                            }
                                            .padding(horizontal = 5.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = qualityBadgeText,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White.copy(alpha = 0.90f),
                                            letterSpacing = 0.4.sp,
                                        )
                                    }
                                }
                            }

                            AutoScrollingTextOnDemand(
                                text = song?.artist ?: stringResource(R.string.unknown_artist),
                                gradientEdgeColor = deepBase,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.70f),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        performInfinityHaptic(view, InfinityHapticKind.TICK)
                                        onShowArtist()
                                    },
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassCircleButton(
                                icon = MaterialSymbolIcon("favorite", filled = isFavorite, defaultWeight = 500),
                                contentDescription = stringResource(R.string.expressiveplayerscreen_favorite),
                                size = 40.dp,
                                iconSize = 20.dp,
                                tint = if (isFavorite) Color(0xFFFF5E7E) else Color.White,
                                onClick = {
                                    performInfinityHaptic(view, InfinityHapticKind.CONFIRM)
                                    onToggleFavorite()
                                },
                            )
                            GlassCircleButton(
                                icon = MaterialSymbolIcon("keyboard_arrow_up", filled = true),
                                contentDescription = "More controls",
                                size = 40.dp,
                                iconSize = 21.dp,
                                active = showQuickActions || spaceEffectsActive,
                                onClick = {
                                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                                    showQuickActions = !showQuickActions
                                },
                            )
                        }
                    }
                }

                // === Shared Deck: Thick Mochy Capsule Scrub Bar + Borderless Huge Transport ===
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp),
                ) {
                    InfinityCapsuleSeekBar(
                        progress = if (isScrubbing) scrubProgress else progressValue,
                        enabled = totalTimeMs > 0L,
                        onScrub = { next ->
                            isScrubbing = true
                            scrubProgress = next
                        },
                        onScrubFinished = {
                            onSeek(scrubProgress)
                            isScrubbing = false
                        },
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = currentTimeStr,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 12.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = Color.White.copy(alpha = 0.72f),
                        )
                        Text(
                            text = totalTimeStr,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 12.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.clickable {
                                performInfinityHaptic(view, InfinityHapticKind.TICK)
                                onTotalTimeClick()
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // HUGE Iconic Borderless White Transport Controls (Zero 2012 circles!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BorderlessTransportButton(
                        icon = MaterialSymbolIcon("fast_rewind", filled = true),
                        contentDescription = stringResource(R.string.animatedplaybackcontrols_previous),
                        iconSize = 42.dp,
                        touchSize = 68.dp,
                        onClick = {
                            performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                            onSkipPrevious()
                        },
                    )

                    if (isMediaLoading && !isSeeking) {
                        Box(modifier = Modifier.size(76.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                    } else {
                        BorderlessTransportButton(
                            icon = if (isPlaying) RhythmIcons.Player.Pause else RhythmIcons.Player.Play,
                            contentDescription = stringResource(
                                if (isPlaying) R.string.cd_pause else R.string.cd_play
                            ),
                            iconSize = 54.dp,
                            touchSize = 76.dp,
                            onClick = {
                                performInfinityHaptic(view, InfinityHapticKind.CONFIRM)
                                onPlayPause()
                            },
                        )
                    }

                    BorderlessTransportButton(
                        icon = MaterialSymbolIcon("fast_forward", filled = true),
                        contentDescription = stringResource(R.string.onboarding_next),
                        iconSize = 42.dp,
                        touchSize = 68.dp,
                        onClick = {
                            performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                            onSkipNext()
                        },
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Bottom Peeking Frosted Glass Capsule (Live Lyric Line or Up Next Queue)
                InfinitySurface(
                    variant = InfinitySurfaceVariant.BAR,
                    shape = RoundedCornerShape(18.dp),
                    customTint = Color.White.copy(alpha = 0.09f),
                    strongBorder = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 10.dp)
                        .height(52.dp)
                        .clickable {
                            performInfinityHaptic(view, InfinityHapticKind.TICK)
                            if (lyricsVisible || !showLyrics) {
                                onQueueClick()
                            } else {
                                onToggleLyrics()
                            }
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (lyricsVisible || !showLyrics) {
                            Icon(
                                imageVector = RhythmIcons.Queue,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.80f),
                                modifier = Modifier.size(18.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Up Next",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.56f),
                                )
                                Text(
                                    text = if (queueTotal > 0) "Queue  ${queuePosition.coerceIn(1, queueTotal)} of $queueTotal" else "Open Queue",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        } else {
                            Icon(
                                imageVector = RhythmIcons.Player.Lyrics,
                                contentDescription = null,
                                tint = if (activePeekLyric != null) Color.White else Color.White.copy(alpha = 0.65f),
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = activePeekLyric ?: if (lyrics?.hasLyrics() == true) "Tap to view lyrics" else "Lyrics",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (activePeekLyric != null) FontWeight.Bold else FontWeight.Medium,
                                color = if (activePeekLyric != null) Color.White else Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Icon(
                            imageVector = MaterialSymbolIcon("chevron_right"),
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.48f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // === Layer 4: Frosted Glass Quick Actions Overlay (triggered by ^ pill) ===
            AnimatedVisibility(
                visible = showQuickActions,
                enter = fadeIn(InfinityMotion.fastTween()),
                exit = fadeOut(InfinityMotion.fastTween()),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.48f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { showQuickActions = false },
                )
            }

            AnimatedVisibility(
                visible = showQuickActions,
                enter = fadeIn(InfinityMotion.fastTween()) +
                    slideInVertically(InfinityMotion.tactileSpring()) { it / 4 } +
                    scaleIn(initialScale = 0.94f),
                exit = fadeOut(InfinityMotion.fastTween()) +
                    slideOutVertically { it / 4 } +
                    scaleOut(targetScale = 0.94f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 18.dp),
            ) {
                InfinitySurface(
                    variant = InfinitySurfaceVariant.SHEET,
                    shape = RoundedCornerShape(26.dp),
                    customTint = Color(0xFF14161F).copy(alpha = 0.92f),
                    strongBorder = true,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            QuickActionTile(
                                icon = RhythmIcons.Player.Lyrics,
                                label = "Lyrics",
                                active = lyricsVisible,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showQuickActions = false
                                    onToggleLyrics()
                                },
                            )
                            QuickActionTile(
                                icon = MaterialSymbolIcon("speed", filled = spaceEffectsActive),
                                label = "Space DSP",
                                active = spaceEffectsActive,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showQuickActions = false
                                    onPlaybackSpeed()
                                },
                            )
                            QuickActionTile(
                                icon = deviceIcon,
                                label = "Output",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showQuickActions = false
                                    onDeviceClick()
                                },
                            )
                            QuickActionTile(
                                icon = RhythmIcons.Queue,
                                label = "Queue",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showQuickActions = false
                                    onQueueClick()
                                },
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            QuickActionTile(
                                icon = RhythmIcons.Player.Shuffle,
                                label = "Shuffle",
                                active = isShuffleEnabled,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                                    onToggleShuffle()
                                },
                            )
                            QuickActionTile(
                                icon = if (repeatMode == Player.REPEAT_MODE_ONE) {
                                    RhythmIcons.Player.RepeatOne
                                } else {
                                    RhythmIcons.Player.Repeat
                                },
                                label = "Repeat",
                                active = repeatMode != 0,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                                    onToggleRepeat()
                                },
                            )
                            QuickActionTile(
                                icon = MaterialSymbolIcon("graphic_eq", filled = true),
                                label = "Equalizer",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showQuickActions = false
                                    onEqualizer()
                                },
                            )
                            QuickActionTile(
                                icon = RhythmIcons.More,
                                label = "More",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showQuickActions = false
                                    onMoreClick()
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPlaybackQualitySheet && song != null) {
        PlaybackQualityBottomSheet(
            song = song,
            playbackQuality = currentPlaybackQuality,
            onDismissRequest = { showPlaybackQualitySheet = false },
            onViewSongInfo = {
                showPlaybackQualitySheet = false
                onSongInfoClick()
            },
            onRouteAudio = {
                showPlaybackQualitySheet = false
                showAudioRoutingDialog = true
            },
        )
    }

    if (showAudioRoutingDialog) {
        AudioRoutingDialog(
            onDismiss = { showAudioRoutingDialog = false },
            appSettings = appSettings,
            context = context,
            haptic = haptic,
        )
    }
}

/**
 * Mochy-style thick rounded capsule seek bar — zero circular thumb knob!
 * Smoothly expands from `6.dp` resting height to `12.dp` while dragging.
 */
@Composable
private fun InfinityCapsuleSeekBar(
    progress: Float,
    enabled: Boolean,
    onScrub: (Float) -> Unit,
    onScrubFinished: () -> Unit,
) {
    val view = LocalView.current
    var isDragging by remember { mutableStateOf(false) }
    var barWidthPx by remember { mutableFloatStateOf(1f) }
    val height by animateDpAsState(
        targetValue = if (isDragging) 12.dp else 6.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
        label = "capsule_seek_h",
    )
    val clamped = progress.coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
            .onSizeChanged { barWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val next = (offset.x / barWidthPx).coerceIn(0f, 1f)
                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                    onScrub(next)
                    onScrubFinished()
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        performInfinityHaptic(view, InfinityHapticKind.GESTURE_START)
                        onScrub((offset.x / barWidthPx).coerceIn(0f, 1f))
                    },
                    onDragEnd = {
                        isDragging = false
                        onScrubFinished()
                    },
                    onDragCancel = {
                        isDragging = false
                        onScrubFinished()
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        onScrub((change.position.x / barWidthPx).coerceIn(0f, 1f))
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.22f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(clamped)
                    .clip(CircleShape)
                    .background(Color.White),
            )
        }
    }
}

@Composable
private fun BorderlessTransportButton(
    icon: MaterialSymbolIcon,
    contentDescription: String,
    iconSize: Dp,
    touchSize: Dp,
    onClick: () -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.82f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 560f),
        label = "transport_press_scale",
    )

    Box(
        modifier = Modifier
            .size(touchSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .clickable(interactionSource = src, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
private fun GlassCircleButton(
    icon: MaterialSymbolIcon,
    contentDescription: String,
    size: Dp,
    iconSize: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    tint: Color = Color.White,
) {
    val palette = InfinityTokens.palette()
    val src = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        targetValue = if (active) palette.accent.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.13f),
        animationSpec = InfinityMotion.fastTween(),
        label = "glass_btn_bg",
    )
    Box(
        modifier = modifier
            .size(size)
            .infinityPress(src)
            .clip(CircleShape)
            .background(bg, CircleShape)
            .border(
                BorderStroke(
                    0.75.dp,
                    if (active) palette.accent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.18f),
                ),
                CircleShape,
            )
            .clickable(interactionSource = src, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active && tint == Color.White) palette.accent else tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
private fun QuickActionTile(
    icon: MaterialSymbolIcon,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
) {
    val palette = InfinityTokens.palette()
    val src = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .infinityPress(src)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (active) palette.accent.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.07f),
                RoundedCornerShape(16.dp),
            )
            .border(
                BorderStroke(
                    0.75.dp,
                    if (active) palette.accent.copy(alpha = 0.50f) else Color.White.copy(alpha = 0.10f),
                ),
                RoundedCornerShape(16.dp),
            )
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        InfinityIconBadge(
            icon = icon,
            size = 34.dp,
            iconSize = 18.dp,
            tint = if (active) palette.accent else Color.White,
            containerColor = Color.Transparent,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (active) palette.accent else Color.White.copy(alpha = 0.88f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
