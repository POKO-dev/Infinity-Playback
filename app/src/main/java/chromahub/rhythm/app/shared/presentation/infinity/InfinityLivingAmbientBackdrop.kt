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
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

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
    val chromeTint: Color = Color(0xFF171A24),
    val chromeBorder: Color = Color.White.copy(alpha = 0.20f),
    val badgeTint: Color = Color(0xFF12141C).copy(alpha = 0.58f),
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
            chromeTint = Color(0xFF1A1E2D),
            chromeBorder = Color.White.copy(alpha = 0.20f),
            badgeTint = Color(0xFF11131B).copy(alpha = 0.58f),
        )
    }
}

/**
 * Protects warm skin/peach/beige tones (hues 8..42 deg with moderate saturation)
 * from turning into garish brick-orange, turning them into velvety warm tones instead.
 */
private fun harmonizeMoodTone(color: Color, minL: Float, maxL: Float, satBoost: Float): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(color.toArgb(), hsl)
    val hue = hsl[0]
    val rawSat = hsl[1]
    val isWarmSkinBand = hue in 8f..42f && rawSat < 0.55f
    if (isWarmSkinBand) {
        hsl[1] = (rawSat * 0.78f).coerceIn(0.18f, 0.42f)
        hsl[2] = (0.14f + hsl[2] * 0.22f).coerceIn(minL, minOf(maxL, 0.26f))
    } else {
        val colourful = ((rawSat - 0.06f) / 0.22f).coerceIn(0f, 1f)
        hsl[1] = (rawSat * (satBoost + 0.16f * colourful)).coerceIn(0f, 0.74f)
        hsl[2] = (0.10f + hsl[2] * 0.34f).coerceIn(minL, maxL)
    }
    return Color(ColorUtils.HSLToColor(hsl))
}

private fun calmTone(color: Color, minLight: Float, maxLight: Float, saturation: Float): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(color.toArgb(), hsl)
    val hue = hsl[0]
    val isWarmSkinBand = hue in 8f..42f && hsl[1] < 0.55f
    val capSat = if (isWarmSkinBand) 0.42f else 0.62f
    hsl[1] = (hsl[1] * saturation).coerceAtMost(capSat)
    hsl[2] = hsl[2].coerceIn(minLight, if (isWarmSkinBand) minOf(maxLight, 0.26f) else maxLight)
    return Color(ColorUtils.HSLToColor(hsl))
}

private fun hueDistance(a: Float, b: Float): Float {
    val d = abs(a - b) % 360f
    return if (d > 180f) 360f - d else d
}

private fun shiftHue(color: Color, degrees: Float, lightnessDelta: Float): Color {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(color.toArgb(), hsl)
    hsl[0] = (hsl[0] + degrees + 360f) % 360f
    hsl[1] = hsl[1].coerceAtMost(0.62f)
    hsl[2] = (hsl[2] + lightnessDelta).coerceIn(0.10f, 0.44f)
    return Color(ColorUtils.HSLToColor(hsl))
}

private class LabCluster(
    var l: Double,
    var a: Double,
    var b: Double,
    var weight: Int = 0,
)

private fun perceptualLabKMeans(pixels: IntArray, k: Int = 5, iterations: Int = 8): List<Pair<Color, Int>> {
    if (pixels.isEmpty()) return listOf(FALLBACK_BASE to 1)
    // Sample evenly up to ~576 pixels for crisp speed on any device
    val step = maxOf(1, pixels.size / 576)
    val sampleCount = (pixels.size + step - 1) / step
    val labPts = DoubleArray(sampleCount * 3)
    val tmp = DoubleArray(3)
    var n = 0
    var i = 0
    while (i < pixels.size && n < sampleCount) {
        ColorUtils.colorToLAB(pixels[i], tmp)
        labPts[n * 3] = tmp[0]
        labPts[n * 3 + 1] = tmp[1]
        labPts[n * 3 + 2] = tmp[2]
        n++
        i += step
    }
    if (n == 0) return listOf(FALLBACK_BASE to 1)

    // Deterministic spread initialization
    val clusters = Array(k) { ci ->
        val p = ((ci * 2 + 1) * n / (k * 2)).coerceIn(0, n - 1)
        LabCluster(labPts[p * 3], labPts[p * 3 + 1], labPts[p * 3 + 2])
    }
    val assign = IntArray(n)
    val sumL = DoubleArray(k)
    val sumA = DoubleArray(k)
    val sumB = DoubleArray(k)
    val counts = IntArray(k)

    repeat(iterations) {
        sumL.fill(0.0)
        sumA.fill(0.0)
        sumB.fill(0.0)
        counts.fill(0)
        for (idx in 0 until n) {
            val l = labPts[idx * 3]
            val a = labPts[idx * 3 + 1]
            val b = labPts[idx * 3 + 2]
            var best = 0
            var bestDist = Double.MAX_VALUE
            for (c in 0 until k) {
                val dl = l - clusters[c].l
                val da = a - clusters[c].a
                val db = b - clusters[c].b
                val d = dl * dl + da * da + db * db
                if (d < bestDist) {
                    bestDist = d
                    best = c
                }
            }
            assign[idx] = best
            sumL[best] += l
            sumA[best] += a
            sumB[best] += b
            counts[best]++
        }
        for (c in 0 until k) {
            if (counts[c] > 0) {
                clusters[c].l = sumL[c] / counts[c]
                clusters[c].a = sumA[c] / counts[c]
                clusters[c].b = sumB[c] / counts[c]
                clusters[c].weight = counts[c]
            }
        }
    }

    return clusters
        .filter { it.weight > 0 }
        .sortedByDescending { it.weight }
        .map { c -> Color(ColorUtils.LABToColor(c.l, c.a, c.b)) to c.weight }
        .ifEmpty { listOf(FALLBACK_BASE to 1) }
}

fun extractLivingAmbientPalette(bitmap: Bitmap): LivingAmbientPalette {
    val scaled = if (bitmap.width > 48 || bitmap.height > 48) {
        Bitmap.createScaledBitmap(bitmap, 48, 48, true)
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

    val clusters = perceptualLabKMeans(pixels, k = 5, iterations = 8)
    val hslBuf = FloatArray(3)
    val totalWeight = clusters.sumOf { it.second }.coerceAtLeast(1).toFloat()

    // Role 1: Deep Canvas Anchor (dark moody base for crisp white text & depth)
    val darkestCluster = clusters.minByOrNull { (c, _) ->
        ColorUtils.colorToHSL(c.toArgb(), hslBuf)
        hslBuf[2]
    }?.first ?: FALLBACK_BASE
    val deep = calmTone(darkestCluster, minLight = 0.07f, maxLight = 0.15f, saturation = 0.72f)

    // Role 2: Primary Mood Glow (prominent chromatic cluster with skin/peach protection)
    val primaryRaw = clusters.maxByOrNull { (c, weight) ->
        ColorUtils.colorToHSL(c.toArgb(), hslBuf)
        val prominence = weight / totalWeight
        val chromaScore = (hslBuf[1] * 1.4f + 0.15f)
        val midLightBonus = 1f - abs(hslBuf[2] - 0.45f).coerceAtMost(0.45f)
        prominence * chromaScore * (0.65f + 0.5f * midLightBonus)
    }?.first ?: darkestCluster
    val primaryMood = harmonizeMoodTone(primaryRaw, minL = 0.16f, maxL = 0.34f, satBoost = 0.96f)

    // Role 3: Secondary Depth Highlight (distinct hue >= 25 deg or lightness delta >= 0.16)
    val primaryHsl = FloatArray(3)
    ColorUtils.colorToHSL(primaryRaw.toArgb(), primaryHsl)
    val secondaryCandidate = clusters.firstOrNull { (c, _) ->
        ColorUtils.colorToHSL(c.toArgb(), hslBuf)
        val hDist = hueDistance(hslBuf[0], primaryHsl[0])
        val lDist = abs(hslBuf[2] - primaryHsl[2])
        hDist >= 25f || lDist >= 0.16f
    }?.first
    val secondaryAccent = if (secondaryCandidate != null) {
        harmonizeMoodTone(secondaryCandidate, minL = 0.14f, maxL = 0.36f, satBoost = 0.90f)
    } else {
        shiftHue(primaryMood, degrees = 22f, lightnessDelta = 0.07f)
    }

    // Role 4: Seam Bridge Tone (bottom 18% of cover artwork left/right for seamless fade)
    val midX = w / 2
    val seamTop = (h * 0.82f).toInt().coerceIn(0, h - 1)
    val topBandEnd = (h * 0.25f).toInt().coerceIn(1, h)
    val seamLeft = harmonizeMoodTone(average(0, midX.coerceAtLeast(1), seamTop, h), minL = 0.11f, maxL = 0.28f, satBoost = 0.86f)
    val seamRight = harmonizeMoodTone(average(midX, w, seamTop, h), minL = 0.11f, maxL = 0.28f, satBoost = 0.86f)

    // Build 4x4 mesh: top rows anchor to seam bridge & mood, lower rows melt into deep anchor + secondary depth
    val grid = List(GRID_COUNT) { cell ->
        val col = cell % GRID_SIDE
        val row = cell / GRID_SIDE
        val sideBlend = col.toFloat() / (GRID_SIDE - 1).toFloat()
        val seamBlend = lerp(seamLeft, seamRight, sideBlend)
        when (row) {
            0 -> lerp(seamBlend, primaryMood, 0.26f)
            1 -> lerp(primaryMood, seamBlend, if (col % 2 == 0) 0.38f else 0.18f)
            2 -> lerp(deep, if (col < 2) primaryMood else secondaryAccent, 0.42f)
            else -> lerp(deep, secondaryAccent, if (col % 2 == 0) 0.24f else 0.12f)
        }
    }

    // Harmonized chrome tints so buttons, lyrics handle & badges belong to the cover
    val chromeTint = lerp(deep, primaryMood, 0.22f)
    val chromeBorder = lerp(Color.White, secondaryAccent, 0.30f).copy(alpha = 0.22f)
    val badgeTint = deep.copy(alpha = 0.56f)

    return LivingAmbientPalette(
        seamLeft = seamLeft,
        seamRight = seamRight,
        deep = deep,
        accent = primaryMood,
        topGlare = glare(0, topBandEnd),
        grid = grid,
        chromeTint = chromeTint,
        chromeBorder = chromeBorder,
        badgeTint = badgeTint,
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
    val hdr = LocalOxytocinHdrConfig.current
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
                            shaderObj.setFloatUniform("hdrGain", hdr.backdropHdrGain)
                            shaderObj.setFloatUniform("toneMode", hdr.toneModeFloat)
                            shaderObj.setFloatUniform("ditherScale", hdr.agslDitherScale)
                            drawRect(brush)
                        }
                    }
                } else {
                    Modifier.drawWithCache {
                        val radius = size.maxDimension * 0.62f
                        val blobGain = hdr.backdropHdrGain
                        val blobs = listOf(
                            palette.seamLeft,
                            palette.seamRight,
                            palette.accent,
                            lerp(palette.accent, palette.seamLeft, 0.5f),
                        ).map { tone ->
                            val lifted = if (hdr.contentHdrActive) tone.toOxytocinHdrColor(gain = blobGain, config = hdr) else tone
                            Brush.radialGradient(
                                colors = listOf(lifted, lifted.copy(alpha = 0f)),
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
uniform float hdrGain;
uniform float toneMode;
uniform float ditherScale;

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

    // Filmic HDR tone mapping preserving deep OLED blacks while lifting peaks cleanly above 1.0
    if (toneMode > 0.5 && toneMode < 1.5) {
        col = pow(max(col, float3(0.0)), float3(1.16));
    } else if (toneMode >= 1.5) {
        float luma = dot(col, float3(0.2126, 0.7152, 0.0722));
        col = mix(float3(luma), col, 1.24);
        col = pow(max(col, float3(0.0)), float3(1.06));
    }
    if (hdrGain > 1.005) {
        float lumaPre = dot(col, float3(0.2126, 0.7152, 0.0722));
        float shadowMask = smoothstep(0.04, 0.42, lumaPre);
        float dynamicGain = mix(1.0, hdrGain, 0.35 + 0.65 * shadowMask);
        col = max(col, float3(0.0)) * dynamicGain;
    }

    // Triangular-PDF dithering for banding-free 10-bit & 12-bit OLED gradients
    float g1 = fract(sin(dot(fragCoord, float2(12.9898, 78.233))) * 43758.5453);
    float g2 = fract(sin(dot(fragCoord + 17.3, float2(39.3468, 11.135))) * 24634.6345);
    col += (g1 + g2 - 1.0) * max(ditherScale, 0.0002);
    return half4(half3(col), 1.0);
}
"""
