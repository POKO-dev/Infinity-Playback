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
 * Core translucent Infinity UI surface modifier with calibrated Haze blur,
 * smoked obsidian / frosted porcelain tint, hairline border, and specular top rim.
 */
@Composable
fun Modifier.infinitySurfaceModifier(
    variant: InfinitySurfaceVariant = InfinitySurfaceVariant.CARD,
    shape: Shape = variant.toShape(),
    hazeState: HazeState? = LocalInfinityHazeState.current,
    blurEnabled: Boolean = LocalInfinityBlurEnabled.current,
    clarity: Float = LocalInfinityClarity.current,
    customTint: Color? = null,
    borderWidth: Dp = 1.dp,
    strongBorder: Boolean = variant == InfinitySurfaceVariant.BAR ||
        variant == InfinitySurfaceVariant.PILL ||
        variant == InfinitySurfaceVariant.SHEET,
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

    return base
        .then(
            if (borderWidth > 0.dp) {
                Modifier.border(BorderStroke(borderWidth, borderColor), shape)
            } else {
                Modifier
            }
        )
        .drawWithContent {
            drawContent()
            // Subtle tapered specular top rim (CSS `inset 0 1px 0`).
            val rimBrush = Brush.horizontalGradient(
                0f to Color.Transparent,
                0.18f to topEdgeColor,
                0.5f to topEdgeColor.copy(alpha = (topEdgeColor.alpha * 1.15f).coerceAtMost(1f)),
                0.82f to topEdgeColor,
                1f to Color.Transparent,
            )
            drawLine(
                brush = rimBrush,
                start = Offset(x = size.width * 0.04f, y = 0.5.dp.toPx()),
                end = Offset(x = size.width * 0.96f, y = 0.5.dp.toPx()),
                strokeWidth = 0.85.dp.toPx(),
            )
        }
}

/**
 * Primary translucent container primitive matching `infinity-ui/src/components/Surface.tsx`.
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
    borderWidth: Dp = 1.dp,
    strongBorder: Boolean = variant == InfinitySurfaceVariant.BAR ||
        variant == InfinitySurfaceVariant.PILL ||
        variant == InfinitySurfaceVariant.SHEET,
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
