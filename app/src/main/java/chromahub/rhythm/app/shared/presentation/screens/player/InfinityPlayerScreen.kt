/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * Sculptural 2026 Now Playing screen fusing a living 4x4 AGSL ambient shader
 * (adapted from Mochy Music, GPL-3.0) with Expressive softness and Infinity UI glass.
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
import androidx.compose.foundation.background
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalDensity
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
import chromahub.rhythm.app.shared.presentation.components.player.CanvasArtworkPlayer
import chromahub.rhythm.app.shared.presentation.infinity.InfinityHapticKind
import chromahub.rhythm.app.shared.presentation.infinity.InfinityIconBadge
import chromahub.rhythm.app.shared.presentation.infinity.InfinityLivingAmbientBackdrop
import chromahub.rhythm.app.shared.presentation.infinity.InfinityMotion
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurface
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurfaceVariant
import chromahub.rhythm.app.shared.presentation.infinity.InfinityTokens
import chromahub.rhythm.app.shared.presentation.infinity.LocalInfinityHazeState
import chromahub.rhythm.app.shared.presentation.infinity.infinityPress
import chromahub.rhythm.app.shared.presentation.infinity.performInfinityHaptic
import chromahub.rhythm.app.shared.presentation.infinity.rememberLivingAmbientPalette
import chromahub.rhythm.app.shared.presentation.screens.settings.AudioRoutingDialog
import chromahub.rhythm.app.util.LyricsParser
import chromahub.rhythm.app.util.M3ImageUtils
import coil.compose.AsyncImage
import coil.request.ImageRequest
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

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
    val playerHazeState = rememberHazeState()

    val playerShowAudioQualityBadges by appSettings.playerShowAudioQualityBadges.collectAsState()
    val playerLyricsTextSize by appSettings.playerLyricsTextSize.collectAsState()
    val showLyricsTranslation by appSettings.showLyricsTranslation.collectAsState()
    val showLyricsRomanization by appSettings.showLyricsRomanization.collectAsState()
    val playerLyricsAlignment by appSettings.playerLyricsAlignment.collectAsState()
    val gesturePlayerSwipeTracks by appSettings.gesturePlayerSwipeTracks.collectAsState()
    val appleCanvasEnabled by appSettings.appleCanvasEnabled.collectAsState()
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

    val ambientPalette = rememberLivingAmbientPalette(song?.artworkUri)
    val animatedDeep by animateColorAsState(
        targetValue = ambientPalette.deep,
        animationSpec = InfinityMotion.baseTween(),
        label = "np_ambient_deep",
    )
    val animatedAccent by animateColorAsState(
        targetValue = ambientPalette.accent,
        animationSpec = InfinityMotion.baseTween(),
        label = "np_ambient_accent",
    )
    // Bright-cover adaptive chrome tint so white album covers never lose legibility
    val glare = ambientPalette.topGlare
    val topChromeFill = lerp(Color.White.copy(alpha = 0.14f), Color.Black.copy(alpha = 0.42f), glare)
    val topChromeIconTint = Color.White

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
                .background(animatedDeep)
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
            // === Layer 1: Full-screen Living 4x4 AGSL Ambient Shader ===
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = playerHazeState),
            ) {
                InfinityLivingAmbientBackdrop(
                    palette = ambientPalette,
                    running = isPlaying || lyricsVisible,
                    modifier = Modifier.fillMaxSize(),
                )
                // Gentle depth scrim keeping colors rich & saturated all the way to the bottom edge
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.08f),
                                0.55f to Color.Black.copy(alpha = if (lyricsVisible) 0.28f else 0.14f),
                                1f to Color.Black.copy(alpha = 0.34f),
                            )
                        ),
                )
            }

            // === Layer 2: Full-Bleed Artwork / Animated Cover with Seamless DstIn Dissolve ===
            AnimatedVisibility(
                visible = !lyricsVisible,
                enter = fadeIn(InfinityMotion.baseTween()),
                exit = fadeOut(InfinityMotion.fastTween()),
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.66f),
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
                        )
                        .graphicsLayer {
                            compositingStrategy = CompositingStrategy.Offscreen
                        }
                        .drawWithContent {
                            drawContent()
                            // Alpha-mask the cover itself so there is ZERO horizontal cutoff seam
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0.0f to Color.Black,
                                    0.54f to Color.Black,
                                    0.74f to Color.Black.copy(alpha = 0.56f),
                                    0.90f to Color.Black.copy(alpha = 0.16f),
                                    1.0f to Color.Transparent,
                                ),
                                blendMode = BlendMode.DstIn,
                            )
                        },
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

                    // Adaptive top scrim (stronger only when the upper cover edge is bright white)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 0.18f + glare * 0.34f),
                                    1f to Color.Transparent,
                                )
                            ),
                    )
                }
            }

            // === Layer 3: Foreground Sculptural Expressive × Mochy × Infinity UI ===
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                if (lyricsVisible) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(InfinityTokens.RadiusArtSm))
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
                                color = Color.White.copy(alpha = 0.74f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        GlassCircleButton(
                            icon = RhythmIcons.More,
                            contentDescription = "More",
                            size = 38.dp,
                            iconSize = 19.dp,
                            fillColor = Color.White.copy(alpha = 0.14f),
                            onClick = {
                                performInfinityHaptic(view, InfinityHapticKind.TICK)
                                showQuickActions = !showQuickActions
                            },
                        )
                        GlassCircleButton(
                            icon = RhythmIcons.Navigation.KeyboardArrowDown,
                            contentDescription = "Back to cover",
                            size = 38.dp,
                            iconSize = 20.dp,
                            fillColor = Color.White.copy(alpha = 0.14f),
                            onClick = {
                                performInfinityHaptic(view, InfinityHapticKind.TICK)
                                onToggleLyrics()
                            },
                        )
                    }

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
                    // Clean, adaptive-contrast top chrome (never stamps across bright artwork faces)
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
                            size = 40.dp,
                            iconSize = 22.dp,
                            fillColor = topChromeFill,
                            tint = topChromeIconTint,
                            onClick = {
                                performInfinityHaptic(view, InfinityHapticKind.TICK)
                                onBack()
                            },
                        )

                        if (!song?.album.isNullOrBlank() && !song!!.album.equals("<unknown>", ignoreCase = true)) {
                            InfinitySurface(
                                variant = InfinitySurfaceVariant.PILL,
                                shape = CircleShape,
                                customTint = topChromeFill,
                                borderWidth = 0.5.dp,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .padding(horizontal = 12.dp)
                                    .height(34.dp)
                                    .clickable {
                                        performInfinityHaptic(view, InfinityHapticKind.TICK)
                                        onShowAlbumBottomSheet()
                                    },
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = song.album,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White.copy(alpha = 0.92f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }

                        GlassCircleButton(
                            icon = RhythmIcons.More,
                            contentDescription = "More",
                            size = 40.dp,
                            iconSize = 20.dp,
                            fillColor = topChromeFill,
                            tint = topChromeIconTint,
                            onClick = {
                                performInfinityHaptic(view, InfinityHapticKind.TICK)
                                showQuickActions = !showQuickActions
                            },
                        )
                    }

                    // Let the artwork / animated cover breathe seamlessly
                    Spacer(modifier = Modifier.weight(1f))

                    // Editorial Track Header + Favorite + Lossless pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                            .padding(bottom = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            AutoScrollingTextOnDemand(
                                text = song?.title ?: stringResource(R.string.unknown_track),
                                gradientEdgeColor = Color.Transparent,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    letterSpacing = (-0.5).sp,
                                    textAlign = TextAlign.Start,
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
                                    color = Color.White.copy(alpha = 0.80f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .clickable {
                                            performInfinityHaptic(view, InfinityHapticKind.TICK)
                                            onShowArtist()
                                        },
                                )
                                if (playerShowAudioQualityBadges && qualityBadgeText != null) {
                                    InfinitySurface(
                                        variant = InfinitySurfaceVariant.PILL,
                                        shape = CircleShape,
                                        customTint = Color.White.copy(alpha = 0.14f),
                                        borderWidth = 0.5.dp,
                                        modifier = Modifier.clickable {
                                            performInfinityHaptic(view, InfinityHapticKind.TICK)
                                            showPlaybackQualitySheet = true
                                        },
                                    ) {
                                        Text(
                                            text = qualityBadgeText,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.5.sp,
                                            ),
                                            color = Color.White.copy(alpha = 0.94f),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                        }

                        GlassCircleButton(
                            icon = MaterialSymbolIcon("favorite", filled = isFavorite, defaultWeight = 500),
                            contentDescription = "Favorite",
                            size = 44.dp,
                            iconSize = 21.dp,
                            fillColor = if (isFavorite) Color(0xFFFF4F74).copy(alpha = 0.24f) else Color.White.copy(alpha = 0.12f),
                            tint = if (isFavorite) Color(0xFFFF6D8C) else Color.White.copy(alpha = 0.92f),
                            onClick = {
                                performInfinityHaptic(view, InfinityHapticKind.CONFIRM)
                                onToggleFavorite()
                            },
                        )
                    }
                }

                // === Expressive × Mochy × Infinity Sculptural Transport Deck ===
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Thick knob-less 8dp -> 14dp capsule seek bar + tabular timestamps
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                                    fontSize = 12.sp,
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = Color.White.copy(alpha = 0.78f),
                            )
                            Text(
                                text = totalTimeStr,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 12.sp,
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.clickable {
                                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                                    onTotalTimeClick()
                                },
                            )
                        }
                    }

                    // Sculptural centered transport cluster with spring-morphing 72dp Play/Pause pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GlassCircleButton(
                            icon = RhythmIcons.Player.Shuffle,
                            contentDescription = "Shuffle",
                            size = 44.dp,
                            iconSize = 20.dp,
                            active = isShuffleEnabled,
                            fillColor = if (isShuffleEnabled) Color.White.copy(alpha = 0.24f) else Color.Transparent,
                            tint = if (isShuffleEnabled) Color.White else Color.White.copy(alpha = 0.68f),
                            onClick = {
                                performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                                onToggleShuffle()
                            },
                        )

                        GlassCircleButton(
                            icon = RhythmIcons.Player.SkipPrevious,
                            contentDescription = stringResource(R.string.animatedplaybackcontrols_previous),
                            size = 56.dp,
                            iconSize = 30.dp,
                            fillColor = Color.White.copy(alpha = 0.12f),
                            tint = Color.White,
                            onClick = {
                                performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                                onSkipPrevious()
                            },
                        )

                        // Focal Play/Pause squircle/capsule morphing with playback state
                        val playCorner by animateDpAsState(
                            targetValue = if (isPlaying) 24.dp else 36.dp,
                            animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f),
                            label = "np_play_corner",
                        )
                        val playSrc = remember { MutableInteractionSource() }
                        val playPressed by playSrc.collectIsPressedAsState()
                        val playScale by animateFloatAsState(
                            targetValue = if (playPressed) 0.92f else 1f,
                            animationSpec = spring(dampingRatio = 0.62f, stiffness = 500f),
                            label = "np_play_scale",
                        )
                        val playFill = lerp(Color.White.copy(alpha = 0.92f), animatedAccent, 0.18f)
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .graphicsLayer {
                                    scaleX = playScale
                                    scaleY = playScale
                                }
                                .clip(RoundedCornerShape(playCorner))
                                .background(playFill, RoundedCornerShape(playCorner))
                                .clickable(interactionSource = playSrc, indication = null) {
                                    performInfinityHaptic(view, InfinityHapticKind.CONFIRM)
                                    onPlayPause()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isMediaLoading && !isSeeking) {
                                InfinitySpinner(
                                    modifier = Modifier.size(26.dp),
                                    color = Color(0xFF101218),
                                    trackColor = Color(0xFF101218).copy(alpha = 0.2f),
                                )
                            } else {
                                Icon(
                                    imageVector = if (isPlaying) RhythmIcons.Player.Pause else RhythmIcons.Player.Play,
                                    contentDescription = stringResource(
                                        if (isPlaying) R.string.cd_pause else R.string.cd_play
                                    ),
                                    tint = Color(0xFF101218),
                                    modifier = Modifier.size(34.dp),
                                )
                            }
                        }

                        GlassCircleButton(
                            icon = RhythmIcons.Player.SkipNext,
                            contentDescription = stringResource(R.string.onboarding_next),
                            size = 56.dp,
                            iconSize = 30.dp,
                            fillColor = Color.White.copy(alpha = 0.12f),
                            tint = Color.White,
                            onClick = {
                                performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                                onSkipNext()
                            },
                        )

                        GlassCircleButton(
                            icon = if (repeatMode == Player.REPEAT_MODE_ONE) {
                                RhythmIcons.Player.RepeatOne
                            } else {
                                RhythmIcons.Player.Repeat
                            },
                            contentDescription = "Repeat",
                            size = 44.dp,
                            iconSize = 20.dp,
                            active = repeatMode != 0,
                            fillColor = if (repeatMode != 0) Color.White.copy(alpha = 0.24f) else Color.Transparent,
                            tint = if (repeatMode != 0) Color.White else Color.White.copy(alpha = 0.68f),
                            onClick = {
                                performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                                onToggleRepeat()
                            },
                        )
                    }

                    // Compact utility action pills (Lyrics / Speed & Space / Output / Queue)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CompactDeckPill(
                            icon = RhythmIcons.Player.Lyrics,
                            label = "Lyrics",
                            active = lyricsVisible,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                performInfinityHaptic(view, InfinityHapticKind.TICK)
                                onToggleLyrics()
                            },
                        )
                        CompactDeckPill(
                            icon = MaterialSymbolIcon("speed", filled = spaceEffectsActive),
                            label = if (spaceEffectsActive) "FX On" else "Space",
                            active = spaceEffectsActive,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                performInfinityHaptic(view, InfinityHapticKind.TICK)
                                onPlaybackSpeed()
                            },
                        )
                        CompactDeckPill(
                            icon = deviceIcon,
                            label = "Output",
                            active = false,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                performInfinityHaptic(view, InfinityHapticKind.TICK)
                                onDeviceClick()
                            },
                        )
                        CompactDeckPill(
                            icon = RhythmIcons.Queue,
                            label = "Queue",
                            active = false,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                performInfinityHaptic(view, InfinityHapticKind.TICK)
                                onQueueClick()
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Peeking live-lyric frosted capsule at bottom edge
                InfinitySurface(
                    variant = InfinitySurfaceVariant.PILL,
                    shape = CircleShape,
                    customTint = Color.White.copy(alpha = 0.11f),
                    borderWidth = 0.5.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp)
                        .padding(bottom = 12.dp)
                        .height(46.dp)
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
                                tint = if (activePeekLyric != null) Color.White else Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(18.dp),
                            )
                            MochyMiniLyricsTicker(
                                text = activePeekLyric ?: if (lyrics?.hasLyrics() == true) "Tap for synced lyrics" else "Lyrics",
                                isActiveLyric = activePeekLyric != null,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Icon(
                            imageVector = MaterialSymbolIcon("expand_less"),
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.60f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // === Layer 4: 32dp Frosted Quick Actions Sheet (with direct Animated Covers toggle!) ===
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
                    borderWidth = 0.5.dp,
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
                                icon = MaterialSymbolIcon("motion_photos_on", filled = appleCanvasEnabled),
                                label = "Motion",
                                active = appleCanvasEnabled,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                                    appSettings.setAppleCanvasEnabled(!appleCanvasEnabled)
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
                            QuickActionTile(
                                icon = MaterialSymbolIcon("playlist_add"),
                                label = "Playlist",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showQuickActions = false
                                    onAddToPlaylist()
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
                                icon = MaterialSymbolIcon("tune"),
                                label = "Pitch",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showQuickActions = false
                                    onPlaybackPitch()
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
private fun CompactDeckPill(
    icon: MaterialSymbolIcon,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val src = remember { MutableInteractionSource() }
    InfinitySurface(
        variant = InfinitySurfaceVariant.PILL,
        shape = CircleShape,
        customTint = if (active) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.10f),
        borderWidth = 0.5.dp,
        modifier = modifier
            .height(38.dp)
            .infinityPress(src, pressedScale = 0.94f)
            .clickable(interactionSource = src, indication = null, onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) Color.White else Color.White.copy(alpha = 0.86f),
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                color = if (active) Color.White else Color.White.copy(alpha = 0.86f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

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
            .height(28.dp)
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
private fun GlassCircleButton(
    icon: MaterialSymbolIcon,
    contentDescription: String,
    size: Dp,
    iconSize: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    fillColor: Color = Color.White.copy(alpha = 0.14f),
    tint: Color = Color.White,
) {
    val src = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        targetValue = fillColor,
        animationSpec = InfinityMotion.fastTween(),
        label = "glass_btn_bg",
    )
    Box(
        modifier = modifier
            .size(size)
            .infinityPress(src)
            .clip(CircleShape)
            .background(bg, CircleShape)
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
                if (active) palette.accent.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f),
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
