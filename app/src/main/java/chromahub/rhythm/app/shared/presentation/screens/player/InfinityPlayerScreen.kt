/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.screens.player

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import chromahub.rhythm.app.shared.presentation.components.AudioQualityIcon
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.PlaybackQualityBottomSheet
import chromahub.rhythm.app.shared.presentation.components.common.AutoScrollingTextOnDemand
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.shared.presentation.components.lyrics.RhythmPlayerLyricsPanel
import chromahub.rhythm.app.shared.presentation.components.player.AmbientBackdrop
import chromahub.rhythm.app.shared.presentation.components.player.CanvasArtworkPlayer
import chromahub.rhythm.app.shared.presentation.components.player.PlayerArtworkColorPolicy
import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonSize
import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonTone
import chromahub.rhythm.app.shared.presentation.infinity.InfinityColors
import chromahub.rhythm.app.shared.presentation.infinity.InfinityIconPill
import chromahub.rhythm.app.shared.presentation.infinity.InfinityMotion
import chromahub.rhythm.app.shared.presentation.infinity.InfinityPillButton
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySlider
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurface
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurfaceVariant
import chromahub.rhythm.app.shared.presentation.infinity.InfinityTokens
import chromahub.rhythm.app.shared.presentation.infinity.LocalInfinityHazeState
import chromahub.rhythm.app.shared.presentation.infinity.infinityPress
import chromahub.rhythm.app.shared.presentation.screens.settings.AudioRoutingDialog
import chromahub.rhythm.app.util.HapticType
import chromahub.rhythm.app.util.HapticUtils
import chromahub.rhythm.app.util.ImageUtils
import chromahub.rhythm.app.util.M3ImageUtils
import coil.compose.AsyncImage
import coil.request.ImageRequest
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Full-screen Infinity UI player surface featuring live ambient artwork backdrop,
 * Haze-blurred frosted pills, tactile transport controls, inline lyrics switch,
 * and unified bottom utility pill dock.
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
    var swipeDismissDragY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        onVisibleBottomButtonsChange(
            setOf("LYRICS", "SPEED", "QUEUE", "DEVICE", "FAVORITE")
        )
    }

    val artworkColor by produceState<Color?>(null, song?.artworkUri, playerAmbientBackdropEnabled) {
        val artworkUri = song?.artworkUri ?: return@produceState
        if (!playerAmbientBackdropEnabled) return@produceState
        value = withContext(Dispatchers.IO) {
            runCatching {
                val bitmap = ImageUtils.loadArtworkBitmap(context, artworkUri, 48)
                    ?: return@runCatching null
                PlayerArtworkColorPolicy.computeAverageColor(bitmap).first
            }.getOrNull()
        }
    }

    val progressValue = progress().coerceIn(0f, 1f)
    val resolvedDurationMs = musicViewModel?.duration?.collectAsState()?.value ?: 0L
    val totalTimeMs = song?.duration?.takeIf { it > 0 } ?: resolvedDurationMs.takeIf { it > 0 } ?: 0L
    val currentTimeMs = musicViewModel?.currentPositionMs?.collectAsState()?.value
        ?: (progressValue * totalTimeMs).toLong()

    val lyricsVisible = showLyricsView && showLyrics
    val lyricsAlign = when (playerLyricsAlignment) {
        "START" -> TextAlign.Start
        "END" -> TextAlign.End
        else -> TextAlign.Center
    }

    val artworkScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.94f,
        animationSpec = InfinityMotion.springSpec(),
        label = "inf_artwork_scale",
    )
    val artworkCornerRadius by animateDpAsState(
        targetValue = if (isPlaying) 22.dp else 26.dp,
        animationSpec = InfinityMotion.springSpec(),
        label = "inf_artwork_radius",
    )
    val playCornerRadius by animateDpAsState(
        targetValue = if (isPlaying) 22.dp else 34.dp,
        animationSpec = InfinityMotion.springSpec(),
        label = "inf_play_radius",
    )

    val swipeDismissThresholdPx = with(density) { 110.dp.toPx() }
    val swipeTrackThresholdPx = with(density) { 80.dp.toPx() }

    val deviceIcon = when {
        location?.id?.startsWith("bt_") == true -> RhythmIcons.BluetoothFilled
        location?.id == "wired_headset" -> RhythmIcons.HeadphonesFilled
        location?.id == "speaker" -> RhythmIcons.SpeakerFilled
        else -> RhythmIcons.Location
    }

    CompositionLocalProvider(LocalInfinityHazeState provides playerHazeState) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(palette.background)
                .then(
                    if (swipeToDismissEnabled) {
                        Modifier.pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (swipeDismissDragY > swipeDismissThresholdPx) {
                                        HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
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
            // Haze source backdrop layer (ambient color glow + soft blurred album art)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = playerHazeState),
            ) {
                AmbientBackdrop(
                    artworkUri = if (playerAmbientBackdropEnabled) song?.artworkUri else null,
                    accentColor = artworkColor ?: palette.primary,
                    intensity = playerAmbientBackdropIntensity,
                    baseColor = palette.background,
                    blurAlpha = if (playerAmbientBackdropEnabled) 1f else 0.35f,
                    animateMotion = isPlaying && playerAmbientBackdropEnabled,
                    modifier = Modifier.fillMaxSize(),
                )
                if (playerAmbientBackdropEnabled && song?.artworkUri != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(song.artworkUri)
                            .crossfade(250)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(64.dp)
                            .graphicsLayer {
                                alpha = if (palette.isDark) 0.28f else 0.16f
                                scaleX = 1.15f
                                scaleY = 1.15f
                            },
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    palette.background.copy(alpha = 0.25f),
                                    palette.background.copy(alpha = 0.55f),
                                    palette.background.copy(alpha = 0.88f),
                                )
                            )
                        ),
                )
            }

            // Foreground interactive controls overlay
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Top bar: back pill, compact album label, relocated utility action capsule
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    InfinityIconPill(
                        icon = RhythmIcons.Navigation.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.cd_back),
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                            onBack()
                        },
                        size = 40.dp,
                        iconSize = 22.dp,
                    )

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        val albumLabel = song?.album?.takeIf { it.isNotBlank() }
                        if (albumLabel != null) {
                            Text(
                                text = albumLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = palette.foreground.copy(alpha = 0.78f),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                        onShowAlbumBottomSheet()
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                            )
                        }
                    }

                    InfinitySurface(
                        variant = InfinitySurfaceVariant.PILL,
                        shape = CircleShape,
                        strongBorder = true,
                        modifier = Modifier.height(40.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            InfinityTopActionIcon(
                                icon = RhythmIcons.Player.Lyrics,
                                contentDescription = stringResource(R.string.expressiveplayerscreen_lyrics),
                                active = showLyricsView,
                                enabled = showLyrics,
                                onClick = {
                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                    onToggleLyrics()
                                },
                            )
                            InfinityTopActionIcon(
                                icon = MaterialSymbolIcon("speed", filled = spaceEffectsActive),
                                contentDescription = "Speed, Pitch & Space",
                                active = spaceEffectsActive,
                                onClick = {
                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                    onPlaybackSpeed()
                                },
                            )
                            InfinityTopActionIcon(
                                icon = deviceIcon,
                                contentDescription = stringResource(R.string.expressiveplayerscreen_device),
                                onClick = {
                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                    onDeviceClick()
                                },
                            )
                            InfinityTopActionIcon(
                                icon = RhythmIcons.Queue,
                                contentDescription = stringResource(R.string.bottomsheet_queue),
                                onClick = {
                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                    onQueueClick()
                                },
                            )
                            InfinityTopActionIcon(
                                icon = RhythmIcons.More,
                                contentDescription = stringResource(R.string.expressiveplayerscreen_more),
                                onClick = {
                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.MEDIUM)
                                    onMoreClick()
                                },
                            )
                        }
                    }
                }

                // Center Artwork / Synced Lyrics Stage
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val isCompactHeight = maxHeight < 280.dp
                    var horizontalSwipeOffset by remember { mutableFloatStateOf(0f) }

                    AnimatedContent(
                        targetState = lyricsVisible,
                        transitionSpec = {
                            (fadeIn(InfinityMotion.baseTween()) + slideInVertically { it / 8 }) togetherWith
                                (fadeOut(InfinityMotion.fastTween()) + slideOutVertically { -it / 8 })
                        },
                        label = "inf_player_center_mode",
                        modifier = Modifier.fillMaxSize(),
                    ) { showLyricsNow ->
                        if (showLyricsNow) {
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
                                textSizeMultiplier = playerLyricsTextSize,
                                onRetryLyrics = onRetryLyrics,
                                onShowLyricsEditor = onShowLyricsEditor,
                                showTranslation = showLyricsTranslation,
                                showRomanization = showLyricsRomanization,
                                textAlignment = lyricsAlign,
                                textColor = palette.foreground.copy(alpha = 0.72f),
                                subtitleColor = palette.mutedForeground,
                                activeColor = if (palette.isDark) Color.White else palette.foreground,
                                onNavigateToLyricsSettings = onNavigateToLyricsSettings,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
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
                                                                HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                                                                onSkipNext()
                                                            }
                                                            horizontalSwipeOffset > swipeTrackThresholdPx -> {
                                                                HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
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
                                contentAlignment = Alignment.Center,
                            ) {
                                val artShape = RoundedCornerShape(artworkCornerRadius)
                                val sizeFactor = if (isCompactHeight) 0.78f else 0.88f
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(sizeFactor)
                                        .widthIn(max = 380.dp)
                                        .aspectRatio(1f)
                                        .graphicsLayer {
                                            scaleX = artworkScale
                                            scaleY = artworkScale
                                            translationX = (horizontalSwipeOffset * 0.35f).coerceIn(-120f, 120f)
                                        }
                                        .clip(artShape)
                                        .border(BorderStroke(1.dp, palette.borderStrong), artShape),
                                ) {
                                    M3ImageUtils.TrackImage(
                                        imageUrl = song?.artworkUri,
                                        trackName = song?.title,
                                        shape = artShape,
                                        applyExpressiveShape = false,
                                        modifier = Modifier.fillMaxSize(),
                                    )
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
                            }
                        }
                    }
                }

                // Track metadata row + favorite pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        AutoScrollingTextOnDemand(
                            text = song?.title ?: stringResource(R.string.unknown_track),
                            gradientEdgeColor = palette.background,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = palette.foreground,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.MEDIUM)
                                    onSongInfoClick()
                                },
                        )
                        AutoScrollingTextOnDemand(
                            text = song?.artist ?: stringResource(R.string.unknown_artist),
                            gradientEdgeColor = palette.background,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Medium,
                                color = palette.mutedForeground,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.MEDIUM)
                                    onShowArtist()
                                },
                        )
                    }

                    if (playerShowAudioQualityBadges && song != null) {
                        AudioQualityIcon(
                            song = song,
                            playbackQuality = currentPlaybackQuality,
                            onClick = { showPlaybackQualitySheet = true },
                            iconSize = 30.dp,
                            padding = 4.dp,
                            tint = palette.foreground.copy(alpha = 0.85f),
                        )
                    }

                    InfinityIconPill(
                        icon = MaterialSymbolIcon("favorite", filled = isFavorite, defaultWeight = 500),
                        contentDescription = stringResource(R.string.expressiveplayerscreen_favorite),
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                            onToggleFavorite()
                        },
                        size = 44.dp,
                        iconSize = 20.dp,
                        tone = if (isFavorite) InfinityButtonTone.ACCENT else InfinityButtonTone.SURFACE,
                    )
                }

                // Scrub bar & tabular timestamps
                Column(modifier = Modifier.fillMaxWidth()) {
                    InfinitySlider(
                        value = if (isScrubbing) scrubProgress else progressValue,
                        onValueChange = { next ->
                            isScrubbing = true
                            scrubProgress = next
                        },
                        onValueChangeFinished = {
                            onSeek(scrubProgress)
                            isScrubbing = false
                        },
                        enabled = totalTimeMs > 0L,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = currentTimeStr,
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = palette.mutedForeground,
                        )
                        Text(
                            text = totalTimeStr,
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = palette.mutedForeground,
                            modifier = Modifier.clickable {
                                HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                onTotalTimeClick()
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Transport controls row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    InfinityIconPill(
                        icon = RhythmIcons.Player.Shuffle,
                        contentDescription = stringResource(R.string.action_shuffle),
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                            onToggleShuffle()
                        },
                        size = 42.dp,
                        iconSize = 20.dp,
                        tone = if (isShuffleEnabled) InfinityButtonTone.ACCENT else InfinityButtonTone.SURFACE,
                    )

                    InfinityIconPill(
                        icon = RhythmIcons.Player.SkipPrevious,
                        contentDescription = stringResource(R.string.animatedplaybackcontrols_previous),
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptic, HapticType.MEDIUM)
                            onSkipPrevious()
                        },
                        size = 52.dp,
                        iconSize = 26.dp,
                    )

                    // Play / Pause focal morphing squircle-pill
                    val playInteraction = remember { MutableInteractionSource() }
                    val playShape = RoundedCornerShape(playCornerRadius)
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .infinityPress(playInteraction)
                            .clip(playShape)
                            .background(if (palette.isDark) Color.White else palette.primary, playShape)
                            .clickable(
                                interactionSource = playInteraction,
                                indication = null,
                            ) {
                                HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                                onPlayPause()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isMediaLoading && !isSeeking) {
                            CircularProgressIndicator(
                                color = if (palette.isDark) InfinityColors.ObsidianBg else palette.onPrimary,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(26.dp),
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) RhythmIcons.Player.Pause else RhythmIcons.Player.Play,
                                contentDescription = stringResource(
                                    if (isPlaying) R.string.cd_pause else R.string.cd_play
                                ),
                                tint = if (palette.isDark) InfinityColors.ObsidianBg else palette.onPrimary,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }

                    InfinityIconPill(
                        icon = RhythmIcons.Player.SkipNext,
                        contentDescription = stringResource(R.string.onboarding_next),
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptic, HapticType.MEDIUM)
                            onSkipNext()
                        },
                        size = 52.dp,
                        iconSize = 26.dp,
                    )

                    val repeatIcon = if (repeatMode == Player.REPEAT_MODE_ONE) {
                        RhythmIcons.Player.RepeatOne
                    } else {
                        RhythmIcons.Player.Repeat
                    }
                    InfinityIconPill(
                        icon = repeatIcon,
                        contentDescription = stringResource(R.string.player_chip_repeat),
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                            onToggleRepeat()
                        },
                        size = 42.dp,
                        iconSize = 20.dp,
                        tone = if (repeatMode != 0) InfinityButtonTone.ACCENT else InfinityButtonTone.SURFACE,
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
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
private fun InfinityTopActionIcon(
    icon: MaterialSymbolIcon,
    contentDescription: String,
    onClick: () -> Unit,
    active: Boolean = false,
    enabled: Boolean = true,
) {
    val palette = InfinityTokens.palette()
    val src = remember { MutableInteractionSource() }
    val tint by animateColorAsState(
        targetValue = when {
            !enabled -> palette.mutedForeground.copy(alpha = 0.38f)
            active -> palette.accent
            else -> palette.foreground.copy(alpha = 0.86f)
        },
        animationSpec = InfinityMotion.fastTween(),
        label = "inf_player_top_action_tint",
    )

    Box(
        modifier = Modifier
            .size(34.dp)
            .infinityPress(src, enabled = enabled)
            .clip(CircleShape)
            .then(
                if (active) Modifier.background(palette.accent.copy(alpha = 0.16f), CircleShape)
                else Modifier
            )
            .clickable(
                interactionSource = src,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
    }
}
