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
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

/**
 * Studio-grade optical glass sheen (soft atmospheric top-to-center gloss wash + curved hairline
 * `0.75.dp` directional specular bevel rim). Active ONLY when Enhanced Textures is enabled and
 * matches [textureTarget]. Returns [this] unchanged when disabled (default OFF).
 */
@Composable
fun Modifier.oxytocinGlassSheen(
    shape: Shape,
    textureTarget: InfinityTextureTarget = InfinityTextureTarget.GENERAL,
    subtle: Boolean = false,
): Modifier {
    val enhancedEnabled = LocalEnhancedTexturesEnabled.current
    val enhancedScope = LocalEnhancedTexturesScope.current
    if (!enhancedEnabled || (enhancedScope != "ENTIRE_APP" && textureTarget != InfinityTextureTarget.BOTTOM_BAR)) {
        return this
    }
    val palette = InfinityTokens.palette()
    val glossTop = if (palette.isDark) {
        Color.White.copy(alpha = if (subtle) 0.045f else 0.065f)
    } else {
        Color.White.copy(alpha = if (subtle) 0.22f else 0.34f)
    }
    val topRim = if (palette.isDark) {
        Color.White.copy(alpha = if (subtle) 0.14f else 0.21f)
    } else {
        Color.White.copy(alpha = 0.76f)
    }
    val midRim = if (palette.isDark) {
        Color.White.copy(alpha = 0.035f)
    } else {
        Color.White.copy(alpha = 0.18f)
    }
    val bottomRim = if (palette.isDark) {
        palette.accent.copy(alpha = if (subtle) 0.08f else 0.13f)
    } else {
        palette.accent.copy(alpha = 0.14f)
    }
    return this
        .clip(shape)
        .drawWithContent {
            drawContent()
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to glossTop,
                    0.42f to Color.Transparent,
                    startY = 0f,
                    endY = size.height * 0.45f,
                ),
            )
            val outline = shape.createOutline(size, layoutDirection, this)
            drawOutline(
                outline = outline,
                brush = Brush.linearGradient(
                    0.0f to topRim,
                    0.34f to midRim,
                    0.72f to Color.Transparent,
                    1.0f to bottomRim,
                    start = Offset.Zero,
                    end = Offset(size.width * 0.45f, size.height),
                ),
                style = Stroke(width = 0.75.dp.toPx()),
            )
        }
}

/**
 * Core borderless translucent Infinity UI surface modifier with calibrated Haze blur.
 * When Enhanced Textures is enabled (OFF by default) and matches [textureTarget], adds
 * richer chromatic vibrancy and the curved optical glass sheen.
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
    textureTarget: InfinityTextureTarget = InfinityTextureTarget.GENERAL,
): Modifier {
    val palette = InfinityTokens.palette(clarity = clarity)
    val enhancedEnabled = LocalEnhancedTexturesEnabled.current
    val enhancedScope = LocalEnhancedTexturesScope.current
    val applyEnhancedTexture = enhancedEnabled && (
        enhancedScope == "ENTIRE_APP" || textureTarget == InfinityTextureTarget.BOTTOM_BAR
    )

    val rawFillTint = customTint ?: when (variant) {
        InfinitySurfaceVariant.BAR, InfinitySurfaceVariant.PILL -> palette.fillBar
        InfinitySurfaceVariant.SHEET -> palette.fillSheet
        InfinitySurfaceVariant.CONTROL, InfinitySurfaceVariant.LENS -> palette.fillControl
        InfinitySurfaceVariant.CARD -> palette.fillCard
    }
    val fillTint = if (applyEnhancedTexture && customTint == null) {
        lerp(rawFillTint, palette.accent.copy(alpha = rawFillTint.alpha), if (palette.isDark) 0.14f else 0.08f)
    } else {
        rawFillTint
    }
    val fallbackFill = customTint ?: when (variant) {
        InfinitySurfaceVariant.BAR, InfinitySurfaceVariant.PILL -> palette.fallbackBar
        InfinitySurfaceVariant.SHEET -> palette.fallbackSheet
        InfinitySurfaceVariant.CONTROL, InfinitySurfaceVariant.LENS -> palette.fallbackCard
        InfinitySurfaceVariant.CARD -> palette.fallbackCard
    }
    val borderColor = if (strongBorder) palette.borderStrong else palette.borderSubtle
    val scaledBlurRadius = variant.blurRadiusDp * InfinityTokens.blurScale(clarity)
    val noiseAmt = if (applyEnhancedTexture) 0.042f else 0.032f

    val base = this
        .clip(shape)
        .then(
            if (hazeState != null && blurEnabled) {
                val style = remember(fillTint, fallbackFill, scaledBlurRadius, noiseAmt) {
                    HazeBlurStyle {
                        blurEnabled(true)
                        blurRadius(scaledBlurRadius)
                        noiseFactor(noiseAmt)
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
        .oxytocinGlassSheen(shape = shape, textureTarget = textureTarget)
        .then(
            if (borderWidth > 0.dp) {
                Modifier.border(BorderStroke(borderWidth, borderColor), shape)
            } else {
                Modifier
            }
        )
}

/**
 * Primary borderless translucent container primitive matching Oxytocin's surface system.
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
    textureTarget: InfinityTextureTarget = InfinityTextureTarget.GENERAL,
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
            textureTarget = textureTarget,
        ),
    ) {
        CompositionLocalProvider(LocalContentColor provides resolvedContentColor) {
            content()
        }
    }
}
