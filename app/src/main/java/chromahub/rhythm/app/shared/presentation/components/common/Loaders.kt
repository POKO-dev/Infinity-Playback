/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.common

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Pure Infinity UI sleek progress capsule (zero Material You wavy bars).
 */
@Composable
fun InfinityLinearProgressBar(
    modifier: Modifier = Modifier,
    progress: Float? = null,
    color: Color = MaterialTheme.colorScheme.onBackground,
    trackColor: Color = color.copy(alpha = 0.14f),
    height: Dp = 4.dp,
) {
    val barMod = modifier
        .fillMaxWidth()
        .height(height)
        .clip(CircleShape)
        .background(trackColor, CircleShape)

    if (progress != null) {
        val animated by animateFloatAsState(
            targetValue = progress.coerceIn(0f, 1f),
            animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
            label = "inf_linear_progress",
        )
        Box(modifier = barMod) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animated.coerceAtLeast(0.01f))
                    .clip(CircleShape)
                    .background(color, CircleShape),
            )
        }
    } else {
        val transition = rememberInfiniteTransition(label = "inf_linear_indet")
        val shift by transition.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "inf_linear_shift",
        )
        Box(modifier = barMod) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.36f)
                    .graphicsLayer { translationX = size.width * (shift / 0.36f) }
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.9f), CircleShape),
            )
        }
    }
}

/**
 * Pure Infinity UI sleek rounded spinner (zero Material You wavy or 4-color spinners).
 */
@Composable
fun InfinitySpinner(
    modifier: Modifier = Modifier,
    progress: Float? = null,
    color: Color = MaterialTheme.colorScheme.onBackground,
    trackColor: Color = color.copy(alpha = 0.14f),
    strokeWidth: Dp = 2.5.dp,
) {
    if (progress != null) {
        val animated by animateFloatAsState(
            targetValue = progress.coerceIn(0f, 1f),
            animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
            label = "inf_circular_progress",
        )
        CircularProgressIndicator(
            progress = { animated },
            modifier = modifier,
            color = color,
            trackColor = trackColor,
            strokeWidth = strokeWidth,
            strokeCap = StrokeCap.Round,
        )
    } else {
        CircularProgressIndicator(
            modifier = modifier,
            color = color,
            trackColor = trackColor,
            strokeWidth = strokeWidth,
            strokeCap = StrokeCap.Round,
        )
    }
}

@Composable
fun M3LinearLoader(
    modifier: Modifier = Modifier,
    progress: Float? = null,
    color: Color = MaterialTheme.colorScheme.onBackground,
    trackColor: Color = color.copy(alpha = 0.14f),
    showTrackGap: Boolean = false,
    showStopIndicator: Boolean = false,
    fourColor: Boolean = false,
    isExpressive: Boolean = false,
) {
    InfinityLinearProgressBar(
        modifier = modifier,
        progress = progress,
        color = color,
        trackColor = trackColor,
    )
}

@Composable
fun M3CircularLoader(
    modifier: Modifier = Modifier,
    progress: Float? = null,
    color: Color = MaterialTheme.colorScheme.onBackground,
    trackColor: Color = color.copy(alpha = 0.14f),
    strokeWidth: Float = 2.5f,
    showTrackGap: Boolean = false,
    fourColor: Boolean = false,
    isExpressive: Boolean = false,
) {
    InfinitySpinner(
        modifier = modifier,
        progress = progress,
        color = color,
        trackColor = trackColor,
        strokeWidth = strokeWidth.coerceIn(1.5f, 5f).dp,
    )
}

@Composable
fun M3FourColorCircularLoader(
    modifier: Modifier = Modifier,
    strokeWidth: Float = 2.5f,
    isExpressive: Boolean = false,
) {
    InfinitySpinner(
        modifier = modifier,
        strokeWidth = strokeWidth.coerceIn(1.5f, 5f).dp,
    )
}

@Composable
fun M3FourColorLinearLoader(
    modifier: Modifier = Modifier,
    isExpressive: Boolean = false,
) {
    InfinityLinearProgressBar(modifier = modifier)
}

@Composable
fun M3PulseLoader(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onBackground,
    isExpressive: Boolean = false,
) {
    M3DotLoader(modifier = modifier, color = color)
}

@Composable
fun SimpleCircularLoader(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    strokeWidth: Dp = 2.dp,
    color: Color = MaterialTheme.colorScheme.onBackground,
    isExpressive: Boolean = false,
) {
    InfinitySpinner(
        modifier = modifier.size(size),
        color = color,
        strokeWidth = strokeWidth,
    )
}

@Composable
fun M3BufferedLinearLoader(
    progress: Float,
    buffer: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onBackground,
    trackColor: Color = color.copy(alpha = 0.12f),
    bufferColor: Color = color.copy(alpha = 0.28f),
    isExpressive: Boolean = false,
) {
    val safeProgress = progress.coerceIn(0f, 1f)
    val safeBuffer = buffer.coerceIn(safeProgress, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(CircleShape)
            .background(trackColor, CircleShape),
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(safeBuffer)
                .clip(CircleShape)
                .background(bufferColor, CircleShape),
        )
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(safeProgress)
                .clip(CircleShape)
                .background(color, CircleShape),
        )
    }
}

@Composable
fun M3SegmentedLoader(
    progress: Float,
    modifier: Modifier = Modifier,
    segmentCount: Int = 5,
    activeColor: Color = MaterialTheme.colorScheme.onBackground,
    inactiveColor: Color = activeColor.copy(alpha = 0.14f),
    showLabel: Boolean = false,
) {
    val count = segmentCount.coerceAtLeast(1)
    val active = (progress.coerceIn(0f, 1f) * count)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { idx ->
            val segFill = (active - idx).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(inactiveColor, CircleShape),
            ) {
                if (segFill > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(segFill)
                            .clip(CircleShape)
                            .background(activeColor, CircleShape),
                    )
                }
            }
        }
    }
}

@Composable
fun M3DotLoader(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onBackground,
    dotSize: Float = 6f,
    dotCount: Int = 3,
) {
    val transition = rememberInfiniteTransition(label = "inf_dot_loader")
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy((dotSize * 0.8f).dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(dotCount.coerceIn(2, 5)) { idx ->
            val alpha by transition.animateFloat(
                initialValue = 0.28f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 520, delayMillis = idx * 140, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "inf_dot_alpha_$idx",
            )
            val lift by transition.animateFloat(
                initialValue = 0f,
                targetValue = -3f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 520, delayMillis = idx * 140, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "inf_dot_lift_$idx",
            )
            Box(
                modifier = Modifier
                    .size(dotSize.dp)
                    .offset(y = lift.dp)
                    .graphicsLayer { this.alpha = alpha }
                    .clip(CircleShape)
                    .background(color, CircleShape),
            )
        }
    }
}

@Composable
fun M3BrandedLoader(
    modifier: Modifier = Modifier,
    progress: Float? = null,
    color: Color = MaterialTheme.colorScheme.onBackground,
    trackColor: Color = color.copy(alpha = 0.14f),
    surfaceColor: Color = MaterialTheme.colorScheme.surface,
    showLabel: Boolean = false,
) {
    InfinitySpinner(
        modifier = modifier,
        progress = progress,
        color = color,
        trackColor = trackColor,
    )
}

@Composable
fun M3StepProgressIndicator(
    currentStep: Int,
    totalSteps: Int,
    modifier: Modifier = Modifier,
    activeColor: Color = MaterialTheme.colorScheme.onBackground,
    completedColor: Color = activeColor.copy(alpha = 0.7f),
    inactiveColor: Color = activeColor.copy(alpha = 0.14f),
) {
    val progress = if (totalSteps > 0) currentStep.toFloat() / totalSteps.toFloat() else 0f
    InfinityLinearProgressBar(
        modifier = modifier,
        progress = progress,
        color = activeColor,
        trackColor = inactiveColor,
    )
}
