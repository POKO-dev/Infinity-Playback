/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.infinity

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val SMOOTH_GLOW_STOPS = 24

/**
 * Banding-free studio aurora header glow anchored behind screen headers.
 *
 * Uses a 24-stop cubic-smoothstep ColorSpace-safe [Brush.radialGradient] instead of a
 * translucent HWUI `RuntimeShader` `ShaderBrush` so Android 17 never renders an opaque
 * black clipping rectangle across the top of translucent/Sakura backgrounds, while still
 * promoting real HDR luminance above SDR when `contentHdrActive` is enabled.
 */
@Composable
fun InfinityAmbientHeaderGlow(
    modifier: Modifier = Modifier,
    leftColor: Color? = null,
    rightColor: Color? = null,
    depth: Dp = 280.dp,
    peakAlpha: Float = 0.24f,
    pulse: (() -> Float)? = null,
    visibility: () -> Float = { 1f },
) {
    val palette = InfinityTokens.palette()
    val hdr = LocalOxytocinHdrConfig.current
    val defaultLeft = if (palette.isDark) Color(0xFF3E4A8F) else Color(0xFFAEB8F2)
    val defaultRight = if (palette.isDark) Color(0xFF563268) else Color(0xFFD6B8E8)

    val animLeft by animateColorAsState(
        targetValue = leftColor ?: defaultLeft,
        animationSpec = tween(680),
        label = "inf_glow_left",
    )
    val animRight by animateColorAsState(
        targetValue = rightColor ?: defaultRight,
        animationSpec = tween(680),
        label = "inf_glow_right",
    )

    Spacer(
        modifier = modifier
            .graphicsLayer {
                val vis = visibility().coerceIn(0f, 1f)
                if (pulse != null) {
                    val p = pulse().coerceIn(0f, 1f)
                    alpha = (vis * (0.14f + p * 0.44f)).coerceIn(0f, 0.62f)
                    val s = 1f + p * 0.14f
                    scaleX = s
                    scaleY = s
                    transformOrigin = TransformOrigin(0.5f, 0f)
                } else {
                    alpha = (vis * peakAlpha).coerceIn(0f, 1f)
                }
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }
            .drawBehind {
                val width = size.width
                val height = depth.toPx()
                if (width <= 1f || height <= 1f) return@drawBehind

                val leftBase = if (hdr.contentHdrActive) {
                    animLeft.toOxytocinHdrColor(gain = hdr.backdropHdrGain, config = hdr)
                } else animLeft
                val rightBase = if (hdr.contentHdrActive) {
                    animRight.toOxytocinHdrColor(gain = hdr.backdropHdrGain, config = hdr)
                } else animRight

                val leftStops = Array(SMOOTH_GLOW_STOPS + 1) { i ->
                    val t = i / SMOOTH_GLOW_STOPS.toFloat()
                    val rem = 1f - t
                    val falloff = rem * rem * (3f - 2f * rem)
                    t to leftBase.copy(alpha = (leftBase.alpha * falloff).coerceIn(0f, 1f))
                }
                val rightStops = Array(SMOOTH_GLOW_STOPS + 1) { i ->
                    val t = i / SMOOTH_GLOW_STOPS.toFloat()
                    val rem = 1f - t
                    val falloff = rem * rem * (3f - 2f * rem)
                    t to rightBase.copy(alpha = (rightBase.alpha * 0.88f * falloff).coerceIn(0f, 1f))
                }

                // Draw wide horizontal elliptical lobes anchored off the top corners
                val stretchX = (width * 0.92f / height).coerceAtLeast(0.5f)
                scale(scaleX = stretchX, scaleY = 1f, pivot = Offset(width * 0.14f, 0f)) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colorStops = leftStops,
                            center = Offset(width * 0.14f, 0f),
                            radius = height,
                        ),
                        topLeft = Offset(width * 0.14f - height, 0f),
                        size = Size(height * 2f, height),
                    )
                }
                scale(scaleX = stretchX, scaleY = 1f, pivot = Offset(width * 0.88f, 0f)) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colorStops = rightStops,
                            center = Offset(width * 0.88f, 0f),
                            radius = height,
                        ),
                        topLeft = Offset(width * 0.88f - height, 0f),
                        size = Size(height * 2f, height),
                    )
                }
            },
    )
}
