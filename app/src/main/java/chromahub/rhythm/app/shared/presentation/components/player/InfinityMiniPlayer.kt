/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import chromahub.rhythm.app.R
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.shared.data.model.Song
import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.infrastructure.audio.rememberBpmGlowPulse
import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonTone
import chromahub.rhythm.app.shared.presentation.infinity.InfinityIconPill
import chromahub.rhythm.app.shared.presentation.infinity.InfinityMotion
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurface
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurfaceVariant
import chromahub.rhythm.app.shared.presentation.infinity.InfinityTextureTarget
import chromahub.rhythm.app.shared.presentation.infinity.toOxytocinHdrColor
import chromahub.rhythm.app.shared.presentation.infinity.InfinityTokens
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinIcons
import chromahub.rhythm.app.shared.presentation.infinity.infinityPress
import chromahub.rhythm.app.shared.presentation.infinity.rememberLivingAmbientPalette
import chromahub.rhythm.app.util.HapticType
import chromahub.rhythm.app.util.HapticUtils
import chromahub.rhythm.app.util.windowScreenHeightDp
import chromahub.rhythm.app.util.windowScreenWidthDp
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Infinity UI translucent floating mini player bar:
 * - Frosted BAR surface backed by live Haze source blur + hairline border + specular top highlight.
 * - Tactile press compression, directional track transition, hairline bottom progress scrubber.
 * - Preserves horizontal swipe-to-skip and vertical expand/dismiss gestures.
 */
@Composable
fun InfinityMiniPlayer(
    song: Song?,
    isPlaying: Boolean,
    progress: () -> Float,
    onPlayPause: () -> Unit,
    onPlayerClick: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier,
    onSkipPrevious: () -> Unit = {},
    onDismiss: () -> Unit = {},
    isMediaLoading: Boolean = false,
    verticalDragEnabled: Boolean = true,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val appSettings = remember { AppSettings.getInstance(context) }
    val coroutineScope = rememberCoroutineScope()
    val palette = InfinityTokens.palette()

    val miniPlayerSwipeGestures by appSettings.miniPlayerSwipeGestures.collectAsState()
    val miniPlayerSwipeTracks by appSettings.miniPlayerSwipeTracks.collectAsState()
    val miniPlayerSwipeDismiss by appSettings.miniPlayerSwipeDismiss.collectAsState()
    val miniPlayerCornerRadius by appSettings.miniPlayerCornerRadius.collectAsState()
    val miniPlayerShowArtwork by appSettings.miniPlayerShowArtwork.collectAsState()

    val isTablet = windowScreenWidthDp() >= 600
    val alwaysShowTabletLayout by appSettings.miniPlayerAlwaysShowTablet.collectAsState()
    val isLandscapeTablet = isTablet && windowScreenWidthDp() > windowScreenHeightDp()
    val useTabletLayout = isTablet || (alwaysShowTabletLayout && !isTablet)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) InfinityMotion.PRESS_SCALE else 1f,
        animationSpec = InfinityMotion.pressSpring(),
        label = "infMiniPlayerPressScale",
    )

    val screenWidthPx = with(density) { windowScreenWidthDp().dp.toPx() }
    val carouselOffsetX = remember { Animatable(0f) }
    val carouselOffsetY = remember { Animatable(0f) }
    var isCarouselFlinging by remember { mutableStateOf(false) }
    var isDismissingPlayer by remember { mutableStateOf(false) }
    var isUserInteracting by remember { mutableStateOf(false) }

    val swipeHorizontalThreshold = with(density) { 75.dp.toPx() }
    val swipeUpThreshold = with(density) { 70.dp.toPx() }
    val swipeDownThreshold = with(density) { 75.dp.toPx() }

    val autoBounceScale = remember { Animatable(1f) }
    var previousSongId by remember { mutableStateOf(song?.id) }
    var trackDirection by remember { mutableStateOf(TrackChangeDirection.NONE) }

    LaunchedEffect(Unit) {
        if (song != null) {
            autoBounceScale.snapTo(0.95f)
            autoBounceScale.animateTo(1f, animationSpec = InfinityMotion.springSpec())
        }
    }

    LaunchedEffect(song?.id) {
        if (song != null && previousSongId != null && song.id != previousSongId) {
            if (!isUserInteracting && !isCarouselFlinging) {
                if (trackDirection == TrackChangeDirection.NONE) {
                    trackDirection = TrackChangeDirection.FORWARD
                }
                coroutineScope.launch {
                    autoBounceScale.animateTo(1.03f, animationSpec = spring(dampingRatio = 0.55f, stiffness = 460f))
                    autoBounceScale.animateTo(1f, animationSpec = InfinityMotion.springSpec())
                }
                delay(320)
                trackDirection = TrackChangeDirection.NONE
            }
        }
        previousSongId = song?.id
    }

    val canSwipeTracks = miniPlayerSwipeGestures && miniPlayerSwipeTracks
    val canSwipeVertical = miniPlayerSwipeGestures && miniPlayerSwipeDismiss && verticalDragEnabled

    fun handleSkipNext() {
        trackDirection = TrackChangeDirection.FORWARD
        onSkipNext()
    }

    fun handleSkipPrevious() {
        trackDirection = TrackChangeDirection.BACKWARD
        onSkipPrevious()
    }

    fun handleDismiss() {
        coroutineScope.launch {
            if (isPlaying) onPlayPause()
            delay(180)
            onDismiss()
            isDismissingPlayer = false
            carouselOffsetY.snapTo(0f)
            carouselOffsetX.snapTo(0f)
            isUserInteracting = false
        }
    }

    var lastHapticOffset by remember { mutableFloatStateOf(0f) }
    var lastHapticOffsetX by remember { mutableFloatStateOf(0f) }

    val carouselDragScale = (1f - (abs(carouselOffsetX.value) / (screenWidthPx * 4f))).coerceIn(0.93f, 1f)
    val cardAlpha = when {
        isDismissingPlayer -> 0f
        carouselOffsetY.value > 0 -> (1f - (carouselOffsetY.value / 250f)).coerceIn(0f, 1f)
        else -> (1f - (abs(carouselOffsetX.value) / (screenWidthPx * 1.5f))).coerceIn(0.55f, 1f)
    }

    val cardModifier = (if (useTabletLayout) {
        if (isLandscapeTablet) {
            Modifier
                .width(388.dp)
                .height(84.dp)
                .padding(end = 24.dp, bottom = 8.dp)
        } else {
            Modifier
                .widthIn(max = 500.dp)
                .fillMaxWidth(0.92f)
                .height(84.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 8.dp)
        }
    } else {
        Modifier
            .widthIn(max = 356.dp)
            .fillMaxWidth()
            .height(InfinityTokens.MiniPlayerHeight)
            .padding(horizontal = InfinityTokens.BottomDockPaddingHorizontal)
    })
        .scale(pressScale * autoBounceScale.value * carouselDragScale)
        .graphicsLayer {
            translationX = carouselOffsetX.value
            translationY = when {
                isDismissingPlayer -> 500f
                carouselOffsetY.value > 0 -> carouselOffsetY.value.coerceAtMost(250f)
                else -> 0f
            }
            alpha = cardAlpha
        }
        .pointerInput(canSwipeTracks, canSwipeVertical) {
            if (canSwipeTracks && canSwipeVertical) {
                detectDragGestures(
                    onDragStart = {
                        isUserInteracting = true
                        lastHapticOffset = 0f
                        lastHapticOffsetX = 0f
                        HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                    },
                    onDragEnd = {
                        val absX = abs(carouselOffsetX.value)
                        val absY = abs(carouselOffsetY.value)
                        if (absX > absY) {
                            when {
                                carouselOffsetX.value < -swipeHorizontalThreshold -> {
                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                                    coroutineScope.launch {
                                        isCarouselFlinging = true
                                        carouselOffsetX.animateTo(-screenWidthPx, InfinityMotion.fastTween())
                                        handleSkipNext()
                                        carouselOffsetX.snapTo(screenWidthPx)
                                        carouselOffsetX.animateTo(0f, InfinityMotion.springSpec())
                                        isCarouselFlinging = false
                                        isUserInteracting = false
                                    }
                                }
                                carouselOffsetX.value > swipeHorizontalThreshold -> {
                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                                    coroutineScope.launch {
                                        isCarouselFlinging = true
                                        carouselOffsetX.animateTo(screenWidthPx, InfinityMotion.fastTween())
                                        handleSkipPrevious()
                                        carouselOffsetX.snapTo(-screenWidthPx)
                                        carouselOffsetX.animateTo(0f, InfinityMotion.springSpec())
                                        isCarouselFlinging = false
                                        isUserInteracting = false
                                    }
                                }
                                else -> coroutineScope.launch {
                                    carouselOffsetX.animateTo(0f, InfinityMotion.springSpec())
                                    isUserInteracting = false
                                }
                            }
                            coroutineScope.launch { carouselOffsetY.animateTo(0f, InfinityMotion.springSpec()) }
                        } else {
                            when {
                                carouselOffsetY.value < -swipeUpThreshold -> {
                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                                    onPlayerClick()
                                    coroutineScope.launch {
                                        carouselOffsetY.animateTo(0f, InfinityMotion.springSpec())
                                        carouselOffsetX.animateTo(0f, InfinityMotion.springSpec())
                                        isUserInteracting = false
                                    }
                                }
                                carouselOffsetY.value > swipeDownThreshold -> {
                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                                    isDismissingPlayer = true
                                    coroutineScope.launch {
                                        carouselOffsetY.animateTo(500f, tween(150))
                                        handleDismiss()
                                    }
                                }
                                else -> coroutineScope.launch {
                                    carouselOffsetY.animateTo(0f, InfinityMotion.springSpec())
                                    carouselOffsetX.animateTo(0f, InfinityMotion.springSpec())
                                    isUserInteracting = false
                                }
                            }
                        }
                    },
                    onDragCancel = {
                        coroutineScope.launch {
                            carouselOffsetX.animateTo(0f, InfinityMotion.springSpec())
                            carouselOffsetY.animateTo(0f, InfinityMotion.springSpec())
                            isUserInteracting = false
                        }
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        coroutineScope.launch {
                            carouselOffsetX.snapTo(carouselOffsetX.value + dragAmount.x)
                            carouselOffsetY.snapTo(carouselOffsetY.value + dragAmount.y)
                            val absX = abs(carouselOffsetX.value)
                            val absY = abs(carouselOffsetY.value)
                            if (absX > absY && absX - abs(lastHapticOffsetX) > swipeHorizontalThreshold / 2) {
                                HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                lastHapticOffsetX = carouselOffsetX.value
                            } else if (absY >= absX && absY - abs(lastHapticOffset) > swipeUpThreshold / 2) {
                                HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                lastHapticOffset = carouselOffsetY.value
                            }
                        }
                    },
                )
            } else if (canSwipeTracks) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        isUserInteracting = true
                        lastHapticOffsetX = 0f
                    },
                    onDragEnd = {
                        when {
                            carouselOffsetX.value < -swipeHorizontalThreshold -> {
                                HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                                coroutineScope.launch {
                                    isCarouselFlinging = true
                                    carouselOffsetX.animateTo(-screenWidthPx, InfinityMotion.fastTween())
                                    handleSkipNext()
                                    carouselOffsetX.snapTo(screenWidthPx)
                                    carouselOffsetX.animateTo(0f, InfinityMotion.springSpec())
                                    isCarouselFlinging = false
                                    isUserInteracting = false
                                }
                            }
                            carouselOffsetX.value > swipeHorizontalThreshold -> {
                                HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                                coroutineScope.launch {
                                    isCarouselFlinging = true
                                    carouselOffsetX.animateTo(screenWidthPx, InfinityMotion.fastTween())
                                    handleSkipPrevious()
                                    carouselOffsetX.snapTo(-screenWidthPx)
                                    carouselOffsetX.animateTo(0f, InfinityMotion.springSpec())
                                    isCarouselFlinging = false
                                    isUserInteracting = false
                                }
                            }
                            else -> coroutineScope.launch {
                                carouselOffsetX.animateTo(0f, InfinityMotion.springSpec())
                                isUserInteracting = false
                            }
                        }
                    },
                    onDragCancel = {
                        coroutineScope.launch {
                            carouselOffsetX.animateTo(0f, InfinityMotion.springSpec())
                            isUserInteracting = false
                        }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        coroutineScope.launch {
                            carouselOffsetX.snapTo(carouselOffsetX.value + dragAmount)
                        }
                    },
                )
            } else if (canSwipeVertical) {
                detectVerticalDragGestures(
                    onDragStart = { isUserInteracting = true },
                    onDragEnd = {
                        when {
                            carouselOffsetY.value < -swipeUpThreshold -> {
                                HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                                onPlayerClick()
                                coroutineScope.launch {
                                    carouselOffsetY.animateTo(0f, InfinityMotion.springSpec())
                                    isUserInteracting = false
                                }
                            }
                            carouselOffsetY.value > swipeDownThreshold -> {
                                HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                                isDismissingPlayer = true
                                coroutineScope.launch {
                                    carouselOffsetY.animateTo(500f, tween(150))
                                    handleDismiss()
                                }
                            }
                            else -> coroutineScope.launch {
                                carouselOffsetY.animateTo(0f, InfinityMotion.springSpec())
                                isUserInteracting = false
                            }
                        }
                    },
                    onDragCancel = {
                        coroutineScope.launch {
                            carouselOffsetY.animateTo(0f, InfinityMotion.springSpec())
                            isUserInteracting = false
                        }
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        coroutineScope.launch { carouselOffsetY.snapTo(carouselOffsetY.value + dragAmount) }
                    },
                )
            }
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
        ) {
            if (!isDismissingPlayer && !isCarouselFlinging) {
                HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                onPlayerClick()
            }
        }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = if (useTabletLayout) {
            if (isLandscapeTablet) Alignment.BottomEnd else Alignment.BottomCenter
        } else {
            Alignment.BottomCenter
        },
    ) {
        val cardShape = RoundedCornerShape(28.dp)
        val bpmPulse by rememberBpmGlowPulse(isPlaying = isPlaying)
        val ambientColors = rememberLivingAmbientPalette(song?.artworkUri)
        val hdr = chromahub.rhythm.app.shared.presentation.infinity.LocalOxytocinHdrConfig.current
        val rawGlowColor = if (song?.artworkUri != null) ambientColors.accent else palette.accent
        val glowColor = if (hdr.uiHdrActive) {
            rawGlowColor.toOxytocinHdrColor(gain = hdr.uiAccentHdrGain, config = hdr)
        } else {
            rawGlowColor
        }
        val glowSeam = if (hdr.uiHdrActive) {
            ambientColors.seamRight.toOxytocinHdrColor(gain = hdr.uiAccentHdrGain * 0.9f, config = hdr)
        } else {
            ambientColors.seamRight
        }
        val glowIntensity = if (isPlaying) (0.20f + bpmPulse * 0.62f) else 0.04f
        val glowHalfBleedY = 24.dp
        val glowBleedX = 20.dp
        val pillTargetHeight = if (useTabletLayout) 84.dp else InfinityTokens.MiniPlayerHeight
        val pillTargetWidth = if (useTabletLayout && isLandscapeTablet) 388.dp else 356.dp
        Box(contentAlignment = Alignment.Center) {
            if (glowIntensity > 0.01f) {
                Spacer(
                    modifier = Modifier
                        .widthIn(max = pillTargetWidth + glowBleedX * 2)
                        .fillMaxWidth()
                        .height(pillTargetHeight + glowHalfBleedY * 2)
                        .graphicsLayer {
                            translationX = carouselOffsetX.value
                            translationY = when {
                                isDismissingPlayer -> 500f
                                carouselOffsetY.value > 0 -> carouselOffsetY.value.coerceAtMost(250f)
                                else -> 0f
                            }
                            alpha = cardAlpha
                        }
                        .drawBehind {
                            val w = size.width
                            val h = size.height
                            if (w <= 1f || h <= 1f) return@drawBehind
                            val maxR = minOf(w, h) * 0.50f
                            val scaleX = (w * 0.46f / maxR).coerceAtLeast(1f)
                            val cx = w * 0.5f
                            val cy = h * 0.5f
                            val stopsL = Array(21) { i ->
                                val t = i / 20f
                                val rem = 1f - t
                                val falloff = rem * rem * (3f - 2f * rem)
                                t to glowColor.copy(alpha = (glowIntensity * 0.64f * falloff).coerceIn(0f, 1f))
                            }
                            val stopsR = Array(21) { i ->
                                val t = i / 20f
                                val rem = 1f - t
                                val falloff = rem * rem * (3f - 2f * rem)
                                t to glowSeam.copy(alpha = (glowIntensity * 0.56f * falloff).coerceIn(0f, 1f))
                            }
                            val shift = w * 0.14f
                            androidx.compose.ui.graphics.drawscope.scale(
                                scaleX = (scaleX * 0.78f).coerceAtLeast(1f),
                                scaleY = 1f,
                                pivot = androidx.compose.ui.geometry.Offset(cx - shift, cy),
                            ) {
                                drawCircle(
                                    brush = androidx.compose.ui.graphics.Brush.radialGradient(
                                        colorStops = stopsL,
                                        center = androidx.compose.ui.geometry.Offset(cx - shift, cy),
                                        radius = maxR,
                                    ),
                                    radius = maxR,
                                    center = androidx.compose.ui.geometry.Offset(cx - shift, cy),
                                )
                            }
                            androidx.compose.ui.graphics.drawscope.scale(
                                scaleX = (scaleX * 0.78f).coerceAtLeast(1f),
                                scaleY = 1f,
                                pivot = androidx.compose.ui.geometry.Offset(cx + shift, cy),
                            ) {
                                drawCircle(
                                    brush = androidx.compose.ui.graphics.Brush.radialGradient(
                                        colorStops = stopsR,
                                        center = androidx.compose.ui.geometry.Offset(cx + shift, cy),
                                        radius = maxR,
                                    ),
                                    radius = maxR,
                                    center = androidx.compose.ui.geometry.Offset(cx + shift, cy),
                                )
                            }
                        },
                )
            }
        Box(modifier = cardModifier) {
        InfinitySurface(
            modifier = Modifier.fillMaxSize(),
            variant = InfinitySurfaceVariant.BAR,
            shape = cardShape,
            borderWidth = 0.dp,
            textureTarget = InfinityTextureTarget.BOTTOM_BAR,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(cardShape),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 10.dp, end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (miniPlayerShowArtwork) {
                        Box(
                            modifier = Modifier
                                .padding(end = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            MiniPlayerArtwork(
                                song = song,
                                direction = trackDirection,
                                isExpressive = true,
                                cornerRadius = 18,
                                size = InfinityTokens.MiniPlayerArtSize,
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(8.dp))
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                            }
                            .drawWithContent {
                                drawContent()
                                val fadePx = 10.dp.toPx()
                                val w = size.width.coerceAtLeast(1f)
                                val rightFrac = (1f - fadePx / w).coerceIn(0.8f, 1f)
                                drawRect(
                                    brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                        0f to androidx.compose.ui.graphics.Color.Black,
                                        rightFrac to androidx.compose.ui.graphics.Color.Black,
                                        1f to androidx.compose.ui.graphics.Color.Transparent,
                                    ),
                                    blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
                                )
                            }
                            .padding(end = 4.dp),
                    ) {
                        MiniPlayerContent(
                            song = song,
                            direction = trackDirection,
                            isExpressive = true,
                            titleFontSize = if (useTabletLayout) 13 else 14,
                            artistFontSize = if (useTabletLayout) 11 else 12,
                            textColor = palette.foreground,
                            subtextColor = palette.mutedForeground,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // Softly-rounded Oxytocin transport glyphs
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        val prevSrc = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .infinityPress(interactionSource = prevSrc, pressedScale = 0.86f)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = prevSrc,
                                    indication = null,
                                ) {
                                    isUserInteracting = true
                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                    handleSkipPrevious()
                                    isUserInteracting = false
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            OxytocinIcons.SkipPrevious(
                                tint = palette.foreground.copy(alpha = 0.86f),
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        val playSrc = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .infinityPress(interactionSource = playSrc, pressedScale = 0.86f)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = playSrc,
                                    indication = null,
                                ) {
                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                                    onPlayPause()
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            OxytocinIcons.PlayPauseMorph(
                                isPlaying = isPlaying,
                                tint = palette.foreground,
                                modifier = Modifier.size(24.dp),
                            )
                        }

                        val nextSrc = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .infinityPress(interactionSource = nextSrc, pressedScale = 0.86f)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = nextSrc,
                                    indication = null,
                                ) {
                                    isUserInteracting = true
                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                    handleSkipNext()
                                    isUserInteracting = false
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            OxytocinIcons.SkipNext(
                                tint = palette.foreground.copy(alpha = 0.86f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
        }
        }

        if (!useTabletLayout) {
            val curX = carouselOffsetX.value
            val curY = carouselOffsetY.value
            val absX = abs(curX)
            val absY = abs(curY)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(top = 8.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                AnimatedVisibility(
                    visible = curY < -20f && absY > absX,
                    enter = fadeIn() + slideInVertically(),
                    exit = fadeOut() + slideOutVertically(),
                ) {
                    InfinitySurface(variant = InfinitySurfaceVariant.PILL) {
                        Text(
                            text = context.getString(R.string.miniplayer_swipe_up_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
                AnimatedVisibility(
                    visible = curY > 20f && absY > absX,
                    enter = fadeIn() + slideInVertically(),
                    exit = fadeOut() + slideOutVertically(),
                ) {
                    InfinitySurface(
                        variant = InfinitySurfaceVariant.PILL,
                        customTint = palette.danger.copy(alpha = 0.22f),
                    ) {
                        Text(
                            text = context.getString(R.string.miniplayer_swipe_down_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.danger,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
                AnimatedVisibility(
                    visible = curX < -20f && absX > absY,
                    enter = fadeIn() + slideInVertically(),
                    exit = fadeOut() + slideOutVertically(),
                ) {
                    InfinitySurface(variant = InfinitySurfaceVariant.PILL) {
                        Text(
                            text = context.getString(R.string.miniplayer_swipe_left_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.foreground,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
                AnimatedVisibility(
                    visible = curX > 20f && absX > absY,
                    enter = fadeIn() + slideInVertically(),
                    exit = fadeOut() + slideOutVertically(),
                ) {
                    InfinitySurface(variant = InfinitySurfaceVariant.PILL) {
                        Text(
                            text = context.getString(R.string.miniplayer_swipe_right_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.foreground,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}
