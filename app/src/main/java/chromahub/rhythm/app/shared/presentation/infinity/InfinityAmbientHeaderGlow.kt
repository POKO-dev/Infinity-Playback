/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.infinity

import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import kotlin.math.roundToInt

private const val GLOW_STOP_COUNT = 10
private val GLOW_STOP_POSITIONS = FloatArray(GLOW_STOP_COUNT + 1) { it / GLOW_STOP_COUNT.toFloat() }

/**
 * Subtle ambient corner-bloom wash anchored behind screen headers
 * (inspired by Mochy Music's `HomeTopGlow.kt`, calibrated for Infinity Obsidian).
 * Fades smoothly to transparent with zero hard seam and never redraws on scroll alpha changes.
 */
@Composable
fun InfinityAmbientHeaderGlow(
    modifier: Modifier = Modifier,
    leftColor: Color? = null,
    rightColor: Color? = null,
    depth: Dp = 260.dp,
    peakAlpha: Float = 0.24f,
    visibility: () -> Float = { 1f },
) {
    val palette = InfinityTokens.palette()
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

    val leftPaint = remember { Paint().apply { isDither = true } }
    val rightPaint = remember { Paint().apply { isDither = true } }

    Spacer(
        modifier = modifier
            .graphicsLayer {
                alpha = visibility().coerceIn(0f, 1f)
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }
            .drawWithCache {
                val width = size.width
                val height = depth.toPx()
                if (width <= 0f || height <= 0f) {
                    return@drawWithCache onDrawBehind {}
                }
                leftPaint.shader = buildCornerShader(animLeft, width * 0.14f, width, height, peakAlpha)
                rightPaint.shader = buildCornerShader(animRight, width * 0.88f, width, height, peakAlpha * 0.82f)
                onDrawBehind {
                    drawIntoCanvas { canvas ->
                        canvas.nativeCanvas.drawRect(0f, 0f, width, height, leftPaint)
                        canvas.nativeCanvas.drawRect(0f, 0f, width, height, rightPaint)
                    }
                }
            },
    )
}

private fun buildCornerShader(
    color: Color,
    centerX: Float,
    width: Float,
    height: Float,
    peakAlpha: Float,
): Shader {
    val rgb = color.copy(alpha = 1f).toArgb()
    val stops = IntArray(GLOW_STOP_COUNT + 1) { i ->
        val rem = 1f - GLOW_STOP_POSITIONS[i]
        val falloff = rem * rem * (3f - 2f * rem)
        ColorUtils.setAlphaComponent(rgb, (color.alpha * peakAlpha * falloff * 255f).roundToInt().coerceIn(0, 255))
    }
    return RadialGradient(centerX, 0f, height, stops, GLOW_STOP_POSITIONS, Shader.TileMode.CLAMP).apply {
        setLocalMatrix(Matrix().apply { setScale(width * 0.92f / height, 1f, centerX, 0f) })
    }
}
