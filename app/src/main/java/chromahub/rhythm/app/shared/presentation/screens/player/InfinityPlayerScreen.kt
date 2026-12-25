/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * Oxytocin centered Now Playing experience with living 4x4 AGSL ambient backdrop,
 * portrait-first full-screen animated covers, Tidal-style quality & Dolby trademark badges,
 * interactive 3D soundstage sheet, 2-stage lyrics handle, and 2-tier 3-bar menu.
 */

package chromahub.rhythm.app.shared.presentation.screens.player

import android.annotation.SuppressLint
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asComposeRenderEffect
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
import chromahub.rhythm.app.infrastructure.audio.OxytocinAudioTelemetry
import chromahub.rhythm.app.infrastructure.provider.RhythmAlbumArtProvider
import chromahub.rhythm.app.infrastructure.service.MediaPlaybackService
import chromahub.rhythm.app.network.CanvasArtwork
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.shared.data.model.LyricsData
import chromahub.rhythm.app.shared.data.model.PlaybackLocation
import chromahub.rhythm.app.shared.data.model.Song
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.PlaybackQualityBottomSheet
import chromahub.rhythm.app.shared.presentation.components.common.InfinitySpinner
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.shared.presentation.components.lyrics.MochyInfinityLyricsView
import chromahub.rhythm.app.shared.presentation.components.lyrics.MochyMiniLyricsTicker
import chromahub.rhythm.app.shared.presentation.components.player.CanvasArtworkPlayer
import chromahub.rhythm.app.shared.presentation.components.player.OxytocinSpatialStageSheet
import chromahub.rhythm.app.shared.presentation.infinity.InfinityHapticKind
import chromahub.rhythm.app.shared.presentation.infinity.InfinityIconBadge
import chromahub.rhythm.app.shared.presentation.infinity.InfinityLivingAmbientBackdrop
import chromahub.rhythm.app.shared.presentation.infinity.InfinityMotion
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurface
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurfaceVariant
import chromahub.rhythm.app.shared.presentation.infinity.InfinityTokens
import chromahub.rhythm.app.shared.presentation.infinity.LocalInfinityHazeState
import chromahub.rhythm.app.shared.presentation.infinity.LocalOxytocinHdrConfig
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinAudioQualityBadge
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinBlurAnimatedText
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinIcons
import chromahub.rhythm.app.shared.presentation.infinity.infinityPress
import chromahub.rhythm.app.shared.presentation.infinity.isDolbyAtmosOrSpatial
import chromahub.rhythm.app.shared.presentation.infinity.oxytocinGlassSheen
import chromahub.rhythm.app.shared.presentation.infinity.performInfinityHaptic
import chromahub.rhythm.app.shared.presentation.infinity.rememberLivingAmbientPalette
import chromahub.rhythm.app.shared.presentation.infinity.toOxytocinHdrColor
import chromahub.rhythm.app.shared.presentation.screens.settings.AudioRoutingDialog
import chromahub.rhythm.app.util.LyricsParser
import chromahub.rhythm.app.util.M3ImageUtils
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import coil.size.Size
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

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
    val playerQualityPillBlur by appSettings.playerQualityPillBlur.collectAsState()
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
    var showSpatialStageSheet by remember { mutableStateOf(false) }
    var showQuickActions by remember { mutableStateOf(false) }
    var showFullMenuOptions by remember { mutableStateOf(false) }
    var showInlineLyricsPeek by remember { mutableStateOf(false) }
    var isCleanFullScreenMode by remember { mutableStateOf(false) }
    // Smooth track-switch latch keeps Play/Pause rock-steady instead of flickering during Next/Prev handover
    var displayIsPlaying by remember { mutableStateOf(isPlaying) }
    var switchLatchActive by remember { mutableStateOf(false) }
    var prevSongIdForLatch by remember { mutableStateOf(song?.id) }
    var shufflePopTrigger by remember { mutableIntStateOf(0) }
    var repeatSpinTarget by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(song?.id) {
        if (prevSongIdForLatch != null && song?.id != prevSongIdForLatch && displayIsPlaying) {
            switchLatchActive = true
            kotlinx.coroutines.delay(420L)
            switchLatchActive = false
            displayIsPlaying = isPlaying
        } else if (!switchLatchActive) {
            displayIsPlaying = isPlaying
        }
        prevSongIdForLatch = song?.id
    }
    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            displayIsPlaying = true
            switchLatchActive = false
        } else if (!switchLatchActive) {
            displayIsPlaying = false
        }
    }

    var artLoadFailed by remember(song?.id) { mutableStateOf(false) }
    var swipeDismissDragY by remember { mutableFloatStateOf(0f) }
    var horizontalSwipeOffset by remember { mutableFloatStateOf(0f) }
    var trackSwitchDirection by remember { mutableIntStateOf(1) }
    var canvasAspectRatio by remember(song?.id, canvasArtwork?.preferredAnimationUrl) { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        onVisibleBottomButtonsChange(setOf("MENU_3BARS", "LYRICS_HANDLE"))
    }
    LaunchedEffect(song?.id) {
        showInlineLyricsPeek = false
        isCleanFullScreenMode = false
        OxytocinAudioTelemetry.onTrackChanged(song?.id)
    }

    val highResArtworkUri = remember(song?.id, song?.path, song?.albumId, song?.artworkUri, artLoadFailed) {
        val s = song ?: return@remember null
        if (!artLoadFailed &&
            !s.id.startsWith("streaming_") &&
            !s.id.startsWith("ytm_") &&
            !s.id.startsWith("saavn_") &&
            !s.id.startsWith("piped_")
        ) {
            RhythmAlbumArtProvider.buildSongUri(
                id = s.id,
                path = s.path,
                albumId = s.albumId.takeIf { it.isNotBlank() },
                lossless = true,
            )
        } else {
            s.artworkUri
        }
    }

    val isFullScreenLiveCanvas = appleCanvasEnabled &&
        !canvasArtwork?.preferredAnimationUrl.isNullOrBlank() &&
        canvasAspectRatio in 0.05f..0.85f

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
    val animatedChromeTint by animateColorAsState(
        targetValue = ambientPalette.chromeTint,
        animationSpec = InfinityMotion.baseTween(),
        label = "np_chrome_tint",
    )
    val animatedChromeBorder by animateColorAsState(
        targetValue = ambientPalette.chromeBorder,
        animationSpec = InfinityMotion.baseTween(),
        label = "np_chrome_border",
    )
    val animatedBadgeTint by animateColorAsState(
        targetValue = ambientPalette.badgeTint,
        animationSpec = InfinityMotion.baseTween(),
        label = "np_badge_tint",
    )
    val glare = ambientPalette.topGlare
    val topChromeFill = animatedChromeTint.copy(alpha = (0.42f + glare * 0.22f).coerceIn(0.36f, 0.66f))
    val lowerChromeFill = animatedChromeTint.copy(alpha = 0.38f)
    var coverIntrinsicSize by remember(highResArtworkUri) {
        mutableStateOf(androidx.compose.ui.geometry.Size.Unspecified)
    }
    val isLowResStaticCover = !isFullScreenLiveCanvas &&
        coverIntrinsicSize.isSpecified &&
        coverIntrinsicSize.width in 1f..599f

    val progressValue = progress().coerceIn(0f, 1f)
    val resolvedDurationMs = musicViewModel?.duration?.collectAsState()?.value ?: 0L
    val totalTimeMs = song?.duration?.takeIf { it > 0 } ?: resolvedDurationMs.takeIf { it > 0 } ?: 0L
    val baseTimeMs = musicViewModel?.currentPositionMs?.collectAsState()?.value
        ?: (progressValue * totalTimeMs).toLong()
    var liveLyricTimeMs by remember(song?.id) { mutableStateOf(baseTimeMs) }
    LaunchedEffect(isPlaying, showInlineLyricsPeek, lyrics, song?.id) {
        if (!isPlaying) {
            liveLyricTimeMs = musicViewModel?.currentPositionSnapshot() ?: baseTimeMs
            return@LaunchedEffect
        }
        while (true) {
            liveLyricTimeMs = musicViewModel?.currentPositionSnapshot() ?: baseTimeMs
            kotlinx.coroutines.delay(if (showInlineLyricsPeek) 60L else 120L)
        }
    }
    val currentTimeMs = liveLyricTimeMs

    val parsedSyncedLines by produceState(
        initialValue = emptyList<Pair<Long, String>>(),
        lyrics?.wordByWordLyrics,
        lyrics?.syncedLyrics,
    ) {
        val rawWord = lyrics?.wordByWordLyrics?.takeIf { it.isNotBlank() }
        val rawSynced = lyrics?.syncedLyrics?.takeIf { it.isNotBlank() }
        if (rawWord == null && rawSynced == null) {
            value = emptyList()
            return@produceState
        }
        value = withContext(Dispatchers.Default) {
            // Unify word-by-word (JSON or Enhanced LRC) + line-synced so peek/ticker NEVER miss lyrics
            val fromJson = if (rawWord != null && rawWord.trimStart().startsWith("[")) {
                runCatching {
                    chromahub.rhythm.app.util.RhythmLyricsParser.parseWordByWordLyrics(rawWord).mapNotNull { wLine ->
                        val text = buildString {
                            wLine.words.forEachIndexed { idx, w ->
                                append(w.text)
                                val next = wLine.words.getOrNull(idx + 1)
                                if (next != null && !w.isPart && !w.text.endsWith(' ') && !next.text.startsWith(' ')) {
                                    val c = next.text.firstOrNull()
                                    if (c != null && c !in ",.!?;:)]}'\"…") append(' ')
                                }
                            }
                        }.trim()
                        if (text.isNotEmpty()) wLine.lineTimestamp to text else null
                    }
                }.getOrDefault(emptyList())
            } else emptyList()
            if (fromJson.isNotEmpty()) return@withContext fromJson

            val enhancedSrc = when {
                rawWord != null && LyricsParser.hasWordTimestamps(rawWord) -> rawWord
                rawSynced != null && LyricsParser.hasWordTimestamps(rawSynced) -> rawSynced
                else -> null
            }
            if (enhancedSrc != null) {
                val enhanced = runCatching {
                    LyricsParser.parseEnhancedLRC(enhancedSrc)
                        .ifEmpty { LyricsParser.parseSyllableLRC(enhancedSrc) }
                        .mapNotNull { line ->
                            val text = buildString {
                                line.words.forEachIndexed { idx, w ->
                                    append(w.text)
                                    val next = line.words.getOrNull(idx + 1)
                                    if (next != null && !w.isPart && !w.text.endsWith(' ') && !next.text.startsWith(' ')) {
                                        val c = next.text.firstOrNull()
                                        if (c != null && c !in ",.!?;:)]}'\"…") append(' ')
                                    }
                                }
                            }.trim()
                            if (text.isNotEmpty()) line.lineTimestamp to text else null
                        }
                }.getOrDefault(emptyList())
                if (enhanced.isNotEmpty()) return@withContext enhanced
            }

            if (rawSynced != null) {
                return@withContext runCatching {
                    LyricsParser.parseLyrics(rawSynced).map { it.timestamp to it.text }
                }.getOrDefault(emptyList())
            }
            emptyList()
        }
    }
    val plainFallbackLines = remember(lyrics?.plainLyrics) {
        lyrics?.plainLyrics.orEmpty()
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(3)
    }
    val activeLineIndex = remember(parsedSyncedLines, currentTimeMs) {
        if (parsedSyncedLines.isEmpty()) -1
        else parsedSyncedLines.indexOfLast { currentTimeMs >= it.first }
    }
    val prevPeekLyric = when {
        activeLineIndex > 0 -> parsedSyncedLines[activeLineIndex - 1].second
        else -> ""
    }
    val activePeekLyric = when {
        activeLineIndex >= 0 -> parsedSyncedLines[activeLineIndex].second.takeIf { it.isNotBlank() }
        parsedSyncedLines.isNotEmpty() -> parsedSyncedLines.first().second.takeIf { it.isNotBlank() }
        plainFallbackLines.isNotEmpty() -> plainFallbackLines.first()
        else -> null
    }
    val nextPeekLyric = when {
        activeLineIndex + 1 in parsedSyncedLines.indices -> parsedSyncedLines[activeLineIndex + 1].second
        parsedSyncedLines.isEmpty() && plainFallbackLines.size > 1 -> plainFallbackLines[1]
        else -> ""
    }

    val lyricsVisible = showLyricsView && showLyrics
    val lyricsAlign = when (playerLyricsAlignment) {
        "CENTER" -> TextAlign.Center
        "END" -> TextAlign.End
        else -> TextAlign.Start
    }

    val isSpatialTrack = currentPlaybackQuality?.isDolbyAtmosOrSpatial() == true
    val deviceIcon = when {
        location?.id?.startsWith("bt_") == true -> RhythmIcons.BluetoothFilled
        location?.id == "wired_headset" -> RhythmIcons.HeadphonesFilled
        location?.id == "speaker" -> RhythmIcons.SpeakerFilled
        else -> RhythmIcons.Location
    }

    val swipeDismissThresholdPx = with(density) { 108.dp.toPx() }
    val swipeTrackThresholdPx = with(density) { 78.dp.toPx() }
    val dismissFraction = (swipeDismissDragY / (swipeDismissThresholdPx * 2.2f)).coerceIn(0f, 1f)
    val dismissCornerRadius by animateDpAsState(
        targetValue = if (dismissFraction > 0.02f) (28.dp * dismissFraction + 8.dp) else 0.dp,
        animationSpec = spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy,
            stiffness = 500f,
        ),
        label = "np_dismiss_corner",
    )
    val safeDismissCorner = dismissCornerRadius.coerceAtLeast(0.dp)

    CompositionLocalProvider(LocalInfinityHazeState provides playerHazeState) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = 1f - dismissFraction * 0.055f
                    scaleX = s
                    scaleY = s
                    translationY = swipeDismissDragY * 0.42f
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && dismissFraction > 0.05f) {
                        val r = dismissFraction * 8f * this.density
                        renderEffect = RenderEffect.createBlurEffect(r, r, Shader.TileMode.CLAMP).asComposeRenderEffect()
                    } else {
                        renderEffect = null
                    }
                }
                .clip(RoundedCornerShape(topStart = safeDismissCorner, topEnd = safeDismissCorner))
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
            // === Shared Live Blur Source (Ambient Backdrop + Actual Artwork / Canvas behind chrome) ===
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = playerHazeState),
            ) {
                // Layer 1: Living 4x4 AGSL Ambient Backdrop
                InfinityLivingAmbientBackdrop(
                    palette = ambientPalette,
                    running = isPlaying || lyricsVisible,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.08f),
                                0.52f to Color.Black.copy(alpha = if (lyricsVisible) 0.28f else 0.14f),
                                1f to Color.Black.copy(alpha = 0.42f),
                            )
                        ),
                )

                // Layer 2: Artwork / Live Animated Cover (flush at y=0, direct DstIn dissolve)
                AnimatedVisibility(
                    visible = !lyricsVisible,
                    enter = fadeIn(InfinityMotion.baseTween()),
                    exit = fadeOut(InfinityMotion.fastTween()),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .then(
                            when {
                                isFullScreenLiveCanvas -> Modifier.fillMaxHeight()
                                isLowResStaticCover -> Modifier.aspectRatio(1f)
                                else -> Modifier.fillMaxHeight(0.62f)
                            }
                        ),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clipToBounds()
                            .then(
                                if (isCleanFullScreenMode) {
                                    Modifier.clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                    ) {
                                        performInfinityHaptic(view, InfinityHapticKind.TICK)
                                        isCleanFullScreenMode = false
                                    }
                                } else Modifier
                            )
                            .then(
                                if (gesturePlayerSwipeTracks) {
                                    Modifier.pointerInput(song?.id) {
                                        detectHorizontalDragGestures(
                                            onDragEnd = {
                                                when {
                                                    horizontalSwipeOffset < -swipeTrackThresholdPx -> {
                                                        trackSwitchDirection = 1
                                                        performInfinityHaptic(view, InfinityHapticKind.CONFIRM)
                                                        onSkipNext()
                                                    }
                                                    horizontalSwipeOffset > swipeTrackThresholdPx -> {
                                                        trackSwitchDirection = -1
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
                                compositingStrategy = if (isFullScreenLiveCanvas) {
                                    CompositingStrategy.Auto
                                } else {
                                    CompositingStrategy.Offscreen
                                }
                            }
                            .drawWithContent {
                                drawContent()
                                if (!isFullScreenLiveCanvas) {
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            0.0f to Color.Black,
                                            0.54f to Color.Black,
                                            0.78f to Color.Black.copy(alpha = 0.44f),
                                            0.97f to Color.Transparent,
                                            1.0f to Color.Transparent,
                                        ),
                                        blendMode = BlendMode.DstIn,
                                    )
                                } else {
                                    // Bottom legibility scrim over portrait full-screen live artwork
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            0.0f to Color.Black.copy(alpha = 0.18f),
                                            0.44f to Color.Transparent,
                                            0.68f to Color.Black.copy(alpha = 0.42f),
                                            1.0f to Color.Black.copy(alpha = 0.78f),
                                        ),
                                    )
                                }
                            },
                    ) {
                        // Animated modern track switch for static cover art (flush top-center crop, zero flat bands)
                        AnimatedContent(
                            targetState = highResArtworkUri to song?.title,
                            transitionSpec = {
                                val sign = if (trackSwitchDirection >= 0) 1 else -1
                                (fadeIn(tween(340, easing = InfinityMotion.EasePhysical)) +
                                    slideInHorizontally(tween(360, easing = InfinityMotion.EasePhysical)) { (it * 0.08f * sign).toInt() } +
                                    scaleIn(initialScale = 0.96f, animationSpec = tween(360))) togetherWith
                                    (fadeOut(tween(240, easing = InfinityMotion.EaseExit)) +
                                        slideOutHorizontally(tween(240)) { (-it * 0.08f * sign).toInt() } +
                                        scaleOut(targetScale = 1.03f, animationSpec = tween(240)))
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    translationX = (horizontalSwipeOffset * 0.22f).coerceIn(-84f, 84f)
                                },
                            label = "np_art_switch",
                        ) { (artUri, artTitle) ->
                            if (artUri != null) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(artUri)
                                        .size(Size.ORIGINAL)
                                        .precision(Precision.INEXACT)
                                        .crossfade(260)
                                        .build(),
                                    contentDescription = artTitle,
                                    contentScale = ContentScale.Crop,
                                    alignment = Alignment.TopCenter,
                                    onSuccess = { state ->
                                        coverIntrinsicSize = state.painter.intrinsicSize
                                    },
                                    onError = {
                                        if (!artLoadFailed && song?.artworkUri != null && artUri != song.artworkUri) {
                                            artLoadFailed = true
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                M3ImageUtils.TrackImage(
                                    imageUrl = null,
                                    trackName = artTitle,
                                    applyExpressiveShape = false,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }

                        if (appleCanvasEnabled && canvasArtwork?.preferredAnimationUrl != null) {
                            CanvasArtworkPlayer(
                                primaryUrl = canvasArtwork.animated,
                                fallbackUrl = canvasArtwork.videoUrl,
                                isPlaying = isPlaying,
                                alwaysPlay = true,
                                onAspectRatioResolved = { ratio ->
                                    canvasAspectRatio = ratio
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        // Adaptive top glare scrim
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Black.copy(alpha = 0.20f + glare * 0.32f),
                                        1f to Color.Transparent,
                                    )
                                ),
                        )
                    }
                }
            }

            // Tap-anywhere restore overlay when Full-Screen Hide-UI mode is active
            if (isCleanFullScreenMode && !lyricsVisible) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            performInfinityHaptic(view, InfinityHapticKind.TICK)
                            isCleanFullScreenMode = false
                        },
                )
            }

            // === Layer 3: Centered Immersive Controls & Chrome ===
            AnimatedVisibility(
                visible = !isCleanFullScreenMode || lyricsVisible,
                enter = fadeIn(InfinityMotion.baseTween()),
                exit = fadeOut(InfinityMotion.fastTween()),
                modifier = Modifier.fillMaxSize(),
            ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                if (lyricsVisible) {
                    // Full-screen synced lyrics top header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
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
                            OxytocinBlurAnimatedText(
                                text = song?.title ?: stringResource(R.string.unknown_track),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                textAlign = TextAlign.Start,
                                direction = trackSwitchDirection,
                            )
                            OxytocinBlurAnimatedText(
                                text = song?.artist ?: stringResource(R.string.unknown_artist),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.74f),
                                textAlign = TextAlign.Start,
                                direction = trackSwitchDirection,
                            )
                        }
                        OxytocinGlassCircle(
                            size = 40.dp,
                            fillColor = topChromeFill,
                            borderColor = animatedChromeBorder,
                            useLiveBlur = true,
                            onClick = {
                                showFullMenuOptions = false
                                showQuickActions = true
                            },
                        ) {
                            OxytocinIcons.Menu3Bars(
                                modifier = Modifier.size(19.dp),
                                tint = Color.White,
                            )
                        }
                        OxytocinGlassCircle(
                            size = 40.dp,
                            fillColor = topChromeFill,
                            borderColor = animatedChromeBorder,
                            useLiveBlur = true,
                            onClick = onToggleLyrics,
                        ) {
                            Icon(
                                imageVector = RhythmIcons.Navigation.KeyboardArrowDown,
                                contentDescription = "Back to cover",
                                tint = Color.White,
                                modifier = Modifier.size(21.dp),
                            )
                        }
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
                        edgeFadeColor = Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                } else {
                    // Minimal top chrome: collapse chevron LEFT + 3-bar menu RIGHT ONLY (no top album pill!)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        OxytocinGlassCircle(
                            size = 42.dp,
                            fillColor = topChromeFill,
                            borderColor = animatedChromeBorder,
                            useLiveBlur = true,
                            onClick = onBack,
                        ) {
                            Icon(
                                imageVector = RhythmIcons.Navigation.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        OxytocinGlassCircle(
                            size = 42.dp,
                            fillColor = topChromeFill,
                            borderColor = animatedChromeBorder,
                            useLiveBlur = true,
                            onClick = {
                                showFullMenuOptions = false
                                showQuickActions = true
                            },
                        ) {
                            OxytocinIcons.Menu3Bars(
                                modifier = Modifier.size(20.dp),
                                tint = Color.White,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    // Sleek floating frosted glass inline 3-line lyrics peek card (tap for full lyrics)
                    AnimatedVisibility(
                        visible = showInlineLyricsPeek,
                        enter = expandVertically(InfinityMotion.tactileSpring()) + fadeIn(InfinityMotion.fastTween()),
                        exit = shrinkVertically(InfinityMotion.fastTween()) + fadeOut(InfinityMotion.fastTween()),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 10.dp),
                    ) {
                        InfinitySurface(
                            variant = InfinitySurfaceVariant.CARD,
                            shape = RoundedCornerShape(24.dp),
                            customTint = animatedChromeTint.copy(alpha = 0.50f),
                            borderWidth = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                                    showInlineLyricsPeek = false
                                    onToggleLyrics()
                                }
                                .pointerInput(Unit) {
                                    detectVerticalDragGestures { _, drag ->
                                        if (drag > 16f) {
                                            showInlineLyricsPeek = false
                                        }
                                    }
                                },
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                if (prevPeekLyric.isNotBlank()) {
                                    Text(
                                        text = prevPeekLyric,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 12.5.sp,
                                        ),
                                        color = Color.White.copy(alpha = 0.45f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                                OxytocinBlurAnimatedText(
                                    text = activePeekLyric
                                        ?: if (lyrics?.hasLyrics() == true) "Listening for synced line…" else "Tap to add or load lyrics",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 16.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.2).sp,
                                    ),
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    durationMs = 200,
                                )
                                if (nextPeekLyric.isNotBlank()) {
                                    Text(
                                        text = nextPeekLyric,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 12.5.sp,
                                        ),
                                        color = Color.White.copy(alpha = 0.50f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                                Row(
                                    modifier = Modifier.padding(top = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "Full lyrics",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = Color.White.copy(alpha = 0.62f),
                                    )
                                    Icon(
                                        imageVector = MaterialSymbolIcon("chevron_right"),
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.62f),
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }
                        }
                    }

                    // === CENTERED Tidal-Style Quality Badge ABOVE Song Title & Artist ===
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 26.dp)
                            .padding(bottom = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (playerShowAudioQualityBadges && currentPlaybackQuality != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                modifier = Modifier.padding(bottom = 2.dp),
                            ) {
                                OxytocinAudioQualityBadge(
                                    qualityInfo = currentPlaybackQuality,
                                    backdropTint = animatedBadgeTint,
                                    borderColor = Color.Transparent,
                                    useLiveBlur = playerQualityPillBlur,
                                    hazeState = playerHazeState,
                                    onClick = {
                                        performInfinityHaptic(view, InfinityHapticKind.TICK)
                                        showSpatialStageSheet = true
                                    },
                                )
                                if (isSpatialTrack) {
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.14f), CircleShape)
                                            .clickable {
                                                performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                                                showSpatialStageSheet = true
                                            }
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = MaterialSymbolIcon("surround_sound", filled = true),
                                            contentDescription = "3D Stage",
                                            tint = Color.White.copy(alpha = 0.92f),
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Text(
                                            text = "3D Stage",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            color = Color.White.copy(alpha = 0.92f),
                                        )
                                    }
                                }
                            }
                        }

                        OxytocinBlurAnimatedText(
                            text = song?.title ?: stringResource(R.string.unknown_track),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 24.sp,
                                lineHeight = 30.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp,
                            ),
                            color = Color.White,
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                            direction = trackSwitchDirection,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                                    onSongInfoClick()
                                },
                        )
                        OxytocinBlurAnimatedText(
                            text = song?.artist ?: stringResource(R.string.unknown_artist),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = (-0.1).sp,
                            ),
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                            direction = trackSwitchDirection,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                                    onShowArtist()
                                },
                        )
                    }
                }

                // === Centered Transport Deck (Seek Bar + Soft Rounded Controls) ===
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val shuffleBounce by animateFloatAsState(
                            targetValue = if (isShuffleEnabled) 1.08f else 1f,
                            animationSpec = spring(dampingRatio = 0.45f, stiffness = 460f),
                            label = "np_shuffle_bounce",
                        )
                        val shuffleTilt by animateFloatAsState(
                            targetValue = if (shufflePopTrigger % 2 == 1) -12f else 0f,
                            animationSpec = spring(dampingRatio = 0.42f, stiffness = 360f),
                            label = "np_shuffle_tilt",
                        )
                        LaunchedEffect(shufflePopTrigger) {
                            if (shufflePopTrigger % 2 == 1) {
                                kotlinx.coroutines.delay(140L)
                                shufflePopTrigger += 1
                            }
                        }
                        val shuffleFill by androidx.compose.animation.animateColorAsState(
                            targetValue = if (isShuffleEnabled) Color.White.copy(alpha = 0.24f) else lowerChromeFill.copy(alpha = 0.22f),
                            animationSpec = InfinityMotion.fastTween(),
                            label = "np_shuffle_fill",
                        )
                        val shuffleTint by androidx.compose.animation.animateColorAsState(
                            targetValue = if (isShuffleEnabled) Color.White else Color.White.copy(alpha = 0.68f),
                            animationSpec = InfinityMotion.fastTween(),
                            label = "np_shuffle_tint",
                        )
                        OxytocinGlassCircle(
                            size = 46.dp,
                            fillColor = shuffleFill,
                            borderColor = if (isShuffleEnabled) Color.White.copy(alpha = 0.26f) else Color.Transparent,
                            useLiveBlur = true,
                            onClick = {
                                performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                                shufflePopTrigger = if (shufflePopTrigger % 2 == 0) shufflePopTrigger + 1 else shufflePopTrigger + 2
                                onToggleShuffle()
                            },
                        ) {
                            Icon(
                                imageVector = RhythmIcons.Player.Shuffle,
                                contentDescription = "Shuffle",
                                tint = shuffleTint,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer {
                                        scaleX = shuffleBounce
                                        scaleY = shuffleBounce
                                        rotationZ = shuffleTilt
                                    },
                            )
                        }

                        OxytocinGlassCircle(
                            size = 58.dp,
                            fillColor = lowerChromeFill,
                            borderColor = animatedChromeBorder.copy(alpha = 0.18f),
                            useLiveBlur = true,
                            onClick = {
                                trackSwitchDirection = -1
                                if (displayIsPlaying) switchLatchActive = true
                                onSkipPrevious()
                            },
                        ) {
                            OxytocinIcons.SkipPrevious(
                                modifier = Modifier.size(28.dp),
                                tint = Color.White,
                            )
                        }

                        val playCorner by animateDpAsState(
                            targetValue = if (displayIsPlaying) 26.dp else 38.dp,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                            label = "np_play_corner",
                        )
                        val safePlayCorner = playCorner.coerceAtLeast(0.dp)
                        val playSrc = remember { MutableInteractionSource() }
                        val playPressed by playSrc.collectIsPressedAsState()
                        val playScale by animateFloatAsState(
                            targetValue = if (playPressed) 0.91f else 1f,
                            animationSpec = spring(dampingRatio = 0.62f, stiffness = 500f),
                            label = "np_play_scale",
                        )
                        val playFill = lerp(Color.White.copy(alpha = 0.94f), animatedAccent, 0.16f)
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .graphicsLayer {
                                    scaleX = playScale
                                    scaleY = playScale
                                }
                                .clip(RoundedCornerShape(safePlayCorner))
                                .background(playFill, RoundedCornerShape(safePlayCorner))
                                .clickable(interactionSource = playSrc, indication = null) {
                                    performInfinityHaptic(view, InfinityHapticKind.CONFIRM)
                                    switchLatchActive = false
                                    displayIsPlaying = !displayIsPlaying
                                    onPlayPause()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isMediaLoading && !isSeeking && !switchLatchActive) {
                                InfinitySpinner(
                                    modifier = Modifier.size(26.dp),
                                    color = Color(0xFF101218),
                                    trackColor = Color(0xFF101218).copy(alpha = 0.2f),
                                )
                            } else {
                                OxytocinIcons.PlayPauseMorph(
                                    isPlaying = displayIsPlaying,
                                    modifier = Modifier.size(32.dp),
                                    tint = Color(0xFF101218),
                                )
                            }
                        }

                        OxytocinGlassCircle(
                            size = 58.dp,
                            fillColor = lowerChromeFill,
                            borderColor = animatedChromeBorder.copy(alpha = 0.18f),
                            useLiveBlur = true,
                            onClick = {
                                trackSwitchDirection = 1
                                if (displayIsPlaying) switchLatchActive = true
                                onSkipNext()
                            },
                        ) {
                            OxytocinIcons.SkipNext(
                                modifier = Modifier.size(28.dp),
                                tint = Color.White,
                            )
                        }

                        val repeatSpin by animateFloatAsState(
                            targetValue = repeatSpinTarget,
                            animationSpec = spring(dampingRatio = 0.62f, stiffness = 360f),
                            label = "np_repeat_spin",
                        )
                        val repeatFill by androidx.compose.animation.animateColorAsState(
                            targetValue = if (repeatMode != 0) Color.White.copy(alpha = 0.24f) else lowerChromeFill.copy(alpha = 0.22f),
                            animationSpec = InfinityMotion.fastTween(),
                            label = "np_repeat_fill",
                        )
                        val repeatTint by androidx.compose.animation.animateColorAsState(
                            targetValue = if (repeatMode != 0) Color.White else Color.White.copy(alpha = 0.68f),
                            animationSpec = InfinityMotion.fastTween(),
                            label = "np_repeat_tint",
                        )
                        OxytocinGlassCircle(
                            size = 46.dp,
                            fillColor = repeatFill,
                            borderColor = if (repeatMode != 0) Color.White.copy(alpha = 0.26f) else Color.Transparent,
                            useLiveBlur = true,
                            onClick = {
                                performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                                repeatSpinTarget += 180f
                                onToggleRepeat()
                            },
                        ) {
                            AnimatedContent(
                                targetState = repeatMode == Player.REPEAT_MODE_ONE,
                                transitionSpec = {
                                    (fadeIn(InfinityMotion.fastTween()) + scaleIn(initialScale = 0.65f, animationSpec = InfinityMotion.tactileSpring())) togetherWith
                                        (fadeOut(InfinityMotion.fastTween()) + scaleOut(targetScale = 0.65f))
                                },
                                label = "np_repeat_morph",
                            ) { isOne ->
                                Icon(
                                    imageVector = if (isOne) RhythmIcons.Player.RepeatOne else RhythmIcons.Player.Repeat,
                                    contentDescription = "Repeat",
                                    tint = repeatTint,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .graphicsLayer { rotationZ = repeatSpin },
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // === Single 2-Stage Bottom Lyrics Handle (drag up = inline 3-line strip, tap = full lyrics) ===
                var handleDragAccum by remember { mutableFloatStateOf(0f) }
                InfinitySurface(
                    variant = InfinitySurfaceVariant.PILL,
                    shape = CircleShape,
                    customTint = animatedChromeTint.copy(alpha = if (showInlineLyricsPeek) 0.56f else 0.44f),
                    borderWidth = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 14.dp)
                        .height(48.dp)
                        .pointerInput(lyricsVisible, showLyrics) {
                            if (lyricsVisible || !showLyrics) return@pointerInput
                            detectVerticalDragGestures(
                                onDragStart = { handleDragAccum = 0f },
                                onDragEnd = {
                                    if (handleDragAccum < -36f) {
                                        performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                                        showInlineLyricsPeek = true
                                    } else if (handleDragAccum > 36f) {
                                        showInlineLyricsPeek = false
                                    }
                                    handleDragAccum = 0f
                                },
                                onDragCancel = { handleDragAccum = 0f },
                                onVerticalDrag = { change, amount ->
                                    change.consume()
                                    handleDragAccum += amount
                                },
                            )
                        }
                        .clickable {
                            performInfinityHaptic(view, InfinityHapticKind.TICK)
                            if (lyricsVisible || !showLyrics) {
                                onQueueClick()
                            } else {
                                showInlineLyricsPeek = false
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
                            OxytocinIcons.Lyrics(
                                modifier = Modifier.size(18.dp),
                                tint = if (activePeekLyric != null) Color.White else Color.White.copy(alpha = 0.72f),
                            )
                            MochyMiniLyricsTicker(
                                text = activePeekLyric ?: if (lyrics?.hasLyrics() == true) "Pull to peek · Tap for lyrics" else "Lyrics",
                                isActiveLyric = activePeekLyric != null,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Icon(
                            imageVector = MaterialSymbolIcon("expand_less"),
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.62f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            }

            // === Layer 4: 2-Tier 3-Bar Menu Sheet (Essentials first -> Expandable Full Options) ===
            AnimatedVisibility(
                visible = showQuickActions,
                enter = fadeIn(InfinityMotion.fastTween()),
                exit = fadeOut(InfinityMotion.fastTween()),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.42f))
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
                    shape = RoundedCornerShape(32.dp),
                    customTint = animatedChromeTint.copy(alpha = 0.58f),
                    borderWidth = 0.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .size(width = 36.dp, height = 4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.26f), CircleShape),
                        )

                        // Hidden album shortcut sits cleanly at top of the 3-bar menu
                        val albumName = song?.album
                        if (!albumName.isNullOrBlank() && !albumName.equals("<unknown>", ignoreCase = true)) {
                            val albumRowShape = RoundedCornerShape(20.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(albumRowShape)
                                    .background(Color.White.copy(alpha = 0.09f), albumRowShape)
                                    .oxytocinGlassSheen(shape = albumRowShape, subtle = true)
                                    .clickable {
                                        showQuickActions = false
                                        performInfinityHaptic(view, InfinityHapticKind.TICK)
                                        onShowAlbumBottomSheet()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                M3ImageUtils.TrackImage(
                                    imageUrl = song.artworkUri,
                                    trackName = song.album,
                                    shape = RoundedCornerShape(12.dp),
                                    applyExpressiveShape = false,
                                    modifier = Modifier.size(40.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = song.album,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "Open album",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.58f),
                                    )
                                }
                                Icon(
                                    imageVector = MaterialSymbolIcon("chevron_right"),
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.55f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        // Quick Full-Screen (Hide UI) pill inside 3-bar menu
                        val fullScreenShape = RoundedCornerShape(20.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(fullScreenShape)
                                .background(Color.White.copy(alpha = 0.09f), fullScreenShape)
                                .oxytocinGlassSheen(shape = fullScreenShape, subtle = true)
                                .clickable {
                                    performInfinityHaptic(view, InfinityHapticKind.CONFIRM)
                                    showQuickActions = false
                                    isCleanFullScreenMode = true
                                }
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = MaterialSymbolIcon("fullscreen", filled = true),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(19.dp),
                            )
                            Text(
                                text = "Full-Screen · Hide UI",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "Tap cover to restore",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.54f),
                            )
                        }

                        // Tier 1: Essentials (Like thumbs-up, Queue, FX/Speed, Output)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OxytocinMenuTile(
                                label = if (isFavorite) "Liked" else "Like",
                                active = isFavorite,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    performInfinityHaptic(view, InfinityHapticKind.CONFIRM)
                                    onToggleFavorite()
                                },
                            ) { tint ->
                                OxytocinIcons.Like(
                                    liked = isFavorite,
                                    modifier = Modifier.size(20.dp),
                                    tint = tint,
                                )
                            }
                            QuickActionTile(
                                icon = RhythmIcons.Queue,
                                label = "Queue",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showQuickActions = false
                                    onQueueClick()
                                },
                            )
                            QuickActionTile(
                                icon = MaterialSymbolIcon("speed", filled = spaceEffectsActive),
                                label = if (spaceEffectsActive) "FX On" else "Space FX",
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
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            QuickActionTile(
                                icon = MaterialSymbolIcon("surround_sound", filled = true),
                                label = "3D Stage",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showQuickActions = false
                                    showSpatialStageSheet = true
                                },
                            )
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
                                label = "Quality",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    showQuickActions = false
                                    showPlaybackQualitySheet = true
                                },
                            )
                            QuickActionTile(
                                icon = MaterialSymbolIcon(if (showFullMenuOptions) "expand_less" else "expand_more"),
                                label = if (showFullMenuOptions) "Less" else "Full Menu",
                                active = showFullMenuOptions,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                                    showFullMenuOptions = !showFullMenuOptions
                                },
                            )
                        }

                        // Tier 2: Expandable Full Options
                        AnimatedVisibility(
                            visible = showFullMenuOptions,
                            enter = expandVertically(InfinityMotion.tactileSpring()) + fadeIn(InfinityMotion.fastTween()),
                            exit = shrinkVertically(InfinityMotion.fastTween()) + fadeOut(InfinityMotion.fastTween()),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    QuickActionTile(
                                        icon = MaterialSymbolIcon("equalizer"),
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
                                        icon = MaterialSymbolIcon("tune"),
                                        label = "Pitch",
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            showQuickActions = false
                                            onPlaybackPitch()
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
                                        icon = MaterialSymbolIcon("share"),
                                        label = "Share",
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            showQuickActions = false
                                            onShareFile()
                                        },
                                    )
                                    QuickActionTile(
                                        icon = MaterialSymbolIcon("info"),
                                        label = "Song Info",
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            showQuickActions = false
                                            onSongInfoClick()
                                        },
                                    )
                                    QuickActionTile(
                                        icon = MaterialSymbolIcon("bookmark"),
                                        label = "Bookmarks",
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            showQuickActions = false
                                            onShowBookmarks()
                                        },
                                    )
                                    QuickActionTile(
                                        icon = MaterialSymbolIcon("settings"),
                                        label = "Settings",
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
        }
    }

    if (showSpatialStageSheet) {
        OxytocinSpatialStageSheet(
            qualityInfo = currentPlaybackQuality,
            onDismiss = { showSpatialStageSheet = false },
        )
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
            val hdr = LocalOxytocinHdrConfig.current
            val scrubberFill = if (hdr.uiHdrActive) {
                Color.White.toOxytocinHdrColor(gain = hdr.uiAccentHdrGain, config = hdr)
            } else {
                Color.White
            }
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(clamped)
                    .clip(CircleShape)
                    .background(scrubberFill),
            )
        }
    }
}

@Composable
private fun OxytocinGlassCircle(
    size: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fillColor: Color = Color.White.copy(alpha = 0.14f),
    borderColor: Color = Color.White.copy(alpha = 0.16f),
    useLiveBlur: Boolean = false,
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    val src = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        targetValue = fillColor,
        animationSpec = InfinityMotion.fastTween(),
        label = "oxy_glass_btn_bg",
    )
    if (useLiveBlur) {
        InfinitySurface(
            variant = InfinitySurfaceVariant.PILL,
            shape = CircleShape,
            customTint = bg,
            borderWidth = 0.dp,
            modifier = modifier
                .size(size)
                .infinityPress(src, pressedScale = 0.89f)
                .clickable(interactionSource = src, indication = null) {
                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                    onClick()
                },
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                content()
            }
        }
    } else {
        Box(
            modifier = modifier
                .size(size)
                .infinityPress(src, pressedScale = 0.89f)
                .clip(CircleShape)
                .background(bg, CircleShape)
                .clickable(interactionSource = src, indication = null) {
                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                    onClick()
                },
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
private fun OxytocinMenuTile(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    iconContent: @Composable (Color) -> Unit,
) {
    val palette = InfinityTokens.palette()
    val src = remember { MutableInteractionSource() }
    val tileShape = RoundedCornerShape(22.dp)
    val tint = if (active) palette.accent else Color.White
    Column(
        modifier = modifier
            .infinityPress(src)
            .clip(tileShape)
            .background(
                if (active) palette.accent.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.095f),
                tileShape,
            )
            .oxytocinGlassSheen(shape = tileShape, subtle = true)
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(vertical = 13.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
            iconContent(tint)
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
            fontWeight = FontWeight.SemiBold,
            color = if (active) Color.White else Color.White.copy(alpha = 0.90f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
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
    val tileShape = RoundedCornerShape(22.dp)
    Column(
        modifier = modifier
            .infinityPress(src)
            .clip(tileShape)
            .background(
                if (active) palette.accent.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.095f),
                tileShape,
            )
            .oxytocinGlassSheen(shape = tileShape, subtle = true)
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(vertical = 13.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        InfinityIconBadge(
            icon = icon,
            size = 32.dp,
            iconSize = 19.dp,
            tint = if (active) palette.accent else Color.White,
            containerColor = Color.Transparent,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
            fontWeight = FontWeight.SemiBold,
            color = if (active) Color.White else Color.White.copy(alpha = 0.90f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
