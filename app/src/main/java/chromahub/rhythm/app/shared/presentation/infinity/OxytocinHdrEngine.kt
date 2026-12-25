/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.infinity

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import java.util.Locale

/**
 * Unified HDR & 12-bit wide-gamut configuration supplied through [LocalOxytocinHdrConfig].
 * HDR remains OFF by default until the user enables it in Experimental Labs.
 */
@Immutable
data class OxytocinHdrConfig(
    val enabled: Boolean = false,
    val presetMode: String = "BEST", // "BEST" or "CUSTOM"
    val scope: String = "EVERYTHING", // "UI_ONLY" or "EVERYTHING"
    val peakHeadroom: Float = 2.35f, // 1.2f..3.5f
    val toneMapping: String = "VIVID", // "NATURAL", "CINEMA", "VIVID"
    val glowIntensity: Float = 0.85f, // 0f..1f
    val hdrLyricsAndBadges: Boolean = true,
    val twelveBitEnabled: Boolean = false,
    val colorGamut: String = "DISPLAY_P3", // "DISPLAY_P3", "BT2020", "EXTENDED_SRGB"
    val twelveBitDithering: Boolean = true,
) {
    /** True whenever HDR window mode is active (UI chrome, lyrics, badges, Enhanced Textures HDR glow). */
    val uiHdrActive: Boolean get() = enabled

    /** True only when HDR scope is set to `EVERYTHING` (lifts ambient backdrops & corner bloom). */
    val contentHdrActive: Boolean get() = enabled && scope == "EVERYTHING"

    /**
     * Optical specular gain (`1.0f..2.85f`) for Enhanced Textures curved glass rims.
     * Calibrated so HDR highlights visibly gleam above SDR without harsh clipping.
     */
    val effectiveSpecularGain: Float
        get() {
            if (!uiHdrActive) return 1f
            val headroomBudget = (peakHeadroom.coerceIn(1.2f, 3.5f) - 1f)
            val toneScale = when (toneMapping) {
                "CINEMA" -> 0.62f
                "VIVID" -> 1.05f
                else -> 0.84f
            }
            return (1f + headroomBudget * toneScale * glowIntensity.coerceIn(0f, 1f)).coerceIn(1f, 2.85f)
        }

    /**
     * Luminous HDR backdrop gain (`1.0f..1.85f`) applied to float AGSL backdrops & aurora header glow.
     */
    val backdropHdrGain: Float
        get() {
            if (!contentHdrActive) return 1f
            val headroomBudget = (peakHeadroom.coerceIn(1.2f, 3.5f) - 1f)
            val toneScale = when (toneMapping) {
                "CINEMA" -> 0.24f
                "VIVID" -> 0.42f
                else -> 0.32f
            }
            return (1f + headroomBudget * toneScale).coerceIn(1f, 1.85f)
        }

    /**
     * Dedicated HDR accent gain (`1.0f..2.25f`) for active lyrics, audio quality emblems,
     * scrubber fill, and mini-player beat aura even when Enhanced Textures is OFF.
     */
    val uiAccentHdrGain: Float
        get() {
            if (!uiHdrActive) return 1f
            val headroomBudget = (peakHeadroom.coerceIn(1.2f, 3.5f) - 1f)
            val toneScale = when (toneMapping) {
                "CINEMA" -> 0.36f
                "VIVID" -> 0.62f
                else -> 0.48f
            }
            return (1f + headroomBudget * toneScale * (0.55f + 0.45f * glowIntensity.coerceIn(0f, 1f))).coerceIn(1f, 2.25f)
        }

    /** Tone-mapping curve selector passed into AGSL shaders (`0f = Natural`, `1f = Cinema`, `2f = Vivid`). */
    val toneModeFloat: Float
        get() = when (toneMapping) {
            "CINEMA" -> 1f
            "VIVID" -> 2f
            else -> 0f
        }

    /**
     * Dither amplitude for AGSL gradient dithering:
     * - 12-bit precision triangular PDF (`1/4095`) when 12-bit + dithering are enabled.
     * - Standard 8-bit (`1/255`) otherwise.
     */
    val agslDitherScale: Float
        get() = if (twelveBitEnabled && twelveBitDithering) (1f / 4095f) else (1f / 255f)
}

val LocalOxytocinHdrConfig = compositionLocalOf { OxytocinHdrConfig() }

/**
 * Safely promotes a Compose [Color] into wide-gamut 12-bit color spaces and/or super-white
 * `ColorSpaces.ExtendedSrgb` HDR luminance (>1.0f). Never throws on gamut conversion bounds.
 */
fun Color.toOxytocinHdrColor(
    gain: Float = 1f,
    config: OxytocinHdrConfig,
): Color {
    if (!config.enabled && !config.twelveBitEnabled) return this
    return runCatching {
        val baseColor = if (config.twelveBitEnabled) {
            when (config.colorGamut) {
                "BT2020" -> {
                    val converted = this.convert(ColorSpaces.Bt2020)
                    Color(
                        red = converted.red.coerceIn(0f, 1f),
                        green = converted.green.coerceIn(0f, 1f),
                        blue = converted.blue.coerceIn(0f, 1f),
                        alpha = alpha,
                        colorSpace = ColorSpaces.Bt2020,
                    )
                }
                "EXTENDED_SRGB" -> {
                    val converted = this.convert(ColorSpaces.ExtendedSrgb)
                    Color(
                        red = converted.red.coerceIn(-0.5f, 4.0f),
                        green = converted.green.coerceIn(-0.5f, 4.0f),
                        blue = converted.blue.coerceIn(-0.5f, 4.0f),
                        alpha = alpha,
                        colorSpace = ColorSpaces.ExtendedSrgb,
                    )
                }
                else -> {
                    val converted = this.convert(ColorSpaces.DisplayP3)
                    Color(
                        red = converted.red.coerceIn(0f, 1f),
                        green = converted.green.coerceIn(0f, 1f),
                        blue = converted.blue.coerceIn(0f, 1f),
                        alpha = alpha,
                        colorSpace = ColorSpaces.DisplayP3,
                    )
                }
            }
        } else {
            this
        }

        val safeGain = gain.coerceIn(1f, 3.0f)
        if (config.enabled && safeGain > 1.001f) {
            val ext = baseColor.convert(ColorSpaces.ExtendedSrgb)
            Color(
                red = (ext.red * safeGain).coerceIn(-0.5f, 4.0f),
                green = (ext.green * safeGain).coerceIn(-0.5f, 4.0f),
                blue = (ext.blue * safeGain).coerceIn(-0.5f, 4.0f),
                alpha = alpha,
                colorSpace = ColorSpaces.ExtendedSrgb,
            )
        } else {
            baseColor
        }
    }.getOrDefault(this)
}

@Immutable
data class OxytocinDisplayHdrInfo(
    val supportedFormats: List<String>,
    val isWideColorGamut: Boolean,
    val hdrSdrRatio: Float?,
) {
    val summaryText: String
        get() = buildList {
            if (supportedFormats.isNotEmpty()) {
                add("Panel: ${supportedFormats.joinToString(" · ")}")
            } else if (isWideColorGamut) {
                add("Wide Color Gamut display")
            } else {
                add("Standard SDR panel")
            }
            if (hdrSdrRatio != null && hdrSdrRatio > 1.05f) {
                add(String.format(Locale.US, "up to %.1fx headroom", hdrSdrRatio))
            }
        }.joinToString(" · ")
}

/**
 * Queries real device display HDR formats, wide-color-gamut capability, and API 34+ headroom ratio.
 */
fun inspectDisplayHdrCapabilities(context: Context): OxytocinDisplayHdrInfo {
    return runCatching {
        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
            ?: return@runCatching OxytocinDisplayHdrInfo(emptyList(), false, null)

        val caps = display.hdrCapabilities
        val types = caps?.supportedHdrTypes ?: IntArray(0)
        val formats = buildList {
            for (t in types) {
                when (t) {
                    Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION -> add("Dolby Vision")
                    Display.HdrCapabilities.HDR_TYPE_HDR10_PLUS -> add("HDR10+")
                    Display.HdrCapabilities.HDR_TYPE_HDR10 -> add("HDR10")
                    Display.HdrCapabilities.HDR_TYPE_HLG -> add("HLG")
                }
            }
        }.distinct()

        val wideGamut = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { display.isWideColorGamut }.getOrDefault(false)
        } else false

        val ratio = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            runCatching {
                if (display.isHdrSdrRatioAvailable) display.hdrSdrRatio else null
            }.getOrNull()
        } else null

        OxytocinDisplayHdrInfo(
            supportedFormats = formats,
            isWideColorGamut = wideGamut,
            hdrSdrRatio = ratio,
        )
    }.getOrDefault(OxytocinDisplayHdrInfo(emptyList(), false, null))
}
