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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

/**
 * Shape-adaptive optical studio light catch for Enhanced Textures (OFF by default).
 * - Wide bars, docks, mini-player & segmented rails: reproduces the clean v2.10.0 soft top-edge highlight.
 * - Circular / compact square buttons (e.g. Search circle, frosted action circles): smooth curved upper-rim
 *   crescent arc following the exact circle contour — zero awkward straight flat stripe on top.
 * - Cards & sheets: restrained, thinner top lip catch tailored to taller surfaces.
 *
 * Zero full-outline border ring, zero milky full-height wash, zero accent tint muddying.
 * When HDR is active, promotes the top highlight into true `ColorSpaces.ExtendedSrgb` luminance.
 */
@Composable
fun Modifier.oxytocinGlassSheen(
    shape: Shape,
    textureTarget: InfinityTextureTarget = InfinityTextureTarget.GENERAL,
    subtle: Boolean = false,
    variant: InfinitySurfaceVariant = InfinitySurfaceVariant.PILL,
): Modifier {
    val enhancedEnabled = LocalEnhancedTexturesEnabled.current
    val enhancedScope = LocalEnhancedTexturesScope.current
    if (!enhancedEnabled || (enhancedScope != "ENTIRE_APP" && textureTarget != InfinityTextureTarget.BOTTOM_BAR)) {
        return this
    }
    val palette = InfinityTokens.palette()
    val hdr = LocalOxytocinHdrConfig.current
    val specGain = hdr.effectiveSpecularGain
    val rawTopLight = palette.topHighlight
    val topLight = if (hdr.uiHdrActive) {
        rawTopLight.toOxytocinHdrColor(gain = specGain, config = hdr)
    } else {
        rawTopLight
    }

    return this
        .clip(shape)
        .drawWithContent {
            drawContent()
            if (size.width <= 1f || size.height <= 1f) return@drawWithContent

            if (size.width < size.height * 1.45f) {
                // Branch A: Circular / compact near-square buttons — curved top-rim lens crescent
                val strokePx = (if (subtle) 1.0.dp else 1.2.dp).toPx()
                val inset = strokePx * 0.65f
                val circleAlpha = when {
                    palette.isDark -> if (subtle) 0.14f else 0.22f
                    else -> if (subtle) 0.34f else 0.52f
                }
                drawArc(
                    brush = Brush.verticalGradient(
                        0.0f to topLight.copy(alpha = circleAlpha),
                        1.0f to Color.Transparent,
                        startY = 0f,
                        endY = size.height * 0.36f,
                    ),
                    startAngle = -142f,
                    sweepAngle = 104f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = Size(
                        (size.width - inset * 2f).coerceAtLeast(1f),
                        (size.height - inset * 2f).coerceAtLeast(1f),
                    ),
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            } else if (
                variant == InfinitySurfaceVariant.CARD ||
                variant == InfinitySurfaceVariant.SHEET ||
                size.height > 110.dp.toPx()
            ) {
                // Branch B: Cards & sheets — gentler, thinner top edge catch
                val sheenHeightPx = 1.25.dp.toPx()
                val cardAlpha = when {
                    variant == InfinitySurfaceVariant.SHEET && palette.isDark -> 0.11f
                    variant == InfinitySurfaceVariant.SHEET -> 0.26f
                    palette.isDark -> if (subtle) 0.10f else 0.14f
                    else -> if (subtle) 0.24f else 0.34f
                }
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to topLight.copy(alpha = cardAlpha),
                        1.0f to Color.Transparent,
                        startY = 0f,
                        endY = sheenHeightPx,
                    ),
                    size = size.copy(height = sheenHeightPx),
                )
            } else {
                // Branch C: Wide bars, docks, mini-player & segmented rails — exact clean v2.10.0 top light catch
                val compactPill = size.height < 44.dp.toPx()
                val sheenHeightPx = (if (subtle || compactPill) 1.25.dp else 1.5.dp).toPx()
                val barAlpha = when {
                    palette.isDark -> if (subtle) 0.15f else if (compactPill) 0.19f else 0.24f
                    else -> if (subtle) 0.30f else if (compactPill) 0.36f else 0.42f
                }
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to topLight.copy(alpha = barAlpha),
                        1.0f to Color.Transparent,
                        startY = 0f,
                        endY = sheenHeightPx,
                    ),
                    size = size.copy(height = sheenHeightPx),
                )
            }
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
        .oxytocinGlassSheen(shape = shape, textureTarget = textureTarget, variant = variant)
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
