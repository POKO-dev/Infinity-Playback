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
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

/**
 * Curvature-wrapping optical studio light catch for Enhanced Textures (OFF by default).
 * Uses `drawOutline` with a smooth 4-stop ease-out gradient fading to `topLight.copy(alpha = 0f)`
 * (matching ColorSpace in HDR and SDR so `LinearGradient` never crashes on wide-gamut panels).
 *
 * - Bottom bar, mini-player & Search circle (`BOTTOM_BAR`): wraps continuously around the rounded
 *   pill/circle shoulders and dissolves cleanly before reaching the vertical sides or bottom.
 * - Cards & sheets outside the bottom bar: subtle architectural diagonal sheen + whisper-soft
 *   curved top-corner bevel (distinct from the bright dock glass).
 * - Other pills, segmented rails & action circles: sleek, restrained curved top-shoulder bevel.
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
    val topTransparent = topLight.copy(alpha = 0f)

    return this
        .clip(shape)
        .drawWithContent {
            drawContent()
            if (size.width <= 1f || size.height <= 1f) return@drawWithContent
            val outline = shape.createOutline(size, layoutDirection, this)
            val isCircular = size.width < size.height * 1.45f
            val isBottomDock = textureTarget == InfinityTextureTarget.BOTTOM_BAR
            val isCardOrSheet = variant == InfinitySurfaceVariant.CARD ||
                variant == InfinitySurfaceVariant.SHEET ||
                size.height > 110.dp.toPx()

            when {
                isBottomDock -> {
                    // Bottom bar, mini-player & Search circle — continuous curved shoulder wrap
                    val strokePx = if (isCircular) {
                        2.3.dp.toPx()
                    } else {
                        (if (subtle) 1.8.dp else 2.5.dp).toPx()
                    }
                    val fadeDepthPx = if (isCircular) size.height * 0.40f else size.height * 0.44f
                    val peakAlpha = when {
                        isCircular && palette.isDark -> 0.26f
                        isCircular -> 0.52f
                        palette.isDark -> if (subtle) 0.16f else 0.28f
                        else -> if (subtle) 0.34f else 0.56f
                    }
                    drawOutline(
                        outline = outline,
                        brush = Brush.verticalGradient(
                            0.00f to topLight.copy(alpha = peakAlpha),
                            0.32f to topLight.copy(alpha = peakAlpha * 0.52f),
                            0.70f to topLight.copy(alpha = peakAlpha * 0.14f),
                            1.00f to topTransparent,
                            startY = 0f,
                            endY = fadeDepthPx,
                        ),
                        style = Stroke(width = strokePx),
                    )
                }

                isCardOrSheet -> {
                    // Cards & sheets — subtle architectural diagonal sheen + whisper-soft curved top bevel
                    val sheenAlpha = if (palette.isDark) 0.032f else 0.085f
                    drawOutline(
                        outline = outline,
                        brush = Brush.linearGradient(
                            0.00f to topLight.copy(alpha = sheenAlpha),
                            0.55f to topTransparent,
                            start = Offset.Zero,
                            end = Offset(size.width * 0.65f, size.height * 0.55f),
                        ),
                    )
                    val strokePx = 1.6.dp.toPx()
                    val fadeDepthPx = minOf(size.height * 0.30f, 22.dp.toPx())
                    val peakAlpha = when {
                        palette.isDark && variant == InfinitySurfaceVariant.SHEET -> 0.10f
                        palette.isDark -> 0.12f
                        else -> 0.28f
                    }
                    drawOutline(
                        outline = outline,
                        brush = Brush.verticalGradient(
                            0.00f to topLight.copy(alpha = peakAlpha),
                            0.32f to topLight.copy(alpha = peakAlpha * 0.52f),
                            0.70f to topLight.copy(alpha = peakAlpha * 0.14f),
                            1.00f to topTransparent,
                            startY = 0f,
                            endY = fadeDepthPx,
                        ),
                        style = Stroke(width = strokePx),
                    )
                }

                else -> {
                    // Other pills, segmented rails, search bars & action circles — restrained curved shoulder bevel
                    val strokePx = (if (subtle) 1.4.dp else 1.75.dp).toPx()
                    val fadeDepthPx = if (isCircular) {
                        size.height * 0.38f
                    } else {
                        minOf(size.height * 0.36f, 18.dp.toPx())
                    }
                    val peakAlpha = when {
                        palette.isDark -> if (subtle) 0.12f else 0.16f
                        else -> if (subtle) 0.26f else 0.36f
                    }
                    drawOutline(
                        outline = outline,
                        brush = Brush.verticalGradient(
                            0.00f to topLight.copy(alpha = peakAlpha),
                            0.32f to topLight.copy(alpha = peakAlpha * 0.52f),
                            0.70f to topLight.copy(alpha = peakAlpha * 0.14f),
                            1.00f to topTransparent,
                            startY = 0f,
                            endY = fadeDepthPx,
                        ),
                        style = Stroke(width = strokePx),
                    )
                }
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
