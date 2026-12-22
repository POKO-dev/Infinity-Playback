/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package chromahub.rhythm.app.shared.presentation.components.common

import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.shared.presentation.components.icons.Icon

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

import chromahub.rhythm.app.shared.presentation.infinity.InfinityMotion
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurface
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurfaceVariant
import chromahub.rhythm.app.shared.presentation.infinity.InfinityTokens
import chromahub.rhythm.app.shared.presentation.infinity.infinityPress

/**
 * Infinity UI segmented button group with translucent pill track and calibrated press motion.
 */
@Composable
fun ExpressiveButtonGroup(
    items: List<String>,
    selectedIndex: Int,
    onItemClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    buttonHeight: Dp = 44.dp,
    containerColor: Color = Color.Transparent,
    selectedButtonColor: Color = MaterialTheme.colorScheme.primary,
    unselectedButtonColor: Color = Color.Transparent,
    selectedContentColor: Color = MaterialTheme.colorScheme.onPrimary,
    unselectedContentColor: Color = InfinityTokens.palette().foreground.copy(alpha = 0.82f),
    showCheckIcon: Boolean = true,
    enabled: Boolean = true
) {
    InfinitySurface(
        variant = InfinitySurfaceVariant.BAR,
        shape = CircleShape,
        borderWidth = 0.5.dp,
        customTint = if (containerColor == Color.Transparent) null else containerColor,
        modifier = modifier
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f },
    ) {
        Row(
            modifier = Modifier
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, title ->
                val isSelected = selectedIndex == index
                val interactionSource = remember { MutableInteractionSource() }

                val buttonColor by animateColorAsState(
                    targetValue = if (isSelected) selectedButtonColor else unselectedButtonColor,
                    animationSpec = InfinityMotion.fastTween(),
                    label = "ButtonColor"
                )

                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) selectedContentColor else unselectedContentColor,
                    animationSpec = InfinityMotion.fastTween(),
                    label = "ContentColor"
                )

                val checkIconAlpha by animateFloatAsState(
                    targetValue = if (isSelected && showCheckIcon) 1f else 0f,
                    animationSpec = InfinityMotion.fastTween(),
                    label = "CheckIconAlpha"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(buttonHeight - 4.dp)
                        .infinityPress(interactionSource = interactionSource, enabled = enabled)
                        .clip(CircleShape)
                        .background(buttonColor, CircleShape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            enabled = enabled,
                        ) { onItemClick(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    ) {
                        if (showCheckIcon && isSelected && checkIconAlpha > 0f) {
                            Icon(
                                imageVector = RhythmIcons.Check,
                                contentDescription = null,
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(16.dp),
                                tint = contentColor.copy(alpha = checkIconAlpha)
                            )
                        }

                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            color = contentColor,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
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
        buttonHeight = 40.dp,
        showCheckIcon = false
    )
}
