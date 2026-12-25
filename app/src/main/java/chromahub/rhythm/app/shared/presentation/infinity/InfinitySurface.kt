/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.infinity

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

/**
 * Core borderless translucent Infinity UI surface modifier with calibrated Haze blur
 * and smoked obsidian / frosted porcelain tonal elevation (Mochy liquid glass philosophy).
 */
@Composable
fun Modifier.infinitySurfaceModifier(
    variant: InfinitySurfaceVariant = InfinitySurfaceVariant.CARD,
    shape: Shape = variant.toShape(),
    hazeState: HazeState? = LocalInfinityHazeState.current,
    blurEnabled: Boolean = LocalInfinityBlurEnabled.current,
    clarity: Float = LocalInfinityClarity.current,
    customTint: Color? = null,
    borderWidth: Dp = 0.dp,
    strongBorder: Boolean = false,
): Modifier {
    val palette = InfinityTokens.palette(clarity = clarity)
    val fillTint = customTint ?: when (variant) {
        InfinitySurfaceVariant.BAR, InfinitySurfaceVariant.PILL -> palette.fillBar
        InfinitySurfaceVariant.SHEET -> palette.fillSheet
        InfinitySurfaceVariant.CONTROL, InfinitySurfaceVariant.LENS -> palette.fillControl
        InfinitySurfaceVariant.CARD -> palette.fillCard
    }
    val fallbackFill = customTint ?: when (variant) {
        InfinitySurfaceVariant.BAR, InfinitySurfaceVariant.PILL -> palette.fallbackBar
        InfinitySurfaceVariant.SHEET -> palette.fallbackSheet
        InfinitySurfaceVariant.CONTROL, InfinitySurfaceVariant.LENS -> palette.fallbackCard
        InfinitySurfaceVariant.CARD -> palette.fallbackCard
    }
    val borderColor = if (strongBorder) palette.borderStrong else palette.borderSubtle
    val topEdgeColor = if (strongBorder) palette.topHighlightStrong else palette.topHighlight
    val scaledBlurRadius = variant.blurRadiusDp * InfinityTokens.blurScale(clarity)

    val base = this
        .clip(shape)
        .then(
            if (hazeState != null && blurEnabled) {
                val style = remember(fillTint, fallbackFill, scaledBlurRadius) {
                    HazeBlurStyle {
                        blurEnabled(true)
                        blurRadius(scaledBlurRadius)
                        noiseFactor(0.035f)
                        backgroundColor(Color.Transparent)
                        colorEffects(listOf(HazeColorEffect.tint(fillTint)))
                        fallbackColorEffect(HazeColorEffect.tint(fallbackFill))
                    }
                }
                Modifier.hazeBlur(
                    input = HazeInput.Sources(state = hazeState),
                    style = style,
                )
            } else {
                Modifier.background(color = fallbackFill, shape = shape)
            }
        )

    val sheenAlpha = when {
        variant == InfinitySurfaceVariant.SHEET -> 0.14f
        palette.isDark -> 0.24f
        else -> 0.42f
    }

    return base
        .drawWithContent {
            drawContent()
            val sheenHeightPx = 1.5.dp.toPx()
            drawRect(
                brush = Brush.verticalGradient(
                    0f to topEdgeColor.copy(alpha = sheenAlpha),
                    1f to Color.Transparent,
                    startY = 0f,
                    endY = sheenHeightPx,
                ),
                size = size.copy(height = sheenHeightPx),
            )
        }
        .then(
            if (borderWidth > 0.dp) {
                Modifier.border(BorderStroke(borderWidth, borderColor), shape)
            } else {
                Modifier
            }
        )
}

/**
 * Primary borderless translucent container primitive matching the Mochy × Infinity design system.
 */
@Composable
fun InfinitySurface(
    modifier: Modifier = Modifier,
    variant: InfinitySurfaceVariant = InfinitySurfaceVariant.CARD,
    shape: Shape = variant.toShape(),
    hazeState: HazeState? = LocalInfinityHazeState.current,
    blurEnabled: Boolean = LocalInfinityBlurEnabled.current,
    clarity: Float = LocalInfinityClarity.current,
    customTint: Color? = null,
    contentColor: Color? = null,
    borderWidth: Dp = 0.dp,
    strongBorder: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = InfinityTokens.palette(clarity = clarity)
    val resolvedContentColor = contentColor ?: palette.foreground
    Box(
        modifier = modifier.infinitySurfaceModifier(
            variant = variant,
            shape = shape,
            hazeState = hazeState,
            blurEnabled = blurEnabled,
            clarity = clarity,
            customTint = customTint,
            borderWidth = borderWidth,
            strongBorder = strongBorder,
        ),
    ) {
        CompositionLocalProvider(LocalContentColor provides resolvedContentColor) {
            content()
        }
    }
}
