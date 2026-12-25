/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package chromahub.rhythm.app.shared.presentation.components.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.shared.presentation.infinity.InfinityHapticKind
import chromahub.rhythm.app.shared.presentation.infinity.InfinityMotion
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurface
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurfaceVariant
import chromahub.rhythm.app.shared.presentation.infinity.InfinityTokens
import chromahub.rhythm.app.shared.presentation.infinity.infinityPress
import chromahub.rhythm.app.shared.presentation.infinity.performInfinityHaptic
import kotlin.math.roundToInt

/**
 * Borderless sliding-pill segmented control backed by live frosted surface physics.
 * Preserves public signature so all callers upgrade cleanly with zero breakage.
 */
@Composable
fun ExpressiveButtonGroup(
    items: List<String>,
    selectedIndex: Int,
    onItemClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    buttonHeight: Dp = 42.dp,
    containerColor: Color = Color.Transparent,
    selectedButtonColor: Color = InfinityTokens.palette().dockPuckFill,
    unselectedButtonColor: Color = Color.Transparent,
    selectedContentColor: Color = InfinityTokens.palette().foreground,
    unselectedContentColor: Color = InfinityTokens.palette().mutedForeground,
    showCheckIcon: Boolean = false,
    enabled: Boolean = true
) {
    if (items.isEmpty()) return
    val view = LocalView.current
    val density = LocalDensity.current
    val safeIndex = selectedIndex.coerceIn(0, items.lastIndex)

    InfinitySurface(
        variant = InfinitySurfaceVariant.BAR,
        shape = CircleShape,
        borderWidth = 0.dp,
        customTint = if (containerColor == Color.Transparent) null else containerColor,
        modifier = modifier
            .height(buttonHeight + 6.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f },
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
            val indicatorOffsetPx by animateFloatAsState(
                targetValue = slotWidthPx * safeIndex,
                animationSpec = InfinityMotion.lensSpring(),
                label = "inf_btn_group_pill_x",
            )
            val pillFill by animateColorAsState(
                targetValue = selectedButtonColor,
                animationSpec = InfinityMotion.fastTween(),
                label = "inf_btn_group_pill_bg",
            )

            Box(
                modifier = Modifier
                    .offset { IntOffset(indicatorOffsetPx.roundToInt(), 0) }
                    .width(slotWidth)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(pillFill, CircleShape),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEachIndexed { index, title ->
                    val isSelected = safeIndex == index
                    val interactionSource = remember { MutableInteractionSource() }
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) selectedContentColor else unselectedContentColor,
                        animationSpec = InfinityMotion.fastTween(),
                        label = "inf_btn_group_fg",
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .infinityPress(interactionSource = interactionSource, enabled = enabled)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                enabled = enabled,
                            ) {
                                performInfinityHaptic(view, InfinityHapticKind.SEGMENT)
                                onItemClick(index)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        ) {
                            if (showCheckIcon && isSelected) {
                                Icon(
                                    imageVector = RhythmIcons.Check,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .padding(end = 5.dp)
                                        .size(15.dp),
                                    tint = contentColor,
                                )
                            }
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = contentColor,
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
}

/**
 * Compact variant of ExpressiveButtonGroup with smaller height and tighter spacing.
 */
@Composable
fun ExpressiveButtonGroupCompact(
    items: List<String>,
    selectedIndex: Int,
    onItemClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    ExpressiveButtonGroup(
        items = items,
        selectedIndex = selectedIndex,
        onItemClick = onItemClick,
        modifier = modifier,
        buttonHeight = 36.dp,
        showCheckIcon = false
    )
}
