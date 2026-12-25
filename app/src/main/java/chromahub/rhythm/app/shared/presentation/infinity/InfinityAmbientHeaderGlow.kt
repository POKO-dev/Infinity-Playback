/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.infinity

import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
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
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import kotlin.math.roundToInt

private const val FALLBACK_GLOW_STOP_COUNT = 24
private val FALLBACK_GLOW_STOPS = FloatArray(FALLBACK_GLOW_STOP_COUNT + 1) {
    it / FALLBACK_GLOW_STOP_COUNT.toFloat()
}

private const val HEADER_GLOW_SHADER_SOURCE = """
uniform float2 resolution;
uniform float4 leftCol;
uniform float4 rightCol;
uniform float intensity;
uniform float beatBoost;
uniform float hdrGain;
uniform float toneMode;
uniform float ditherScale;

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(resolution, float2(1.0));
    float aspect = resolution.x / max(resolution.y, 1.0);

    // Wide overlapping smooth Gaussian aurora lobes — zero concentric rings or hard edges
    float2 dL = float2((uv.x - 0.14) * aspect * 0.56, uv.y * 1.15);
    float2 dR = float2((uv.x - 0.88) * aspect * 0.58, uv.y * 1.22);
    float spread = 1.0 + beatBoost * 0.22;
    float wL = exp(-dot(dL, dL) * (1.85 / spread));
    float wR = exp(-dot(dR, dR) * (2.05 / spread)) * 0.90;

    // Gentle vertical dissolve into pure transparent background before bottom edge
    float vFade = 1.0 - smoothstep(0.32, 1.0, uv.y);
    float envL = wL * vFade;
    float envR = wR * vFade;
    float coverage = clamp((envL + envR) * intensity, 0.0, 1.0);

    float wSum = max(envL + envR, 0.0001);
    float3 col = (leftCol.rgb * envL + rightCol.rgb * envR) / wSum;

    // Highlight tone mapping (0 = Natural, 1 = Cinema, 2 = Vivid)
    if (toneMode > 0.5 && toneMode < 1.5) {
        col = pow(max(col, float3(0.0)), float3(1.12));
    } else if (toneMode >= 1.5) {
        float luma = dot(col, float3(0.2126, 0.7152, 0.0722));
        col = mix(float3(luma), col, 1.25);
    }

    // Lift float HDR luminance cleanly above 1.0 when HDR is enabled
    float boost = max(hdrGain, 1.0) * (1.0 + beatBoost * 0.28);
    col = max(col, float3(0.0)) * boost;

    // Triangular-PDF dithering prevents dark-OLED gradient banding completely
    float g1 = fract(sin(dot(fragCoord, float2(12.9898, 78.233))) * 43758.5453);
    float g2 = fract(sin(dot(fragCoord + 17.3, float2(39.3468, 11.135))) * 24634.6345);
    float dither = (g1 + g2 - 1.0) * max(ditherScale, 0.0002);
    float outAlpha = clamp(coverage + dither * 0.45 * smoothstep(0.0, 0.08, coverage), 0.0, 1.0);
    return half4(half3(max(col + dither, float3(0.0)) * outAlpha), half(outAlpha));
}
"""

/**
 * Banding-free studio aurora header glow anchored behind screen headers.
 * Uses a float AGSL `RuntimeShader` with Gaussian lobes, triangular-PDF dithering,
 * and unclipped HDR luminance on Android 13+ (API 33+), falling back to a smooth
 * 24-stop dithered [RadialGradient] on older Android versions.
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

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember {
            runCatching { RuntimeShader(HEADER_GLOW_SHADER_SOURCE) }.getOrNull()
        }
        if (shader != null) {
            val brush = remember(shader) { ShaderBrush(shader) }
            Spacer(
                modifier = modifier
                    .drawWithCache {
                        val width = size.width
                        val height = depth.toPx()
                        if (width <= 0f || height <= 0f) {
                            return@drawWithCache onDrawBehind {}
                        }
                        onDrawBehind {
                            val vis = visibility().coerceIn(0f, 1f)
                            val p = pulse?.invoke()?.coerceIn(0f, 1f) ?: 0f
                            val effectiveIntensity = if (pulse != null) {
                                (vis * (0.14f + p * 0.56f)).coerceIn(0f, 0.80f)
                            } else {
                                (vis * peakAlpha).coerceIn(0f, 1f)
                            }
                            if (effectiveIntensity <= 0.002f) return@onDrawBehind

                            shader.setFloatUniform("resolution", width.coerceAtLeast(1f), height.coerceAtLeast(1f))
                            shader.setFloatUniform("leftCol", animLeft.red, animLeft.green, animLeft.blue, animLeft.alpha)
                            shader.setFloatUniform("rightCol", animRight.red, animRight.green, animRight.blue, animRight.alpha)
                            shader.setFloatUniform("intensity", effectiveIntensity)
                            shader.setFloatUniform("beatBoost", if (pulse != null) p else 0f)
                            shader.setFloatUniform("hdrGain", hdr.backdropHdrGain)
                            shader.setFloatUniform("toneMode", hdr.toneModeFloat)
                            shader.setFloatUniform("ditherScale", hdr.agslDitherScale)
                            drawRect(
                                brush = brush,
                                size = androidx.compose.ui.geometry.Size(width, height),
                            )
                        }
                    },
            )
            return
        }
    }

    // Legacy API < 33 fallback: high-stop (24-stop) dithered RadialGradient
    val leftPaint = remember { Paint().apply { isDither = true; isAntiAlias = true } }
    val rightPaint = remember { Paint().apply { isDither = true; isAntiAlias = true } }
    Spacer(
        modifier = modifier
            .graphicsLayer {
                val vis = visibility().coerceIn(0f, 1f)
                if (pulse != null) {
                    val p = pulse().coerceIn(0f, 1f)
                    alpha = (vis * (0.12f + p * 0.52f)).coerceIn(0f, 0.72f)
                    val s = 1f + p * 0.16f
                    scaleX = s
                    scaleY = s
                    transformOrigin = TransformOrigin(0.5f, 0f)
                } else {
                    alpha = (vis * peakAlpha).coerceIn(0f, 1f)
                }
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }
            .drawWithCache {
                val width = size.width
                val height = depth.toPx()
                if (width <= 0f || height <= 0f) {
                    return@drawWithCache onDrawBehind {}
                }
                leftPaint.shader = buildFallbackCornerShader(animLeft, width * 0.14f, width, height, 1.0f)
                rightPaint.shader = buildFallbackCornerShader(animRight, width * 0.88f, width, height, 0.88f)
                onDrawBehind {
                    drawIntoCanvas { canvas ->
                        canvas.nativeCanvas.drawRect(0f, 0f, width, height, leftPaint)
                        canvas.nativeCanvas.drawRect(0f, 0f, width, height, rightPaint)
                    }
                }
            },
    )
}

private fun buildFallbackCornerShader(
    color: Color,
    centerX: Float,
    width: Float,
    height: Float,
    peakAlpha: Float,
): Shader {
    val rgb = color.copy(alpha = 1f).toArgb()
    val stops = IntArray(FALLBACK_GLOW_STOP_COUNT + 1) { i ->
        val rem = 1f - FALLBACK_GLOW_STOPS[i]
        val falloff = rem * rem * (3f - 2f * rem)
        ColorUtils.setAlphaComponent(rgb, (color.alpha * peakAlpha * falloff * 255f).roundToInt().coerceIn(0, 255))
    }
    return RadialGradient(centerX, 0f, height, stops, FALLBACK_GLOW_STOPS, Shader.TileMode.CLAMP).apply {
        setLocalMatrix(Matrix().apply { setScale(width * 0.94f / height, 1f, centerX, 0f) })
    }
}
