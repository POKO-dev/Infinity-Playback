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
 * Clean feathered top-edge studio light catch matching the subtle bottom-bar glass reference.
 * Zero full-outline border ring, zero milky full-height wash. Active ONLY when Enhanced Textures
 * is enabled and matches [textureTarget]. When HDR is also active, promotes the top light catch
 * cleanly into true super-white `ColorSpaces.ExtendedSrgb` luminance.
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
    val hdr = LocalOxytocinHdrConfig.current
    val specGain = hdr.effectiveSpecularGain
    val rawTopLight = if (palette.isDark) {
        Color.White.copy(alpha = if (subtle) 0.14f else 0.24f)
    } else {
        Color.White.copy(alpha = if (subtle) 0.45f else 0.72f)
    }
    val topLight = if (hdr.uiHdrActive) {
        rawTopLight.toOxytocinHdrColor(gain = specGain, config = hdr)
    } else {
        rawTopLight
    }

    return this
        .clip(shape)
        .drawWithContent {
            drawContent()
            val sheenHeightPx = 1.75.dp.toPx()
            val insetPx = minOf(size.height * 0.42f, 14.dp.toPx())
            val w = (size.width - insetPx * 2f).coerceAtLeast(1f)
            // Soft horizontally-feathered top edge so light catch fades out smoothly at rounded corners
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to topLight.copy(alpha = topLight.alpha * 0.90f),
                    1.0f to Color.Transparent,
                    startY = 0f,
                    endY = sheenHeightPx,
                ),
                topLeft = Offset(insetPx, 0f),
                size = size.copy(width = w, height = sheenHeightPx),
            )
            // Subtle end fade caps on left & right of the light catch
            val featherW = (w * 0.16f).coerceAtLeast(1f)
            drawRect(
                brush = Brush.horizontalGradient(
                    0.0f to Color.Transparent,
                    1.0f to topLight.copy(alpha = topLight.alpha * 0.18f),
                    startX = insetPx - featherW * 0.4f,
                    endX = insetPx + featherW,
                ),
                topLeft = Offset(insetPx - featherW * 0.4f, 0f),
                size = size.copy(width = featherW * 1.4f, height = sheenHeightPx * 0.85f),
            )
            drawRect(
                brush = Brush.horizontalGradient(
                    0.0f to topLight.copy(alpha = topLight.alpha * 0.18f),
                    1.0f to Color.Transparent,
                    startX = size.width - insetPx - featherW,
                    endX = size.width - insetPx + featherW * 0.4f,
                ),
                topLeft = Offset(size.width - insetPx - featherW, 0f),
                size = size.copy(width = featherW * 1.4f, height = sheenHeightPx * 0.85f),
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
    val fillTint = rawFillTint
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
