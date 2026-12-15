/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.infinity

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState

/**
 * Surface material roles matching Infinity UI (`surface-tokens.ts` & `infinity-ui.css`).
 */
enum class InfinitySurfaceVariant(
    val radiusDp: Dp,
    val blurRadiusDp: Dp,
) {
    BAR(radiusDp = 20.dp, blurRadiusDp = 28.dp),
    CARD(radiusDp = 20.dp, blurRadiusDp = 22.dp),
    SHEET(radiusDp = 28.dp, blurRadiusDp = 32.dp),
    CONTROL(radiusDp = 14.dp, blurRadiusDp = 18.dp),
    PILL(radiusDp = 999.dp, blurRadiusDp = 24.dp),
    LENS(radiusDp = 999.dp, blurRadiusDp = 20.dp),
}

fun InfinitySurfaceVariant.toShape(): RoundedCornerShape =
    when (this) {
        InfinitySurfaceVariant.SHEET -> RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        else -> RoundedCornerShape(radiusDp)
    }

val LocalInfinityHazeState = compositionLocalOf<HazeState?> { null }
val LocalInfinityClarity = compositionLocalOf { 1f }
val LocalInfinityBlurEnabled = compositionLocalOf { true }

@Immutable
data class InfinityMaterialPalette(
    val isDark: Boolean,
    val clarity: Float,
    val background: Color,
    val foreground: Color,
    val mutedForeground: Color,
    val surfaceBase: Color,
    val primary: Color,
    val onPrimary: Color,
    val fillCard: Color,
    val fillBar: Color,
    val fillSheet: Color,
    val fillControl: Color,
    val fallbackCard: Color,
    val fallbackBar: Color,
    val fallbackSheet: Color,
    val borderSubtle: Color,
    val borderStrong: Color,
    val topHighlight: Color,
    val topHighlightStrong: Color,
    val dockPuckFill: Color,
    val dockPuckBorder: Color,
    val dividerHairline: Color,
)

object InfinityTokens {
    val BottomDockHeight: Dp = 56.dp
    val BottomDockPaddingHorizontal: Dp = 12.dp
    val BottomDockMoreSize: Dp = 56.dp
    val BottomDockGap: Dp = 8.dp
    val BottomDockBottomInset: Dp = 10.dp

    val SegmentedRadius: Dp = 999.dp
    val SheetHandleWidth: Dp = 36.dp
    val SheetHandleHeight: Dp = 4.dp

    val PillSmallHeight: Dp = 36.dp
    val PillMediumHeight: Dp = 44.dp
    val PillLargeHeight: Dp = 48.dp

    fun blurScale(clarity: Float): Float = 0.72f + clarity.coerceIn(0f, 1f) * 0.28f

    @Composable
    @ReadOnlyComposable
    fun palette(
        colorScheme: ColorScheme = MaterialTheme.colorScheme,
        clarity: Float = LocalInfinityClarity.current,
    ): InfinityMaterialPalette {
        val c = clarity.coerceIn(0f, 1f)
        val isDark = colorScheme.background.luminance() < 0.42f
        val bg = colorScheme.background
        val fg = colorScheme.onBackground
        val surface = colorScheme.surfaceContainer

        val cardAlpha = if (isDark) (0.58f + c * 0.16f) else (0.70f + c * 0.14f)
        val barAlpha = if (isDark) (0.54f + c * 0.16f) else (0.68f + c * 0.14f)
        val sheetAlpha = if (isDark) 0.84f else 0.92f
        val controlAlpha = if (isDark) (0.50f + c * 0.14f) else (0.66f + c * 0.12f)

        val surfaceTinted = if (isDark) {
            lerp(surface, bg, 0.22f)
        } else {
            lerp(Color.White, surface, 0.35f)
        }

        val fallbackCard = lerp(bg, surfaceTinted, 0.78f).copy(alpha = 0.94f)
        val fallbackBar = lerp(bg, surfaceTinted, 0.84f).copy(alpha = 0.96f)
        val fallbackSheet = lerp(bg, surfaceTinted, if (isDark) 0.18f else 0.08f).copy(alpha = 0.98f)

        return InfinityMaterialPalette(
            isDark = isDark,
            clarity = c,
            background = bg,
            foreground = fg,
            mutedForeground = colorScheme.onSurfaceVariant,
            surfaceBase = surfaceTinted,
            primary = colorScheme.primary,
            onPrimary = colorScheme.onPrimary,
            fillCard = surfaceTinted.copy(alpha = cardAlpha.coerceIn(0.45f, 0.95f)),
            fillBar = surfaceTinted.copy(alpha = barAlpha.coerceIn(0.42f, 0.95f)),
            fillSheet = lerp(bg, surfaceTinted, if (isDark) 0.18f else 0.08f).copy(alpha = sheetAlpha),
            fillControl = surfaceTinted.copy(alpha = controlAlpha.coerceIn(0.40f, 0.92f)),
            fallbackCard = fallbackCard,
            fallbackBar = fallbackBar,
            fallbackSheet = fallbackSheet,
            borderSubtle = if (isDark) fg.copy(alpha = 0.09f) else Color(0xFF111318).copy(alpha = 0.08f),
            borderStrong = if (isDark) fg.copy(alpha = 0.14f) else Color(0xFF111318).copy(alpha = 0.14f),
            topHighlight = if (isDark) fg.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.70f),
            topHighlightStrong = if (isDark) fg.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.82f),
            dockPuckFill = colorScheme.primary.copy(alpha = if (isDark) 0.20f else 0.15f),
            dockPuckBorder = colorScheme.primary.copy(alpha = if (isDark) 0.30f else 0.24f),
            dividerHairline = fg.copy(alpha = if (isDark) 0.08f else 0.07f),
        )
    }
}
