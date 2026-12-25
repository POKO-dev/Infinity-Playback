/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.infinity

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import dev.chrisbanes.haze.HazeState
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import chromahub.rhythm.app.shared.presentation.components.icons.Icon as RhythmGlyphIcon
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
private fun InfinityGlyph(
    icon: Any,
    contentDescription: String?,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    when (icon) {
        is MaterialSymbolIcon -> RhythmGlyphIcon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = modifier,
        )
        is ImageVector -> Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = modifier,
        )
    }
}

@Immutable
data class InfinityDockItem<K>(
    val id: K,
    val label: String,
    val icon: Any = Unit,
    val selectedIcon: Any = icon,
    val badge: Int = 0,
    val customIcon: (@Composable (selected: Boolean, tint: Color, modifier: Modifier) -> Unit)? = null,
)

@Immutable
data class InfinitySegmentItem<K>(
    val id: K,
    val label: String,
    val icon: Any? = null,
    val count: Int? = null,
    val badge: String? = null,
    val disabled: Boolean = false,
)

enum class InfinityButtonTone { SURFACE, ACCENT, DANGER }
enum class InfinityButtonSize(val height: Dp, val horizontalPad: Dp) {
    SM(36.dp, 14.dp),
    MD(44.dp, 20.dp),
    LG(48.dp, 24.dp),
}

/**
 * Tactile pill or rounded control button matching Infinity Rebound geometry.
 */
@Composable
fun InfinityPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tone: InfinityButtonTone = InfinityButtonTone.SURFACE,
    size: InfinityButtonSize = InfinityButtonSize.MD,
    pill: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = size.horizontalPad),
    content: @Composable RowScope.() -> Unit,
) {
    val palette = InfinityTokens.palette()
    val view = LocalView.current
    val shape = if (pill) RoundedCornerShape(InfinityTokens.RadiusPill) else RoundedCornerShape(InfinityTokens.RadiusControl)
    val interactionSource = remember { MutableInteractionSource() }
    val bgColor = when (tone) {
        InfinityButtonTone.ACCENT -> palette.primary
        InfinityButtonTone.DANGER -> palette.danger
        InfinityButtonTone.SURFACE -> null
    }
    val fgColor = when (tone) {
        InfinityButtonTone.ACCENT -> palette.onPrimary
        InfinityButtonTone.DANGER -> Color.White
        InfinityButtonTone.SURFACE -> palette.foreground
    }

    val boxMod = modifier
        .defaultMinSize(minHeight = size.height)
        .infinityPress(interactionSource = interactionSource, enabled = enabled)
        .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
        .then(
            if (bgColor != null) {
                Modifier
                    .clip(shape)
                    .background(bgColor, shape)
                    .oxytocinGlassSheen(shape = shape, subtle = true)
            } else {
                Modifier.infinitySurfaceModifier(
                    variant = if (pill) InfinitySurfaceVariant.PILL else InfinitySurfaceVariant.CONTROL,
                    shape = shape,
                )
            }
        )
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = {
                performInfinityHaptic(view, InfinityHapticKind.TICK)
                onClick()
            },
        )
        .padding(contentPadding)

    Row(
        modifier = boxMod,
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides fgColor) {
            content()
        }
    }
}

/**
 * Compact circular frosted pill icon button supporting [ImageVector] or [MaterialSymbolIcon].
 */
@Composable
fun InfinityIconPill(
    icon: MaterialSymbolIcon,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    iconSize: Dp = 20.dp,
    tone: InfinityButtonTone = InfinityButtonTone.SURFACE,
    enabled: Boolean = true,
    tint: Color? = null,
    hazeState: HazeState? = null,
) = InfinityIconPillAny(
    icon = icon,
    contentDescription = contentDescription,
    onClick = onClick,
    modifier = modifier,
    size = size,
    iconSize = iconSize,
    tone = tone,
    enabled = enabled,
    tint = tint,
    hazeState = hazeState,
)

@Composable
fun InfinityIconPill(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    iconSize: Dp = 20.dp,
    tone: InfinityButtonTone = InfinityButtonTone.SURFACE,
    enabled: Boolean = true,
    tint: Color? = null,
    hazeState: HazeState? = null,
) = InfinityIconPillAny(
    icon = icon,
    contentDescription = contentDescription,
    onClick = onClick,
    modifier = modifier,
    size = size,
    iconSize = iconSize,
    tone = tone,
    enabled = enabled,
    tint = tint,
    hazeState = hazeState,
)

@Composable
private fun InfinityIconPillAny(
    icon: Any,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    iconSize: Dp = 20.dp,
    tone: InfinityButtonTone = InfinityButtonTone.SURFACE,
    enabled: Boolean = true,
    tint: Color? = null,
    hazeState: HazeState? = null,
) {
    val palette = InfinityTokens.palette()
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val accentBg = when (tone) {
        InfinityButtonTone.ACCENT -> palette.primary
        InfinityButtonTone.DANGER -> palette.danger
        InfinityButtonTone.SURFACE -> null
    }
    val iconColor = tint ?: when (tone) {
        InfinityButtonTone.ACCENT -> palette.onPrimary
        InfinityButtonTone.DANGER -> Color.White
        InfinityButtonTone.SURFACE -> palette.foreground
    }

    Box(
        modifier = modifier
            .size(size)
            .infinityPress(interactionSource = interactionSource, enabled = enabled)
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .then(
                if (accentBg != null) {
                    Modifier
                        .clip(CircleShape)
                        .background(accentBg, CircleShape)
                        .oxytocinGlassSheen(shape = CircleShape, subtle = true)
                } else {
                    Modifier.infinitySurfaceModifier(
                        variant = InfinitySurfaceVariant.PILL,
                        shape = CircleShape,
                        hazeState = hazeState ?: LocalInfinityHazeState.current,
                    )
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = {
                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        InfinityGlyph(
            icon = icon,
            contentDescription = contentDescription,
            tint = iconColor,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Sleeker floating capsule bottom navigation bar matching Infinity Rebound
 * with exact top-segment physics:
 * - Long-press or drag lifts the dock (`SCRUB_LIFT_SCALE`) and scrubs across items with haptic detents.
 * - Elastic rubber-band stretch/pull past either end, snapping back smoothly on release.
 * - Borderless live-blurred glass surface with spring sliding pill puck.
 * - Tapping the already-selected tab invokes [onReselect] (used to locate the playing song / scroll to top).
 */
@Composable
fun <K> InfinityFloatingDock(
    items: List<InfinityDockItem<K>>,
    selected: K,
    onSelect: (K) -> Unit,
    modifier: Modifier = Modifier,
    onReselect: ((K) -> Unit)? = null,
    compact: Boolean = false,
    moreIcon: Any? = null,
    customMoreIcon: (@Composable (selected: Boolean, tint: Color, modifier: Modifier) -> Unit)? = null,
    moreLabel: String = "More",
    moreSelected: Boolean = false,
    onMoreClick: (() -> Unit)? = null,
    moreOnLeft: Boolean = false,
    applyNavigationBarsPadding: Boolean = true,
) {
    if (items.isEmpty()) return
    val palette = InfinityTokens.palette()
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val activeIdx = items.indexOfFirst { it.id == selected }
    var barWidthPx by remember { mutableIntStateOf(0) }
    var scrubIndex by remember { mutableIntStateOf(-1) }
    var isScrubbing by remember { mutableStateOf(false) }
    val elasticPullX = remember { Animatable(0f) }
    val targetIdx = if (scrubIndex in items.indices) scrubIndex else activeIdx

    val dockHeight by animateDpAsState(
        targetValue = if (compact) 48.dp else InfinityTokens.BottomDockHeight,
        animationSpec = InfinityMotion.baseTween(),
        label = "inf_dock_height",
    )
    val dockLiftScale by animateFloatAsState(
        targetValue = if (isScrubbing) InfinityMotion.SCRUB_LIFT_SCALE else 1f,
        animationSpec = InfinityMotion.scrubLiftSpring(),
        label = "inf_dock_lift_scale",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (applyNavigationBarsPadding) Modifier.navigationBarsPadding() else Modifier)
            .padding(
                start = InfinityTokens.BottomDockPaddingHorizontal,
                end = InfinityTokens.BottomDockPaddingHorizontal,
                bottom = InfinityTokens.BottomDockBottomInset,
            ),
        horizontalArrangement = Arrangement.spacedBy(InfinityTokens.BottomDockGap, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (moreOnLeft && (moreIcon != null || customMoreIcon != null) && onMoreClick != null) {
            InfinityDockActionPill(
                icon = moreIcon,
                customIcon = customMoreIcon,
                contentDescription = moreLabel,
                selected = moreSelected,
                onClick = onMoreClick,
                size = dockHeight,
                iconSize = if (compact) 19.dp else 22.dp,
            )
        }
    val enhancedEnabled = LocalEnhancedTexturesEnabled.current
    val dockReturnSpec = if (enhancedEnabled) InfinityMotion.rubberReturnSpring<Float>() else InfinityMotion.elasticReturnSpring<Float>()
    InfinitySurface(
            variant = InfinitySurfaceVariant.BAR,
            shape = CircleShape,
            borderWidth = 0.dp,
            textureTarget = InfinityTextureTarget.BOTTOM_BAR,
            modifier = Modifier
                .weight(1f, fill = false)
                .widthIn(max = if (compact) 184.dp else InfinityTokens.BottomDockMaxWidth)
                .fillMaxWidth()
                .height(dockHeight)
                .graphicsLayer {
                    scaleX = dockLiftScale
                    scaleY = dockLiftScale
                    translationX = elasticPullX.value
                }
                .onGloballyPositioned { barWidthPx = it.size.width }
                .pointerInput(items, selected, onSelect, onReselect) {
                    awaitPointerEventScope {
                        while (true) {
                            val downEvent = awaitPointerEvent(PointerEventPass.Initial)
                            val down = downEvent.changes.firstOrNull { it.pressed } ?: continue
                            val startPos = down.position
                            val pointerId = down.id
                            var scrubActive = false
                            var lastIdx = ((startPos.x / barWidthPx.coerceAtLeast(1)) * items.size)
                                .toInt()
                                .coerceIn(0, items.lastIndex)

                            val timerJob = scope.launch {
                                delay(240L)
                                if (!scrubActive) {
                                    scrubActive = true
                                    isScrubbing = true
                                    scrubIndex = lastIdx
                                    performInfinityHaptic(view, InfinityHapticKind.GESTURE_START)
                                }
                            }

                            var released = false
                            while (!released) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val ch = event.changes.firstOrNull { it.id == pointerId } ?: break
                                if (ch.changedToUpIgnoreConsumed()) {
                                    released = true
                                    break
                                }
                                val dxTotal = ch.position.x - startPos.x
                                if (!scrubActive && abs(dxTotal) > viewConfiguration.touchSlop) {
                                    timerJob.cancel()
                                    scrubActive = true
                                    isScrubbing = true
                                    scrubIndex = lastIdx
                                    performInfinityHaptic(view, InfinityHapticKind.GESTURE_START)
                                }
                                if (scrubActive) {
                                    ch.consume()
                                    val widthF = barWidthPx.toFloat().coerceAtLeast(1f)
                                    val rawRatio = ch.position.x / widthF
                                    val deltaX = ch.positionChange().x
                                    val overPullingLeft = rawRatio < 0f || (lastIdx == 0 && deltaX > 0f && ch.position.x < widthF * 0.25f)
                                    val overPullingRight = rawRatio > 1f || (lastIdx == items.lastIndex && deltaX < 0f && ch.position.x > widthF * 0.75f)
                                    if (overPullingLeft || overPullingRight || abs(elasticPullX.value) > 0.5f) {
                                        val maxPull = 18.dp.toPx()
                                        val next = (elasticPullX.value + deltaX * 0.28f).coerceIn(-maxPull, maxPull)
                                        scope.launch { elasticPullX.snapTo(next) }
                                    }
                                    val hitIdx = (rawRatio * items.size)
                                        .toInt()
                                        .coerceIn(0, items.lastIndex)
                                    if (hitIdx != lastIdx) {
                                        lastIdx = hitIdx
                                        scrubIndex = hitIdx
                                        performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                                    }
                                }
                            }

                            timerJob.cancel()
                            if (scrubActive) {
                                val finalIdx = if (scrubIndex in items.indices) scrubIndex else lastIdx
                                val targetItem = items[finalIdx]
                                isScrubbing = false
                                scrubIndex = -1
                                if (targetItem.id == selected) {
                                    onReselect?.invoke(targetItem.id)
                                } else {
                                    onSelect(targetItem.id)
                                    performInfinityHaptic(view, InfinityHapticKind.CONFIRM)
                                }
                                scope.launch {
                                    elasticPullX.animateTo(0f, animationSpec = dockReturnSpec)
                                }
                            }
                        }
                    }
                },
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(4.dp),
            ) {
                val innerWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                val slotWidthPx = innerWidthPx / items.size
                val slotWidth = with(density) { slotWidthPx.toDp() }
                val lensOffsetPx by animateFloatAsState(
                    targetValue = slotWidthPx * targetIdx.coerceAtLeast(0),
                    animationSpec = InfinityMotion.lensSpring(),
                    label = "inf_dock_lens_x",
                )
                val stretchRatio = (abs(elasticPullX.value) / with(density) { 18.dp.toPx() }).coerceIn(0f, 1f)

                // Borderless luminous frosted lens puck behind active item (hidden when Search pill is active)
                if (targetIdx in items.indices) {
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(lensOffsetPx.roundToInt(), 0) }
                            .width(slotWidth)
                            .fillMaxHeight()
                            .graphicsLayer {
                                scaleX = 1f + stretchRatio * (if (enhancedEnabled) 0.11f else 0.06f)
                                scaleY = 1f - stretchRatio * (if (enhancedEnabled) 0.06f else 0.04f)
                            }
                            .clip(CircleShape)
                            .background(palette.dockPuckFill, CircleShape)
                            .oxytocinGlassSheen(
                                shape = CircleShape,
                                textureTarget = InfinityTextureTarget.BOTTOM_BAR,
                                subtle = true,
                            ),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items.forEachIndexed { index, item ->
                        val isActive = index == targetIdx
                        val tint by animateColorAsState(
                            targetValue = if (isActive) palette.foreground else palette.foreground.copy(alpha = 0.56f),
                            animationSpec = InfinityMotion.fastTween(),
                            label = "inf_dock_item_tint",
                        )
                        val tileSource = remember { MutableInteractionSource() }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .infinityPress(tileSource, enabled = !isScrubbing)
                                .clickable(
                                    interactionSource = tileSource,
                                    indication = null,
                                ) {
                                    performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                                    if (item.id == selected) {
                                        onReselect?.invoke(item.id)
                                    } else {
                                        onSelect(item.id)
                                    }
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                        ) {
                            val iconScale by animateFloatAsState(
                                targetValue = if (isActive) 1.07f else 1f,
                                animationSpec = InfinityMotion.tactileSpring(),
                                label = "inf_dock_icon_scale",
                            )
                            val customIconFn = item.customIcon
                            if (customIconFn != null) {
                                customIconFn(
                                    isActive,
                                    tint,
                                    Modifier
                                        .size(if (compact) 20.dp else 22.dp)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        },
                                )
                            } else {
                                InfinityGlyph(
                                    icon = if (isActive) item.selectedIcon else item.icon,
                                    contentDescription = item.label,
                                    tint = tint,
                                    modifier = Modifier
                                        .size(if (compact) 20.dp else 22.dp)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        },
                                )
                            }
                            if (!compact) {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        lineHeight = 13.sp,
                                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                        letterSpacing = 0.sp,
                                    ),
                                    color = tint,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!moreOnLeft && (moreIcon != null || customMoreIcon != null) && onMoreClick != null) {
            InfinityDockActionPill(
                icon = moreIcon,
                customIcon = customMoreIcon,
                contentDescription = moreLabel,
                selected = moreSelected,
                onClick = onMoreClick,
                size = dockHeight,
                iconSize = if (compact) 19.dp else 22.dp,
            )
        }
    }
}

@Composable
private fun InfinityDockActionPill(
    icon: Any?,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit,
    size: Dp,
    iconSize: Dp,
    customIcon: (@Composable (selected: Boolean, tint: Color, modifier: Modifier) -> Unit)? = null,
) {
    val palette = InfinityTokens.palette()
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val activeBg by animateColorAsState(
        targetValue = if (selected) palette.dockPuckFill else Color.Transparent,
        animationSpec = InfinityMotion.fastTween(),
        label = "dock_action_bg",
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) palette.accent else palette.foreground.copy(alpha = 0.88f),
        animationSpec = InfinityMotion.fastTween(),
        label = "dock_action_tint",
    )

    InfinitySurface(
        variant = InfinitySurfaceVariant.BAR,
        shape = CircleShape,
        customTint = palette.fillBar,
        textureTarget = InfinityTextureTarget.BOTTOM_BAR,
        borderWidth = 0.dp,
        modifier = Modifier
            .size(size)
            .infinityPress(interactionSource, pressedScale = 0.90f)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                    onClick()
                },
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(4.dp)
                .clip(CircleShape)
                .background(activeBg, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (customIcon != null) {
                customIcon.invoke(selected, iconTint, Modifier.size(iconSize))
            } else if (icon != null) {
                InfinityGlyph(
                    icon = icon,
                    contentDescription = contentDescription,
                    tint = iconTint,
                    modifier = Modifier.size(iconSize),
                )
            }
        }
    }
}

/**
 * Sliding segmented pill rail with exact Infinity Rebound physics:
 * - Long-press (`~280ms`) lifts the rail (`1.032x`) and unlocks horizontal finger scrubbing
 *   with crisp per-segment haptic detents.
 * - Instant smooth auto-centering on tap or scrub so you never need to scroll manually.
 * - Subtle elastic edge bounce when dragging past either end.
 */
@Composable
fun <K> InfinitySegmentedRail(
    items: List<InfinitySegmentItem<K>>,
    selected: K,
    onSelect: (K) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    fullWidth: Boolean = false,
) {
    if (items.isEmpty()) return
    val palette = InfinityTokens.palette()
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val pillHeight = if (compact) 38.dp else 44.dp
    val trackPadPx = with(density) { 4.dp.toPx() }
    val bounds = remember { mutableStateMapOf<Any?, Pair<Float, Float>>() }
    val activeBounds = bounds[selected]

    var viewportWidthPx by remember { mutableIntStateOf(0) }
    var isScrubbing by remember { mutableStateOf(false) }
    var lastScrubbedId by remember { mutableStateOf<Any?>(selected) }
    val elasticPullX = remember { Animatable(0f) }

    val railScale by animateFloatAsState(
        targetValue = if (isScrubbing) InfinityMotion.SCRUB_LIFT_SCALE else 1f,
        animationSpec = InfinityMotion.scrubLiftSpring(),
        label = "inf_seg_scrub_scale",
    )

    // Instantly and smoothly center the active segment whenever selection or layout updates
    LaunchedEffect(selected, activeBounds, viewportWidthPx, fullWidth) {
        if (fullWidth || viewportWidthPx <= 0 || activeBounds == null) return@LaunchedEffect
        val itemCenter = activeBounds.first + activeBounds.second * 0.5f + trackPadPx
        val desiredScroll = (itemCenter - viewportWidthPx * 0.5f)
            .roundToInt()
            .coerceIn(0, scrollState.maxValue)
        if (abs(desiredScroll - scrollState.value) > 2) {
            scrollState.animateScrollTo(desiredScroll, animationSpec = InfinityMotion.tactileSpring())
        }
    }

    fun pickSegmentAtViewportX(vpX: Float): InfinitySegmentItem<K>? {
        val contentX = vpX + scrollState.value - trackPadPx
        var bestItem: InfinitySegmentItem<K>? = null
        var bestDist = Float.MAX_VALUE
        for (it in items) {
            if (it.disabled) continue
            val b = bounds[it.id] ?: continue
            val left = b.first
            val right = b.first + b.second
            if (contentX in left..right) return it
            val d = if (contentX < left) left - contentX else contentX - right
            if (d < bestDist) {
                bestDist = d
                bestItem = it
            }
        }
        return bestItem
    }

    val segEnhanced = LocalEnhancedTexturesEnabled.current
    val segReturnSpec = if (segEnhanced) InfinityMotion.rubberReturnSpring<Float>() else InfinityMotion.elasticReturnSpring<Float>()
    InfinitySurface(
        variant = InfinitySurfaceVariant.BAR,
        shape = CircleShape,
        borderWidth = 0.dp,
        modifier = modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .height(pillHeight + 8.dp)
            .graphicsLayer {
                scaleX = railScale
                scaleY = railScale
                translationX = elasticPullX.value
            }
            .onSizeChanged { viewportWidthPx = it.width }
            .pointerInput(items, fullWidth) {
                awaitPointerEventScope {
                    while (true) {
                        val downEvent = awaitPointerEvent(PointerEventPass.Initial)
                        val down = downEvent.changes.firstOrNull { it.pressed } ?: continue
                        val startPos = down.position
                        val pointerId = down.id
                        var scrubActive = false
                        var movedTooFar = false

                        val timerJob = scope.launch {
                            delay(280L)
                            if (!movedTooFar && !scrubActive) {
                                scrubActive = true
                                isScrubbing = true
                                lastScrubbedId = selected
                                performInfinityHaptic(view, InfinityHapticKind.GESTURE_START)
                            }
                        }

                        var released = false
                        while (!released) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val ch = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (ch.changedToUpIgnoreConsumed()) {
                                released = true
                                break
                            }
                            if (!scrubActive) {
                                val dist = (ch.position - startPos).getDistance()
                                if (dist > viewConfiguration.touchSlop) {
                                    movedTooFar = true
                                    timerJob.cancel()
                                }
                            } else {
                                ch.consume()
                                val deltaX = ch.positionChange().x
                                val atStartEdge = scrollState.value <= 0 && deltaX > 0f
                                val atEndEdge = scrollState.value >= scrollState.maxValue && deltaX < 0f
                                if (fullWidth || atStartEdge || atEndEdge) {
                                    val maxPull = 18.dp.toPx()
                                    val next = (elasticPullX.value + deltaX * 0.28f).coerceIn(-maxPull, maxPull)
                                    scope.launch { elasticPullX.snapTo(next) }
                                }
                                val hit = pickSegmentAtViewportX(ch.position.x)
                                if (hit != null && hit.id != lastScrubbedId) {
                                    lastScrubbedId = hit.id
                                    performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                                    onSelect(hit.id)
                                }
                            }
                        }

                        timerJob.cancel()
                        if (scrubActive) {
                            isScrubbing = false
                            scope.launch {
                                elasticPullX.animateTo(0f, animationSpec = segReturnSpec)
                            }
                        }
                    }
                }
            },
    ) {
        Box(
            modifier = Modifier
                .then(
                    if (fullWidth) Modifier.fillMaxWidth()
                    else Modifier
                        .graphicsLayer {
                            compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                        }
                        .drawWithContent {
                            drawContent()
                            val showEndFade = scrollState.value < scrollState.maxValue
                            val showStartFade = scrollState.value > 0
                            if (showStartFade || showEndFade) {
                                val fadePx = 22.dp.toPx()
                                val w = size.width.coerceAtLeast(1f)
                                val startFrac = (fadePx / w).coerceIn(0f, 0.25f)
                                val endFrac = (1f - fadePx / w).coerceIn(0.75f, 1f)
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        0f to if (showStartFade) Color.Transparent else Color.Black,
                                        startFrac to Color.Black,
                                        endFrac to Color.Black,
                                        1f to if (showEndFade) Color.Transparent else Color.Black,
                                    ),
                                    blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
                                )
                            }
                        }
                        .horizontalScroll(scrollState, enabled = !isScrubbing)
                )
                .padding(
                    start = 4.dp,
                    top = 4.dp,
                    bottom = 4.dp,
                    end = if (fullWidth) 4.dp else 16.dp,
                ),
        ) {
            if (activeBounds != null) {
                val segLensSpec = if (segEnhanced) InfinityMotion.rubberPressSpring<Float>() else InfinityMotion.lensSpring<Float>()
                val targetX by animateFloatAsState(
                    targetValue = activeBounds.first,
                    animationSpec = segLensSpec,
                    label = "inf_seg_lens_x",
                )
                val targetW by animateFloatAsState(
                    targetValue = activeBounds.second,
                    animationSpec = segLensSpec,
                    label = "inf_seg_lens_w",
                )
                Box(
                    modifier = Modifier
                        .offset { IntOffset(targetX.roundToInt(), 0) }
                        .width(with(density) { targetW.toDp() })
                        .height(pillHeight)
                        .clip(CircleShape)
                        .background(
                            if (palette.isDark) Color.White.copy(alpha = 0.16f) else Color.White,
                            CircleShape,
                        )
                        .oxytocinGlassSheen(shape = CircleShape, subtle = true),
                )
            }

            Row(
                modifier = if (fullWidth) Modifier.fillMaxWidth() else Modifier,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { item ->
                    val isSelected = item.id == selected
                    val textColor by animateColorAsState(
                        targetValue = when {
                            isSelected -> palette.foreground
                            item.disabled -> palette.foreground.copy(alpha = 0.35f)
                            else -> palette.foreground.copy(alpha = 0.72f)
                        },
                        animationSpec = InfinityMotion.fastTween(),
                        label = "inf_seg_label_tint",
                    )
                    val src = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .then(if (fullWidth) Modifier.weight(1f) else Modifier)
                            .height(pillHeight)
                            .onGloballyPositioned { coords ->
                                bounds[item.id] = coords.positionInParent().x to coords.size.width.toFloat()
                            }
                            .clip(CircleShape)
                            .infinityPress(src, enabled = !item.disabled && !isScrubbing)
                            .clickable(
                                interactionSource = src,
                                indication = null,
                                enabled = !item.disabled,
                            ) {
                                performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                                onSelect(item.id)
                            }
                            .padding(horizontal = if (compact) 14.dp else 18.dp)
                            .zIndex(1f),
                        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (item.icon != null) {
                            InfinityGlyph(
                                icon = item.icon,
                                contentDescription = null,
                                tint = textColor,
                                modifier = Modifier.size(if (compact) 15.dp else 18.dp),
                            )
                        }
                        Text(
                            text = item.label,
                            color = textColor,
                            fontSize = if (compact) 13.sp else 14.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (item.count != null) {
                            Text(
                                text = item.count.toString(),
                                color = textColor.copy(alpha = if (isSelected) 0.85f else 0.6f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact connected Infinity UI sub-segment rail (replaces loose rounded Material chips
 * for secondary filter rows such as `All | Studio Master | Hi-Res Lossless`).
 */
@Composable
fun <K> InfinitySubSegmentedRail(
    items: List<InfinitySegmentItem<K>>,
    selected: K,
    onSelect: (K) -> Unit,
    modifier: Modifier = Modifier,
    fullWidth: Boolean = false,
) {
    if (items.isEmpty()) return
    val palette = InfinityTokens.palette()
    val view = LocalView.current
    val density = LocalDensity.current
    val scrollState = rememberScrollState()
    val trackHeight = InfinityTokens.SubSegmentHeight
    val innerPadPx = with(density) { 3.dp.toPx() }
    val bounds = remember { mutableStateMapOf<Any?, Pair<Float, Float>>() }
    val activeBounds = bounds[selected]
    var viewportWidthPx by remember { mutableIntStateOf(0) }

    LaunchedEffect(selected, activeBounds, viewportWidthPx, fullWidth) {
        if (fullWidth || viewportWidthPx <= 0 || activeBounds == null) return@LaunchedEffect
        val itemCenter = activeBounds.first + activeBounds.second * 0.5f + innerPadPx
        val desiredScroll = (itemCenter - viewportWidthPx * 0.5f)
            .roundToInt()
            .coerceIn(0, scrollState.maxValue)
        if (abs(desiredScroll - scrollState.value) > 2) {
            scrollState.animateScrollTo(desiredScroll, animationSpec = InfinityMotion.tactileSpring())
        }
    }

    val subEnhanced = LocalEnhancedTexturesEnabled.current
    InfinitySurface(
        variant = InfinitySurfaceVariant.PILL,
        shape = CircleShape,
        borderWidth = 0.dp,
        customTint = if (palette.isDark) Color.White.copy(alpha = 0.06f)
        else Color(0xFF101218).copy(alpha = 0.055f),
        modifier = modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .height(trackHeight)
            .onSizeChanged { viewportWidthPx = it.width },
    ) {
        Box(
            modifier = Modifier
                .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier.horizontalScroll(scrollState))
                .padding(start = 3.dp, top = 3.dp, bottom = 3.dp, end = if (fullWidth) 3.dp else 12.dp),
        ) {
            if (activeBounds != null) {
                val subLensSpec = if (subEnhanced) InfinityMotion.rubberPressSpring<Float>() else InfinityMotion.lensSpring<Float>()
                val lensX by animateFloatAsState(
                    targetValue = activeBounds.first,
                    animationSpec = subLensSpec,
                    label = "inf_subseg_x",
                )
                val lensW by animateFloatAsState(
                    targetValue = activeBounds.second,
                    animationSpec = subLensSpec,
                    label = "inf_subseg_w",
                )
                Box(
                    modifier = Modifier
                        .offset { IntOffset(lensX.roundToInt(), 0) }
                        .width(with(density) { lensW.toDp() })
                        .height(trackHeight - 6.dp)
                        .clip(CircleShape)
                        .background(
                            if (palette.isDark) Color.White.copy(alpha = 0.16f)
                            else Color.White,
                            CircleShape,
                        )
                        .oxytocinGlassSheen(shape = CircleShape, subtle = true),
                )
            }
            Row(
                modifier = if (fullWidth) Modifier.fillMaxWidth() else Modifier,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { item ->
                    val isSelected = item.id == selected
                    val fg by animateColorAsState(
                        targetValue = when {
                            isSelected -> palette.foreground
                            item.disabled -> palette.foreground.copy(alpha = 0.35f)
                            else -> palette.mutedForeground
                        },
                        animationSpec = InfinityMotion.fastTween(),
                        label = "inf_subseg_fg",
                    )
                    val src = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .then(if (fullWidth) Modifier.weight(1f) else Modifier)
                            .height(trackHeight - 6.dp)
                            .onGloballyPositioned { coords ->
                                bounds[item.id] = coords.positionInParent().x to coords.size.width.toFloat()
                            }
                            .clip(CircleShape)
                            .infinityPress(src, enabled = !item.disabled)
                            .clickable(
                                interactionSource = src,
                                indication = null,
                                enabled = !item.disabled,
                            ) {
                                performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                                onSelect(item.id)
                            }
                            .padding(horizontal = 15.dp)
                            .zIndex(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (item.icon != null) {
                            InfinityGlyph(
                                icon = item.icon,
                                contentDescription = null,
                                tint = fg,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Text(
                            text = item.label,
                            color = fg,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Translucent Infinity UI floating header bar with optional status bar padding & action pills.
 */
@Composable
fun InfinityTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    applyStatusBarsPadding: Boolean = true,
) {
    val palette = InfinityTokens.palette()
    InfinitySurface(
        variant = InfinitySurfaceVariant.BAR,
        shape = RoundedCornerShape(
            bottomStart = InfinityTokens.RadiusCard,
            bottomEnd = InfinityTokens.RadiusCard,
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (applyStatusBarsPadding) Modifier.statusBarsPadding() else Modifier)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (leading != null) leading()
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = palette.foreground,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = palette.mutedForeground,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (trailing != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = trailing,
                )
            }
        }
    }
}

/**
 * Pure native Infinity UI switch — zero Material 3 checkmark/X toggle.
 * Frosted pill track (`50x30.dp`) with spring-sliding luminous thumb & haptic tick.
 */
@Composable
fun InfinitySwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val palette = InfinityTokens.palette()
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val trackW = 50.dp
    val trackH = 30.dp
    val thumbSize = 24.dp
    val pad = 3.dp
    val enhancedSwitch = LocalEnhancedTexturesEnabled.current
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) trackW - thumbSize - pad else pad,
        animationSpec = if (enhancedSwitch) InfinityMotion.rubberPressSpring() else InfinityMotion.switchSpring(),
        label = "inf_switch_x",
    )
    val trackColor by animateColorAsState(
        targetValue = when {
            checked -> if (palette.isDark) palette.accent else palette.primary
            palette.isDark -> Color.White.copy(alpha = 0.12f)
            else -> Color(0xFF101218).copy(alpha = 0.14f)
        },
        animationSpec = InfinityMotion.fastTween(),
        label = "inf_switch_track",
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) Color.White else palette.foreground.copy(alpha = if (palette.isDark) 0.88f else 1f),
        animationSpec = InfinityMotion.fastTween(),
        label = "inf_switch_thumb",
    )

    Box(
        modifier = modifier
            .size(width = trackW, height = trackH)
            .infinityPress(interactionSource = interactionSource, enabled = enabled, pressedScale = 0.94f)
            .graphicsLayer { alpha = if (enabled) 1f else 0.42f }
            .clip(CircleShape)
            .background(trackColor, CircleShape)
            .oxytocinGlassSheen(shape = CircleShape, subtle = true)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
            ) {
                performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(thumbSize)
                .shadow(elevation = if (checked) 4.dp else 2.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(thumbColor, CircleShape),
        )
    }
}

/**
 * Pure native Infinity UI continuous slider — zero Material 3 track/thumb.
 * Razor-clean hairline bar that expands slightly when grabbed with glowing fill & haptic detents.
 */
@Composable
fun InfinitySlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChangeFinished: (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    val palette = InfinityTokens.palette()
    val view = LocalView.current
    var isDragging by remember { mutableStateOf(false) }
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    val trackHeight by animateDpAsState(
        targetValue = if (isDragging) 6.dp else 4.dp,
        animationSpec = InfinityMotion.pressSpring(),
        label = "inf_slider_h",
    )
    val thumbSize by animateDpAsState(
        targetValue = if (isDragging) 20.dp else 14.dp,
        animationSpec = InfinityMotion.pressSpring(),
        label = "inf_slider_thumb",
    )

    fun updateFromX(x: Float) {
        val nextFrac = (x / trackWidthPx).coerceIn(0f, 1f)
        val nextVal = valueRange.start + nextFrac * span
        onValueChange(nextVal)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(32.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.42f }
            .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    performInfinityHaptic(view, InfinityHapticKind.TICK)
                    updateFromX(offset.x)
                    onValueChangeFinished?.invoke()
                }
            }
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        performInfinityHaptic(view, InfinityHapticKind.GESTURE_START)
                        updateFromX(offset.x)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        updateFromX(change.position.x)
                    },
                    onDragEnd = {
                        isDragging = false
                        onValueChangeFinished?.invoke()
                    },
                    onDragCancel = {
                        isDragging = false
                        onValueChangeFinished?.invoke()
                    },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        // Inactive track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .clip(CircleShape)
                .background(
                    if (palette.isDark) Color.White.copy(alpha = 0.14f)
                    else Color(0xFF101218).copy(alpha = 0.12f),
                    CircleShape,
                ),
        )
        // Active luminous track fill
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .height(trackHeight)
                .clip(CircleShape)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            palette.primary.copy(alpha = 0.85f),
                            palette.primary,
                        )
                    ),
                    CircleShape,
                ),
        )
        // Thumb aligned to fraction
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val density = LocalDensity.current
            val travelPx = with(density) { (maxWidth - thumbSize).toPx().coerceAtLeast(0f) }
            Box(
                modifier = Modifier
                    .offset { IntOffset((travelPx * fraction).roundToInt(), 0) }
                    .size(thumbSize)
                    .shadow(elevation = if (isDragging) 8.dp else 3.dp, shape = CircleShape)
                    .clip(CircleShape)
                    .background(Color.White, CircleShape),
            )
        }
    }
}

/**
 * Shared 20.dp rounded smoked-glass section card for Settings, Sheets, and Library groups.
 */
@Composable
fun InfinitySectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = InfinityTokens.palette()
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!title.isNullOrBlank()) {
            Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                Text(
                    text = title,
                    color = palette.foreground,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.02.sp,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = palette.mutedForeground,
                        fontSize = 11.5.sp,
                        maxLines = 2,
                    )
                }
            }
        }
        InfinitySurface(
            variant = InfinitySurfaceVariant.CARD,
            shape = RoundedCornerShape(InfinityTokens.RadiusCard),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content,
            )
        }
    }
}

/**
 * Clean frameless/pressed Infinity UI list row with nested radius icon/artwork slot.
 */
@Composable
fun InfinityListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    horizontalPadding: Dp = 12.dp,
    verticalPadding: Dp = 10.dp,
) {
    val palette = InfinityTokens.palette()
    val view = LocalView.current
    val src = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(InfinityTokens.RadiusInner))
            .then(
                if (onClick != null) {
                    Modifier
                        .infinityPress(src, pressedScale = 0.985f)
                        .clickable(interactionSource = src, indication = null) {
                            performInfinityHaptic(view, InfinityHapticKind.TICK)
                            onClick()
                        }
                } else Modifier
            )
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (leading != null) leading()
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                color = palette.foreground,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = palette.mutedForeground,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) trailing()
    }
}

/**
 * Clean 12.dp rounded smoked-glass icon tile (replaces Material You scalloped/cookie icon badges).
 */
@Composable
fun InfinityIconBadge(
    icon: MaterialSymbolIcon,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    iconSize: Dp = 18.dp,
    tint: Color? = null,
    containerColor: Color? = null,
) {
    val palette = InfinityTokens.palette()
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(
                containerColor ?: if (palette.isDark) Color.White.copy(alpha = 0.08f)
                else Color(0xFF101218).copy(alpha = 0.06f),
                RoundedCornerShape(12.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        InfinityGlyph(
            icon = icon,
            contentDescription = contentDescription,
            tint = tint ?: palette.foreground,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Slim floating 3.dp pill scrollbar indicator (replaces fat Material scrollbars).
 */
@Composable
fun InfinityScrollbar(
    progress: Float,
    visible: Boolean,
    modifier: Modifier = Modifier,
    thumbHeight: Dp = 44.dp,
) {
    val palette = InfinityTokens.palette()
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = InfinityMotion.fastTween(),
        label = "inf_scrollbar_alpha",
    )
    if (alpha <= 0.01f) return
    BoxWithConstraints(
        modifier = modifier
            .width(3.dp)
            .fillMaxHeight()
            .graphicsLayer { this.alpha = alpha }
            .clip(CircleShape)
            .background(palette.foreground.copy(alpha = 0.12f), CircleShape),
    ) {
        val density = LocalDensity.current
        val travel = with(density) { (maxHeight - thumbHeight).toPx().coerceAtLeast(0f) }
        Box(
            modifier = Modifier
                .offset { IntOffset(0, (travel * progress.coerceIn(0f, 1f)).roundToInt()) }
                .width(3.dp)
                .height(thumbHeight)
                .clip(CircleShape)
                .background(palette.foreground.copy(alpha = 0.65f), CircleShape),
        )
    }
}

/**
 * Translucent dialog shell (`SHEET` surface radius 24dp) matching `ConfirmDialog.tsx`.
 */
@Composable
fun InfinityDialogContainer(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    InfinitySurface(
        variant = InfinitySurfaceVariant.SHEET,
        shape = RoundedCornerShape(24.dp),
        strongBorder = true,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content,
        )
    }
}

@Composable
fun InfinityHairlineDivider(
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 0.dp,
) {
    val palette = InfinityTokens.palette()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
            .height(1.dp)
            .background(palette.dividerHairline),
    )
}
