/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.infinity

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import chromahub.rhythm.app.shared.presentation.components.icons.Icon as RhythmGlyphIcon
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import kotlin.math.roundToInt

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
    val icon: Any,
    val selectedIcon: Any = icon,
    val badge: Int = 0,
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
 * Tactile pill or card button matching `SurfaceButton.tsx`.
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
    val shape = if (pill) RoundedCornerShape(999.dp) else RoundedCornerShape(16.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val bgColor = when (tone) {
        InfinityButtonTone.ACCENT -> palette.primary
        InfinityButtonTone.DANGER -> MaterialTheme.colorScheme.error
        InfinityButtonTone.SURFACE -> null
    }
    val fgColor = when (tone) {
        InfinityButtonTone.ACCENT -> palette.onPrimary
        InfinityButtonTone.DANGER -> MaterialTheme.colorScheme.onError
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
            onClick = onClick,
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
) {
    val palette = InfinityTokens.palette()
    val interactionSource = remember { MutableInteractionSource() }
    val accentBg = when (tone) {
        InfinityButtonTone.ACCENT -> palette.primary
        InfinityButtonTone.DANGER -> MaterialTheme.colorScheme.error
        InfinityButtonTone.SURFACE -> null
    }
    val iconColor = tint ?: when (tone) {
        InfinityButtonTone.ACCENT -> palette.onPrimary
        InfinityButtonTone.DANGER -> MaterialTheme.colorScheme.onError
        InfinityButtonTone.SURFACE -> palette.foreground
    }

    Box(
        modifier = modifier
            .size(size)
            .infinityPress(interactionSource = interactionSource, enabled = enabled)
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .then(
                if (accentBg != null) {
                    Modifier.clip(CircleShape).background(accentBg, CircleShape)
                } else {
                    Modifier.infinitySurfaceModifier(
                        variant = InfinitySurfaceVariant.PILL,
                        shape = CircleShape,
                    )
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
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
 * Floating capsule bottom navigation bar with sliding indicator lens,
 * touch-scrubbing across items, and optional detached circular action pill
 * matching `infinity-ui/src/components/FloatingDock.tsx`.
 */
@Composable
fun <K> InfinityFloatingDock(
    items: List<InfinityDockItem<K>>,
    selected: K,
    onSelect: (K) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    moreIcon: Any? = null,
    moreLabel: String = "More",
    onMoreClick: (() -> Unit)? = null,
    moreOnLeft: Boolean = false,
    applyNavigationBarsPadding: Boolean = true,
) {
    if (items.isEmpty()) return
    val palette = InfinityTokens.palette()
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val activeIdx = items.indexOfFirst { it.id == selected }.coerceAtLeast(0)
    var barWidthPx by remember { mutableIntStateOf(0) }
    var scrubIndex by remember { mutableIntStateOf(-1) }
    val targetIdx = if (scrubIndex in items.indices) scrubIndex else activeIdx

    val dockHeight by animateDpAsState(
        targetValue = if (compact) 46.dp else InfinityTokens.BottomDockHeight,
        animationSpec = InfinityMotion.baseTween(),
        label = "inf_dock_height",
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
        if (moreOnLeft && moreIcon != null && onMoreClick != null) {
            InfinityIconPillAny(
                icon = moreIcon,
                contentDescription = moreLabel,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onMoreClick()
                },
                size = dockHeight,
                iconSize = if (compact) 18.dp else 20.dp,
            )
        }
        InfinitySurface(
            variant = InfinitySurfaceVariant.BAR,
            shape = CircleShape,
            strongBorder = true,
            modifier = Modifier
                .weight(1f, fill = false)
                .widthIn(max = if (compact) 260.dp else 400.dp)
                .fillMaxWidth()
                .height(dockHeight)
                .onGloballyPositioned { barWidthPx = it.size.width }
                .pointerInput(items) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            if (barWidthPx > 0) {
                                val idx = ((offset.x / barWidthPx) * items.size)
                                    .toInt()
                                    .coerceIn(0, items.lastIndex)
                                if (idx != scrubIndex) {
                                    scrubIndex = idx
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            if (barWidthPx > 0) {
                                val idx = ((change.position.x / barWidthPx) * items.size)
                                    .toInt()
                                    .coerceIn(0, items.lastIndex)
                                if (idx != scrubIndex) {
                                    scrubIndex = idx
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        },
                        onDragEnd = {
                            if (scrubIndex in items.indices) {
                                onSelect(items[scrubIndex].id)
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            scrubIndex = -1
                        },
                        onDragCancel = { scrubIndex = -1 },
                    )
                },
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(4.dp),
            ) {
                val slotWidth = maxWidth / items.size
                val lensOffsetX by animateDpAsState(
                    targetValue = slotWidth * targetIdx,
                    animationSpec = InfinityMotion.lensSpring(),
                    label = "inf_dock_lens_x",
                )

                // Sliding frosted lens puck behind active item
                Box(
                    modifier = Modifier
                        .offset { IntOffset(with(density) { lensOffsetX.roundToPx() }, 0) }
                        .width(slotWidth)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(palette.dockPuckFill, CircleShape)
                        .border(BorderStroke(1.dp, palette.dockPuckBorder), CircleShape),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items.forEachIndexed { index, item ->
                        val isActive = index == targetIdx
                        val tint by animateColorAsState(
                            targetValue = if (isActive) palette.primary else palette.foreground.copy(alpha = 0.72f),
                            animationSpec = InfinityMotion.fastTween(),
                            label = "inf_dock_item_tint",
                        )
                        val tileSource = remember { MutableInteractionSource() }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .infinityPress(tileSource)
                                .clickable(
                                    interactionSource = tileSource,
                                    indication = null,
                                ) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelect(item.id)
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            InfinityGlyph(
                                icon = if (isActive) item.selectedIcon else item.icon,
                                contentDescription = item.label,
                                tint = tint,
                                modifier = Modifier.size(if (compact) 18.dp else 20.dp),
                            )
                            if (!compact) {
                                Text(
                                    text = item.label,
                                    color = tint,
                                    fontSize = 10.sp,
                                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    letterSpacing = 0.01.sp,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!moreOnLeft && moreIcon != null && onMoreClick != null) {
            InfinityIconPillAny(
                icon = moreIcon,
                contentDescription = moreLabel,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onMoreClick()
                },
                size = dockHeight,
                iconSize = if (compact) 18.dp else 20.dp,
            )
        }
    }
}

/**
 * Sliding segmented pill rail with animated primary lens indicator
 * matching `infinity-ui/src/components/SegmentedRail.tsx`.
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
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val pillHeight = if (compact) 34.dp else 40.dp
    val bounds = remember { mutableStateMapOf<Any?, Pair<Float, Float>>() }
    val activeBounds = bounds[selected]

    InfinitySurface(
        variant = InfinitySurfaceVariant.BAR,
        shape = CircleShape,
        strongBorder = true,
        modifier = modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .height(pillHeight + 8.dp),
    ) {
        val scrollState = rememberScrollState()
        Box(
            modifier = Modifier
                .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier.horizontalScroll(scrollState))
                .padding(4.dp),
        ) {
            if (activeBounds != null) {
                val targetX by animateFloatAsState(
                    targetValue = activeBounds.first,
                    animationSpec = InfinityMotion.lensSpring(),
                    label = "inf_seg_lens_x",
                )
                val targetW by animateFloatAsState(
                    targetValue = activeBounds.second,
                    animationSpec = InfinityMotion.lensSpring(),
                    label = "inf_seg_lens_w",
                )
                Box(
                    modifier = Modifier
                        .offset { IntOffset(targetX.roundToInt(), 0) }
                        .width(with(density) { targetW.toDp() })
                        .height(pillHeight)
                        .clip(CircleShape)
                        .background(palette.primary, CircleShape),
                )
            }

            Row(
                modifier = if (fullWidth) Modifier.fillMaxWidth() else Modifier,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { item ->
                    val isSelected = item.id == selected
                    val textColor by animateColorAsState(
                        targetValue = when {
                            isSelected -> palette.onPrimary
                            item.disabled -> palette.foreground.copy(alpha = 0.35f)
                            else -> palette.foreground.copy(alpha = 0.82f)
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
                            .infinityPress(src, enabled = !item.disabled)
                            .clickable(
                                interactionSource = src,
                                indication = null,
                                enabled = !item.disabled,
                            ) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(item.id)
                            }
                            .padding(horizontal = if (compact) 12.dp else 14.dp)
                            .zIndex(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (item.icon != null) {
                            InfinityGlyph(
                                icon = item.icon,
                                contentDescription = null,
                                tint = textColor,
                                modifier = Modifier.size(if (compact) 14.dp else 16.dp),
                            )
                        }
                        Text(
                            text = item.label,
                            color = textColor,
                            fontSize = if (compact) 12.sp else 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (item.count != null) {
                            Text(
                                text = item.count.toString(),
                                color = textColor.copy(alpha = if (isSelected) 0.85f else 0.65f),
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
        shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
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
 * Clean Infinity UI switch matching translucent track + crisp accent thumb.
 */
@Composable
fun InfinitySwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val palette = InfinityTokens.palette()
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = palette.onPrimary,
            checkedTrackColor = palette.primary,
            checkedBorderColor = palette.primary,
            uncheckedThumbColor = palette.foreground.copy(alpha = 0.8f),
            uncheckedTrackColor = palette.foreground.copy(alpha = 0.14f),
            uncheckedBorderColor = palette.borderStrong,
        ),
    )
}

/**
 * Calibrated continuous slider styled after `infinity-ui/src/components/RangeSlider.tsx`.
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
    Slider(
        value = value.coerceIn(valueRange.start, valueRange.endInclusive),
        onValueChange = onValueChange,
        valueRange = valueRange,
        onValueChangeFinished = onValueChangeFinished,
        enabled = enabled,
        modifier = modifier,
        colors = SliderDefaults.colors(
            thumbColor = palette.foreground,
            activeTrackColor = palette.primary,
            inactiveTrackColor = palette.foreground.copy(alpha = 0.16f),
            activeTickColor = Color.Transparent,
            inactiveTickColor = Color.Transparent,
        ),
    )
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
