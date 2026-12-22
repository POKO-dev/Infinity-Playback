/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * Sculptural 2026 Now Playing screen fusing Expressive's exact Ambient Blur mode
 * with Mochy Music eye candy and Infinity Rebound frosted liquid glass.
 */

package chromahub.rhythm.app.shared.presentation.screens.player

import android.annotation.SuppressLint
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
import chromahub.rhythm.app.shared.presentation.components.common.InfinitySpinner
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.shared.presentation.components.lyrics.MochyInfinityLyricsView
import chromahub.rhythm.app.shared.presentation.components.lyrics.MochyMiniLyricsTicker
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

    val ambientBase = remember(artworkColor) {
        if (artworkColor != null) {
            lerp(InfinityColors.ObsidianBg, artworkColor!!, 0.34f)
        } else {
            InfinityColors.ObsidianBg
        }
    }

    val progressValue = progress().coerceIn(0f, 1f)
    val resolvedDurationMs = musicViewModel?.duration?.collectAsState()?.value ?: 0L
    val totalTimeMs = song?.duration?.takeIf { it > 0 } ?: resolvedDurationMs.takeIf { it > 0 } ?: 0L
    val currentTimeMs = musicViewModel?.currentPositionMs?.collectAsState()?.value
        ?: (progressValue * totalTimeMs).toLong()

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
                .background(ambientBase)
                .then(
                    if (swipeToDismissEnabled && !showQuickActions && !lyricsVisible) {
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
            // === Layer 1: Exact Live Ambient Blur Backdrop (rich, breathing album art glow) ===
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = playerHazeState),
            ) {
                AmbientBackdrop(
                    artworkUri = song?.artworkUri,
                    accentColor = artworkColor ?: palette.accent,
                    intensity = playerAmbientBackdropIntensity.coerceIn(0.76f, 0.96f),
                    baseColor = ambientBase,
                    blurAlpha = 1f,
                    animateMotion = isPlaying,
                    modifier = Modifier.fillMaxSize(),
                )
                if (song?.artworkUri != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(song.artworkUri)
                            .crossfade(360)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(if (lyricsVisible) 90.dp else 72.dp)
                            .graphicsLayer {
                                alpha = if (lyricsVisible) 0.56f else 0.50f
                                scaleX = 1.38f
                                scaleY = 1.38f
                            },
                    )
                }
                // Balanced translucent scrim so ambient blur glows vividly right behind the liquid glass deck
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.22f),
                                0.50f to ambientBase.copy(alpha = 0.34f),
                                1f to Color.Black.copy(alpha = 0.58f),
                            )
                        ),
                )
            }

            // === Layer 2: Full-Bleed Melting Cover / Offline-First Dynamic Cover ===
            AnimatedVisibility(
                visible = !lyricsVisible,
                enter = fadeIn(InfinityMotion.baseTween()),
                exit = fadeOut(InfinityMotion.fastTween()),
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.60f),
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
                                translationX = (horizontalSwipeOffset * 0.24f).coerceIn(-90f, 90f)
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

                    // Soft top vignette for status bar & top glass pill readability
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 0.44f),
                                    1f to Color.Transparent,
                                )
                            ),
                    )

                    // Seamless organic melt into the live blurred ambient backdrop (NO dead black wall!)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .fillMaxHeight(0.62f)
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    0.45f to ambientBase.copy(alpha = 0.26f),
                                    0.80f to ambientBase.copy(alpha = 0.68f),
                                    1f to ambientBase.copy(alpha = 0.88f),
                                )
                            ),
                    )
                }
            }

            // === Layer 3: Foreground Sculptural UI ===
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                if (lyricsVisible) {
                    // Compact Lyrics Mode Floating Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(InfinityTokens.RadiusArtSm))
                                .border(
                                    BorderStroke(0.75.dp, Color.White.copy(alpha = 0.20f)),
                                    RoundedCornerShape(InfinityTokens.RadiusArtSm),
                                )
                                .clickable {
                                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                                    onToggleLyrics()
                                },
                        ) {
                            M3ImageUtils.TrackImage(
                                imageUrl = song?.artworkUri,
                                trackName = song?.title,
                                shape = RoundedCornerShape(InfinityTokens.RadiusArtSm),
                                applyExpressiveShape = false,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                                    onToggleLyrics()
                                },
                        ) {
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
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        TopUtilityGlassPill(
                            isFavorite = isFavorite,
                            spaceActive = spaceEffectsActive,
                            deviceIcon = deviceIcon,
                            onFavorite = onToggleFavorite,
                            onSpaceDsp = onPlaybackSpeed,
                            onDevice = onDeviceClick,
                            onQueue = onQueueClick,
                            onMore = { showQuickActions = !showQuickActions },
                            compact = true,
                        )
                        GlassCircleButton(
                            icon = RhythmIcons.Navigation.KeyboardArrowDown,
                            contentDescription = "Back to cover",
                            size = 38.dp,
                            iconSize = 20.dp,
                            onClick = {
                                performInfinityHaptic(view, InfinityHapticKind.TICK)
                                onToggleLyrics()
                            },
                        )
                    }

                    // Full-stage Mochy Progressive-Blur Lyrics
                    MochyInfinityLyricsView(
                        lyrics = lyrics,
                        isLoadingLyrics = isLoadingLyrics,
                        isPlaying = isPlaying,
                        positionProvider = {
                            musicViewModel?.currentPositionSnapshot() ?: currentTimeMs
                        },
                        onLyricsSeek = onLyricsSeek,
                        onRetryLyrics = onRetryLyrics,
                        onShowLyricsEditor = onShowLyricsEditor,
                        showTranslation = showLyricsTranslation,
                        showRomanization = showLyricsRomanization,
                        textAlignment = lyricsAlign,
                        textSizeMultiplier = playerLyricsTextSize,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                } else {
                    // Top Floating Bar: Left Dismiss + Right Compact Liquid-Glass Utility Pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        GlassCircleButton(
                            icon = RhythmIcons.Navigation.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.cd_back),
                            size = 42.dp,
                            iconSize = 22.dp,
                            onClick = {
                                performInfinityHaptic(view, InfinityHapticKind.TICK)
                                onBack()
                            },
                        )

                        TopUtilityGlassPill(
                            isFavorite = isFavorite,
                            spaceActive = spaceEffectsActive,
                            deviceIcon = deviceIcon,
                            onFavorite = onToggleFavorite,
                            onSpaceDsp = onPlaybackSpeed,
                            onDevice = onDeviceClick,
                            onQueue = onQueueClick,
                            onMore = { showQuickActions = !showQuickActions },
                            compact = false,
                        )
                    }

                    // Let the full-bleed cover shine unobstructed
                    Spacer(modifier = Modifier.weight(1f))

                    // Editorial Centered Track Header + Lossless Glass Pill
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                            .padding(bottom = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        AutoScrollingTextOnDemand(
                            text = song?.title ?: stringResource(R.string.unknown_track),
                            gradientEdgeColor = ambientBase,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                letterSpacing = (-0.5).sp,
                                textAlign = TextAlign.Center,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                                    onSongInfoClick()
                                },
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = song?.artist ?: stringResource(R.string.unknown_artist),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable {
                                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                                    onShowArtist()
                                },
                            )
                            if (playerShowAudioQualityBadges && qualityBadgeText != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.14f), CircleShape)
                                        .border(
                                            BorderStroke(0.75.dp, Color.White.copy(alpha = 0.28f)),
                                            CircleShape,
                                        )
                                        .clickable {
                                            performInfinityHaptic(view, InfinityHapticKind.TICK)
                                            showPlaybackQualitySheet = true
                                        }
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = qualityBadgeText,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.5.sp,
                                        ),
                                        color = Color.White.copy(alpha = 0.94f),
                                    )
                                }
                            }
                        }
                    }
                }

                // === Sculptural Asymmetrical Liquid-Glass Transport Deck ===
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Row 1: Wide focal Play/Pause liquid-glass pill + bold Next liquid-glass pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LiquidGlassPillButton(
                            onClick = {
                                performInfinityHaptic(view, InfinityHapticKind.CONFIRM)
                                onPlayPause()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(66.dp),
                            highlighted = true,
                        ) {
                            if (isMediaLoading && !isSeeking) {
                                InfinitySpinner(
                                    modifier = Modifier.size(24.dp),
                                    color = Color.White,
                                    trackColor = Color.White.copy(alpha = 0.22f),
                                )
                            } else {
                                Icon(
                                    imageVector = if (isPlaying) RhythmIcons.Player.Pause else RhythmIcons.Player.Play,
                                    contentDescription = stringResource(
                                        if (isPlaying) R.string.cd_pause else R.string.cd_play
                                    ),
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp),
                                )
                                Text(
                                    text = stringResource(if (isPlaying) R.string.cd_pause else R.string.cd_play),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.2).sp,
                                    ),
                                    color = Color.White,
                                )
                            }
                        }

                        LiquidGlassPillButton(
                            onClick = {
                                performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                                onSkipNext()
                            },
                            modifier = Modifier
                                .width(86.dp)
                                .height(66.dp),
                            highlighted = false,
                        ) {
                            Icon(
                                imageVector = RhythmIcons.Player.SkipNext,
                                contentDescription = stringResource(R.string.onboarding_next),
                                tint = Color.White,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }

                    // Row 2: Bold Previous liquid-glass pill + Mochy thick knob-less capsule seek bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LiquidGlassPillButton(
                            onClick = {
                                performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                                onSkipPrevious()
                            },
                            modifier = Modifier
                                .width(74.dp)
                                .height(58.dp),
                            highlighted = false,
                        ) {
                            Icon(
                                imageVector = RhythmIcons.Player.SkipPrevious,
                                contentDescription = stringResource(R.string.animatedplaybackcontrols_previous),
                                tint = Color.White,
                                modifier = Modifier.size(26.dp),
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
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
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = currentTimeStr,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.5.sp,
                                        fontFeatureSettings = "tnum",
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = Color.White.copy(alpha = 0.76f),
                                )
                                Text(
                                    text = totalTimeStr,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.5.sp,
                                        fontFeatureSettings = "tnum",
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = Color.White.copy(alpha = 0.76f),
                                    modifier = Modifier.clickable {
                                        performInfinityHaptic(view, InfinityHapticKind.TICK)
                                        onTotalTimeClick()
                                    },
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Bottom Peeking Frosted Live-Lyric Capsule (tap opens Mochy full-stage lyrics)
                InfinitySurface(
                    variant = InfinitySurfaceVariant.PILL,
                    shape = CircleShape,
                    customTint = Color.White.copy(alpha = 0.11f),
                    strongBorder = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .padding(bottom = 12.dp)
                        .height(48.dp)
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
                            .padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (lyricsVisible || !showLyrics) {
                            Icon(
                                imageVector = RhythmIcons.Queue,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (queueTotal > 0) "Up Next · ${queuePosition.coerceIn(1, queueTotal)} of $queueTotal" else "Up Next",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            Icon(
                                imageVector = RhythmIcons.Player.Lyrics,
                                contentDescription = null,
                                tint = if (activePeekLyric != null) Color.White else Color.White.copy(alpha = 0.68f),
                                modifier = Modifier.size(18.dp),
                            )
                            MochyMiniLyricsTicker(
                                text = activePeekLyric ?: if (lyrics?.hasLyrics() == true) "Tap to open lyrics" else "Lyrics",
                                isActiveLyric = activePeekLyric != null,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Icon(
                            imageVector = MaterialSymbolIcon("expand_less"),
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.56f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // === Layer 4: Very-Rounded 32dp Frosted Quick Actions Sheet ===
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
                    shape = RoundedCornerShape(InfinityTokens.RadiusSheet),
                    customTint = Color(0xFF141722).copy(alpha = 0.90f),
                    strongBorder = true,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                                icon = MaterialSymbolIcon("bedtime", filled = true),
                                label = "Timer",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showQuickActions = false
                                    onSleepTimer()
                                },
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                                icon = MaterialSymbolIcon("playlist_add"),
                                label = "Playlist",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showQuickActions = false
                                    onAddToPlaylist()
                                },
                            )
                            QuickActionTile(
                                icon = MaterialSymbolIcon("share"),
                                label = "Share",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showQuickActions = false
                                    onShareFile()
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

@Composable
private fun TopUtilityGlassPill(
    isFavorite: Boolean,
    spaceActive: Boolean,
    deviceIcon: MaterialSymbolIcon,
    onFavorite: () -> Unit,
    onSpaceDsp: () -> Unit,
    onDevice: () -> Unit,
    onQueue: () -> Unit,
    onMore: () -> Unit,
    compact: Boolean,
) {
    val view = LocalView.current
    val pillHeight = if (compact) 38.dp else 42.dp
    val btnSize = if (compact) 32.dp else 36.dp
    val iconSize = if (compact) 17.dp else 19.dp

    InfinitySurface(
        variant = InfinitySurfaceVariant.PILL,
        shape = CircleShape,
        customTint = Color.White.copy(alpha = 0.13f),
        strongBorder = true,
        modifier = Modifier.height(pillHeight),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 4.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 1.dp else 2.dp),
        ) {
            PillUtilityIcon(
                icon = MaterialSymbolIcon("favorite", filled = isFavorite, defaultWeight = 500),
                tint = if (isFavorite) Color(0xFFFF5E7E) else Color.White,
                size = btnSize,
                iconSize = iconSize,
                contentDescription = "Favorite",
                onClick = {
                    performInfinityHaptic(view, InfinityHapticKind.CONFIRM)
                    onFavorite()
                },
            )
            if (!compact) {
                Box(contentAlignment = Alignment.TopEnd) {
                    PillUtilityIcon(
                        icon = MaterialSymbolIcon("speed", filled = spaceActive),
                        tint = if (spaceActive) Color(0xFF9EA8FF) else Color.White,
                        size = btnSize,
                        iconSize = iconSize,
                        contentDescription = "Speed and Space",
                        onClick = {
                            performInfinityHaptic(view, InfinityHapticKind.TICK)
                            onSpaceDsp()
                        },
                    )
                    if (spaceActive) {
                        Box(
                            modifier = Modifier
                                .padding(top = 6.dp, end = 6.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF9EA8FF)),
                        )
                    }
                }
                PillUtilityIcon(
                    icon = deviceIcon,
                    tint = Color.White,
                    size = btnSize,
                    iconSize = iconSize,
                    contentDescription = "Audio output",
                    onClick = {
                        performInfinityHaptic(view, InfinityHapticKind.TICK)
                        onDevice()
                    },
                )
            }
            PillUtilityIcon(
                icon = RhythmIcons.Queue,
                tint = Color.White,
                size = btnSize,
                iconSize = iconSize,
                contentDescription = "Queue",
                onClick = {
                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                    onQueue()
                },
            )
            PillUtilityIcon(
                icon = RhythmIcons.More,
                tint = Color.White,
                size = btnSize,
                iconSize = iconSize,
                contentDescription = "More",
                onClick = {
                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                    onMore()
                },
            )
        }
    }
}

@Composable
private fun PillUtilityIcon(
    icon: MaterialSymbolIcon,
    tint: Color,
    size: Dp,
    iconSize: Dp,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.84f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 540f),
        label = "pill_util_scale",
    )
    Box(
        modifier = Modifier
            .size(size)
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
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
private fun LiquidGlassPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.66f, stiffness = 480f),
        label = "liquid_pill_press",
    )

    InfinitySurface(
        variant = InfinitySurfaceVariant.PILL,
        shape = CircleShape,
        customTint = if (highlighted) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.14f),
        strongBorder = true,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(interactionSource = src, indication = null, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/**
 * Mochy-style thick rounded capsule seek bar — zero circular thumb dot, zero wavy squiggle.
 * Smoothly expands from `8.dp` resting height to `14.dp` while scrubbing.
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
        targetValue = if (isDragging) 14.dp else 8.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
        label = "capsule_seek_h",
    )
    val clamped = progress.coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp)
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
                .background(Color.White.copy(alpha = 0.24f)),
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
        targetValue = if (active) palette.accent.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.14f),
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
                    if (active) palette.accent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.22f),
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
    val tileShape = RoundedCornerShape(InfinityTokens.RadiusControl)
    Column(
        modifier = modifier
            .infinityPress(src)
            .clip(tileShape)
            .background(
                if (active) palette.accent.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.08f),
                tileShape,
            )
            .border(
                BorderStroke(
                    0.75.dp,
                    if (active) palette.accent.copy(alpha = 0.50f) else Color.White.copy(alpha = 0.12f),
                ),
                tileShape,
            )
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        InfinityIconBadge(
            icon = icon,
            size = 34.dp,
            iconSize = 19.dp,
            tint = if (active) palette.accent else Color.White,
            containerColor = Color.Transparent,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (active) palette.accent else Color.White.copy(alpha = 0.90f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
