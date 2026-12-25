/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import android.graphics.Typeface
import chromahub.rhythm.app.R

val PlusJakartaSansFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold),
)

val InterFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

// Refined Oxytocin Typography Scale powered by bundled multi-weight Plus Jakarta Sans
val Typography = createTypographyWithFontFamily(PlusJakartaSansFontFamily)

/**
 * Get typography with custom font family
 * Uses Android system fonts that are guaranteed to be available and distinguishable
 */
fun getTypographyForFont(fontName: String): Typography {
    val fontFamily = getFontFamilyByName(fontName)
    return createTypographyWithFontFamily(fontFamily)
}

/**
 * Get typography with a custom FontFamily
 * Allows using externally loaded fonts (e.g., from TTF/OTF files)
 */
fun getTypographyWithCustomFont(customFontFamily: FontFamily?): Typography {
    return createTypographyWithFontFamily(customFontFamily ?: PlusJakartaSansFontFamily)
}

fun getFontFamilyByName(fontName: String): FontFamily {
    return when (fontName) {
        "PlusJakarta", "Plus Jakarta Sans", "Oxytocin" -> PlusJakartaSansFontFamily
        "Slate", "Classic" -> FontFamily(Typeface.SERIF)
        "JetBrains", "Typewriter" -> FontFamily(Typeface.MONOSPACE)
        "Inter", "Modern" -> InterFontFamily
        "Quicksand", "Playful", "Casual" -> {
            val roundedTypeface = try {
                Typeface.create("sans-serif-rounded", Typeface.NORMAL)
            } catch (e: Exception) {
                null
            } ?: try {
                Typeface.create("casual", Typeface.NORMAL)
            } catch (e: Exception) {
                Typeface.SANS_SERIF
            }
            FontFamily(roundedTypeface)
        }
        "System" -> FontFamily(Typeface.DEFAULT)
        "Geom" -> FontFamily(Font(R.font.geom))
        else -> PlusJakartaSansFontFamily
    }
}

/**
 * Creates Typography with the given FontFamily
 */
private fun createTypographyWithFontFamily(fontFamily: FontFamily): Typography {
    return Typography(
        // Display styles
        displayLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 54.sp,
            lineHeight = 60.sp,
            letterSpacing = (-1.0).sp
        ),
        displayMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 42.sp,
            lineHeight = 48.sp,
            letterSpacing = (-0.7).sp
        ),
        displaySmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 34.sp,
            lineHeight = 40.sp,
            letterSpacing = (-0.5).sp
        ),
        
        // Headline styles
        headlineLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 30.sp,
            lineHeight = 36.sp,
            letterSpacing = (-0.45).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 26.sp,
            lineHeight = 32.sp,
            letterSpacing = (-0.35).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            letterSpacing = (-0.25).sp
        ),
        
        // Title styles
        titleLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            letterSpacing = (-0.25).sp
        ),
        titleMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            letterSpacing = (-0.12).sp
        ),
        titleSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 19.sp,
            letterSpacing = (-0.05).sp
        ),
        
        // Body styles
        bodyLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 15.5.sp,
            lineHeight = 22.sp,
            letterSpacing = (-0.05).sp
        ),
        bodyMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.sp
        ),
        bodySmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.05.sp
        ),
        
        // Label styles
        labelLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.sp
        ),
        labelMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.08.sp,
            fontFeatureSettings = "tnum"
        ),
        labelSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            letterSpacing = 0.12.sp,
            fontFeatureSettings = "tnum"
        )
    )
}

/**
 * Get text style for font preview in theme customization
 * Returns a TextStyle with the specific font family for previewing fonts
 */
fun getFontPreviewStyle(fontName: String): TextStyle {
    val fontFamily = getFontFamilyByName(fontName)
    return TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.1).sp
    )
}

/**
 * Get text style for custom font preview
 * Returns a TextStyle with the custom font family
 */
fun getCustomFontPreviewStyle(customFontFamily: FontFamily?): TextStyle {
    return TextStyle(
        fontFamily = customFontFamily ?: FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    )
}
