/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * 4x4 color-grid AGSL living ambient backdrop and bright-cover glare detector
 * adapted from Mochy Music (realidkroo/Mochy-Music, GPL-3.0).
 */

package chromahub.rhythm.app.shared.presentation.infinity

import android.graphics.Bitmap
import android.graphics.RuntimeShader
import android.net.Uri
import android.os.Build
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Constraints
import androidx.core.graphics.ColorUtils
import chromahub.rhythm.app.util.ImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

private const val GRID_SIDE = 4
private const val GRID_COUNT = GRID_SIDE * GRID_SIDE
private const val LOOP_SECONDS = 100f
private const val DOWNSCALE = 4
private const val STEPS_PER_SECOND = 30f
private const val WAKE_MS = 32L
private const val GLARE_LUMA = 194
private const val GLARE_FROM = 0.34f
private const val GLARE_TO = 0.72f

private val FALLBACK_BASE = Color(0xFF13141A)

@Immutable
data class LivingAmbientPalette(
    val seamLeft: Color,
    val seamRight: Color,
    val deep: Color,
    val accent: Color,
    val topGlare: Float,
    val grid: List<Color>,
) {
    fun gridInto(out: FloatArray) {
        for (i in 0 until GRID_COUNT) {
            val c = grid.getOrElse(i) { deep }
            out[i * 4] = c.red
            out[i * 4 + 1] = c.green
            out[i * 4 + 2] = c.blue
            out[i * 4 + 3] = 1f
        }
    }

    val isBrightTop: Boolean get() = topGlare > 0.35f

    val seamColor: Color
        get() = Color(
            red = (seamLeft.red + seamRight.red) * 0.5f,
            green = (seamLeft.green + seamRight.green) * 0.5f,
            blue = (seamLeft.blue + seamRight.blue) * 0.5f,
        )

    companion object {
        val Default = LivingAmbientPalette(
            seamLeft = Color(0xFF1E2232),
            seamRight = Color(0xFF181A28),
            deep = FALLBACK_BASE,
            accent = Color(0xFF3E4A7D),
            topGlare = 0f,
            grid = List(GRID_COUNT) { idx ->
                when (idx % 4) {
                    0 -> Color(0xFF1B1F30)
                    1 -> Color(0xFF232840)
                    2 -> Color(0xFF171A27)
                    else -> Color(0xFF282E4A)
                }
            },
        )
    }
}

private fun vividGridTone(color: Color): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(color.toArgb(), hsl)
    val colourful = ((hsl[1] - 0.06f) / 0.20f).coerceIn(0f, 1f)
    hsl[1] = (hsl[1] * (1f + 0.48f * colourful) + 0.08f * colourful).coerceAtMost(0.90f)
    hsl[2] = (0.11f + 0.42f * hsl[2]).coerceIn(0.09f, 0.50f)
    return Color(ColorUtils.HSLToColor(hsl))
}

private fun calmTone(color: Color, minLight: Float, maxLight: Float, saturation: Float): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(color.toArgb(), hsl)
    hsl[1] = (hsl[1] * saturation).coerceAtMost(0.68f)
    hsl[2] = hsl[2].coerceIn(minLight, maxLight)
    return Color(ColorUtils.HSLToColor(hsl))
}

fun extractLivingAmbientPalette(bitmap: Bitmap): LivingAmbientPalette {
    val scaled = if (bitmap.width > 48 || bitmap.height > 48) {
        Bitmap.createScaledBitmap(bitmap, 32, 32, true)
    } else {
        bitmap
    }
    val w = scaled.width.coerceAtLeast(1)
    val h = scaled.height.coerceAtLeast(1)
    val pixels = IntArray(w * h)
    scaled.getPixels(pixels, 0, w, 0, 0, w, h)
    if (scaled !== bitmap) scaled.recycle()

    fun average(x0: Int, x1: Int, y0: Int, y1: Int): Color {
        var r = 0L
        var g = 0L
        var b = 0L
        var n = 0
        for (y in y0 until y1) {
            val row = y * w
            for (x in x0 until x1) {
                val c = pixels[row + x]
                r += (c shr 16) and 0xFF
                g += (c shr 8) and 0xFF
                b += c and 0xFF
                n++
            }
        }
        if (n == 0) return FALLBACK_BASE
        return Color(red = (r / n).toInt(), green = (g / n).toInt(), blue = (b / n).toInt())
    }

    fun glare(y0: Int, y1: Int): Float {
        var bright = 0
        var n = 0
        for (y in y0 until y1) {
            val row = y * w
            for (x in 0 until w) {
                val c = pixels[row + x]
                val luma = (54 * ((c shr 16) and 0xFF) + 183 * ((c shr 8) and 0xFF) + 19 * (c and 0xFF)) shr 8
                if (luma >= GLARE_LUMA) bright++
                n++
            }
        }
        if (n == 0) return 0f
        return ((bright.toFloat() / n - GLARE_FROM) / (GLARE_TO - GLARE_FROM)).coerceIn(0f, 1f)
    }

    val midX = w / 2
    val seamTop = (h * 0.55f).toInt().coerceIn(0, h - 1)
    val topBandEnd = (h * 0.25f).toInt().coerceIn(1, h)
    val accentBottom = (h * 0.45f).toInt().coerceIn(1, h)

    val grid = List(GRID_COUNT) { cell ->
        val col = cell % GRID_SIDE
        val row = cell / GRID_SIDE
        val x0 = w * col / GRID_SIDE
        val x1 = maxOf(w * (col + 1) / GRID_SIDE, x0 + 1)
        val y0 = h * row / GRID_SIDE
        val y1 = maxOf(h * (row + 1) / GRID_SIDE, y0 + 1)
        vividGridTone(average(x0, x1, y0, y1))
    }

    return LivingAmbientPalette(
        seamLeft = calmTone(average(0, midX.coerceAtLeast(1), seamTop, h), 0.14f, 0.44f, 1.1f),
        seamRight = calmTone(average(midX, w, seamTop, h), 0.14f, 0.44f, 1.1f),
        deep = calmTone(average(0, w, 0, h), 0.09f, 0.26f, 0.95f),
        accent = calmTone(average(0, w, 0, accentBottom), 0.18f, 0.46f, 1.3f),
        topGlare = glare(0, topBandEnd),
        grid = grid,
    )
}

@Composable
fun rememberLivingAmbientPalette(artworkUri: Uri?): LivingAmbientPalette {
    val context = LocalContext.current
    val palette by produceState(initialValue = LivingAmbientPalette.Default, artworkUri) {
        if (artworkUri == null) {
            value = LivingAmbientPalette.Default
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            runCatching {
                val bmp = ImageUtils.loadArtworkBitmap(context, artworkUri, 64)
                    ?: return@runCatching LivingAmbientPalette.Default
                extractLivingAmbientPalette(bmp)
            }.getOrDefault(LivingAmbientPalette.Default)
        }
    }
    return palette
}

private val sharedAmbientRuntimeShader: Any? by lazy {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        runCatching { RuntimeShader(AMBIENT_SHADER_SOURCE) }.getOrNull()
    } else {
        null
    }
}

/**
 * Full-screen living 4x4 color-grid AGSL shader (API 33+) with smooth multi-blob fallback (< API 33).
 * Renders into a quarter-res offscreen layer scaled smoothly up for silky 60-120fps efficiency.
 */
@Composable
fun InfinityLivingAmbientBackdrop(
    palette: LivingAmbientPalette,
    running: Boolean,
    modifier: Modifier = Modifier,
) {
    val timeSec = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        while (isActive) {
            withInfiniteAnimationFrameNanos { nanos ->
                timeSec.floatValue = ((nanos / 1_000_000L) % (LOOP_SECONDS * 1000f).toLong()) / 1000f
            }
            delay(WAKE_MS)
        }
    }
    val step by remember { derivedStateOf { floor(timeSec.floatValue * STEPS_PER_SECOND) } }
    val shaderObj = sharedAmbientRuntimeShader

    Spacer(
        modifier = modifier
            .downscaledAmbientLayer()
            .then(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shaderObj is RuntimeShader) {
                    Modifier.drawWithCache {
                        val brush = ShaderBrush(shaderObj)
                        val gridFloats = FloatArray(GRID_COUNT * 4)
                        onDrawBehind {
                            palette.gridInto(gridFloats)
                            shaderObj.setFloatUniform("resolution", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
                            shaderObj.setFloatUniform("time", step / STEPS_PER_SECOND)
                            shaderObj.setFloatUniform("grid", gridFloats)
                            drawRect(brush)
                        }
                    }
                } else {
                    Modifier.drawWithCache {
                        val radius = size.maxDimension * 0.62f
                        val blobs = listOf(
                            palette.seamLeft,
                            palette.seamRight,
                            palette.accent,
                            lerp(palette.accent, palette.seamLeft, 0.5f),
                        ).map { tone ->
                            Brush.radialGradient(
                                colors = listOf(tone, tone.copy(alpha = 0f)),
                                center = Offset.Zero,
                                radius = radius,
                            )
                        }
                        onDrawBehind {
                            drawRect(palette.deep)
                            val t = (step / STEPS_PER_SECOND) * (2f * PI.toFloat() / LOOP_SECONDS)
                            blobs.forEachIndexed { i, brush ->
                                val cx = size.width * (0.22f + 0.56f * (i % 2) + 0.16f * sin(t * (i + 1) + i * 1.7f))
                                val cy = size.height * (0.28f + 0.24f * (i / 2f) + 0.10f * cos(t * (i + 2) + i))
                                translate(cx, cy) {
                                    drawCircle(brush, radius = radius, center = Offset.Zero)
                                }
                            }
                        }
                    }
                }
            ),
    )
}

private fun Modifier.downscaledAmbientLayer(): Modifier = layout { measurable, constraints ->
    val width = if (constraints.hasBoundedWidth) constraints.maxWidth else constraints.minWidth
    val height = if (constraints.hasBoundedHeight) constraints.maxHeight else constraints.minHeight
    val small = measurable.measure(
        Constraints.fixed(
            ((width + DOWNSCALE - 1) / DOWNSCALE).coerceAtLeast(1),
            ((height + DOWNSCALE - 1) / DOWNSCALE).coerceAtLeast(1),
        )
    )
    layout(width, height) {
        small.placeWithLayer(0, 0) {
            scaleX = DOWNSCALE.toFloat()
            scaleY = DOWNSCALE.toFloat()
            transformOrigin = TransformOrigin(0f, 0f)
            compositingStrategy = CompositingStrategy.Offscreen
        }
    }
}

private const val AMBIENT_SHADER_SOURCE = """
uniform float2 resolution;
uniform float time;
uniform float4 grid[16];

const float TAU = 6.2831853;

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / resolution;
    float t = time * TAU / 100.0;

    float2 c = uv - 0.5;
    c.x *= resolution.x / max(resolution.y, 1.0);
    float a = 0.34 * sin(t) + 0.12 * sin(t * 3.0 + 1.1);
    float s = 1.0 + 0.08 * sin(t * 2.0 + 0.6);
    c = float2(c.x * cos(a) - c.y * sin(a), c.x * sin(a) + c.y * cos(a)) / s;

    c += 0.065 * float2(sin(c.y * 4.5 + t * 2.0), cos(c.x * 4.0 - t * 3.0));
    c += 0.035 * float2(sin((c.x + c.y) * 7.0 - t * 4.0), cos((c.x - c.y) * 6.0 + t * 5.0));

    float2 g = (c + 0.5) * 4.0 - 0.5;
    float3 col = float3(0.0);
    float sum = 0.0001;
    for (int i = 0; i < 16; i++) {
        float fi = float(i);
        float row = floor(fi / 4.0);
        float2 d = g - float2(fi - row * 4.0, row);
        float w = exp(-dot(d, d) * 1.2);
        col += grid[i].rgb * w;
        sum += w;
    }
    col /= sum;

    col *= 1.0 - 0.14 * smoothstep(0.62, 1.0, uv.y);
    float grain = fract(sin(dot(fragCoord, float2(12.9898, 78.233))) * 43758.5453);
    col += (grain - 0.5) / 255.0;
    return half4(half3(col), 1.0);
}
"""
