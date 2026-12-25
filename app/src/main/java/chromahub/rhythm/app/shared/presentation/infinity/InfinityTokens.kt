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
 * Calibrated Oxytocin Obsidian / Frost design tokens.
 * Strict nested corner radii match Infinity Rebound so every inner element
 * nests proportionally inside its outer container.
 */
object InfinityColors {
    val ObsidianBg = Color(0xFF090A0E)
    val ObsidianSurface = Color(0xFF0E1016)
    val ObsidianContainer = Color(0xFF151822)
    val ObsidianContainerHigh = Color(0xFF1D212F)
    val ObsidianContainerHighest = Color(0xFF252A3A)
    val ObsidianFg = Color(0xFFF4F6FA)
    val ObsidianMuted = Color(0xFF939BAE)
    val ObsidianAccent = Color(0xFF7C8CFF)
    val ObsidianDanger = Color(0xFFFF5C6C)

    val FrostBg = Color(0xFFF3F5F9)
    val FrostSurface = Color(0xFFFFFFFF)
    val FrostContainer = Color(0xFFEBEFF6)
    val FrostContainerHigh = Color(0xFFE1E6F0)
    val FrostFg = Color(0xFF101218)
    val FrostMuted = Color(0xFF5A6275)
    val FrostAccent = Color(0xFF4B5DF0)
    val FrostDanger = Color(0xFFD93848)

    // Optional Sakura Pink theme (OFF by default)
    val SakuraDarkBg = Color(0xFF130C12)
    val SakuraDarkSurface = Color(0xFF1A1118)
    val SakuraDarkContainer = Color(0xFF241822)
    val SakuraDarkContainerHigh = Color(0xFF2F202C)
    val SakuraDarkContainerHighest = Color(0xFF3B2938)
    val SakuraDarkFg = Color(0xFFFFF3F8)
    val SakuraDarkMuted = Color(0xFFC9A6B8)
    val SakuraDarkAccent = Color(0xFFFF9ECE)
    val SakuraDarkAccentSoft = Color(0xFFFFB7DC)

    val SakuraLightBg = Color(0xFFFFF5F8)
    val SakuraLightSurface = Color(0xFFFFFFFF)
    val SakuraLightContainer = Color(0xFFFFEBF2)
    val SakuraLightContainerHigh = Color(0xFFFFDFEB)
    val SakuraLightContainerHighest = Color(0xFFFFD1E3)
    val SakuraLightFg = Color(0xFF2A1420)
    val SakuraLightMuted = Color(0xFF8A5E73)
    val SakuraLightAccent = Color(0xFFEC6CA6)
}

/**
 * Surface material roles matching Infinity UI (`surface-tokens.ts` & `infinity-ui.css`).
 */
enum class InfinitySurfaceVariant(
    val radiusDp: Dp,
    val blurRadiusDp: Dp,
) {
    BAR(radiusDp = 28.dp, blurRadiusDp = 28.dp),
    CARD(radiusDp = 26.dp, blurRadiusDp = 24.dp),
    SHEET(radiusDp = 32.dp, blurRadiusDp = 34.dp),
    CONTROL(radiusDp = 18.dp, blurRadiusDp = 20.dp),
    PILL(radiusDp = 999.dp, blurRadiusDp = 24.dp),
    LENS(radiusDp = 999.dp, blurRadiusDp = 20.dp),
}

fun InfinitySurfaceVariant.toShape(): RoundedCornerShape =
    when (this) {
        InfinitySurfaceVariant.SHEET -> RoundedCornerShape(
            topStart = InfinityTokens.RadiusSheet,
            topEnd = InfinityTokens.RadiusSheet,
        )
        else -> RoundedCornerShape(radiusDp)
    }

enum class InfinityTextureTarget {
    GENERAL,
    BOTTOM_BAR,
}

val LocalInfinityHazeState = compositionLocalOf<HazeState?> { null }
val LocalInfinityClarity = compositionLocalOf { 1f }
val LocalInfinityBlurEnabled = compositionLocalOf { true }
val LocalSakuraPinkTheme = compositionLocalOf { false }
val LocalEnhancedTexturesEnabled = compositionLocalOf { false }
val LocalEnhancedTexturesScope = compositionLocalOf { "ENTIRE_APP" }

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
    val accent: Color,
    val danger: Color,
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
    // Strict nested corner radius scale (generous Infinity Rebound geometry)
    val RadiusSheet: Dp = 32.dp
    val RadiusCard: Dp = 26.dp
    val RadiusInner: Dp = 18.dp
    val RadiusControl: Dp = 18.dp
    val RadiusArtSm: Dp = 14.dp
    val RadiusArtMd: Dp = 18.dp
    val RadiusArtLg: Dp = 26.dp
    val RadiusPill: Dp = 999.dp

    // Cohesive floating bottom dock geometry
    val BottomDockHeight: Dp = 56.dp
    val BottomDockPaddingHorizontal: Dp = 18.dp
    val BottomDockMaxWidth: Dp = 218.dp
    val BottomDockMoreSize: Dp = 56.dp
    val BottomDockGap: Dp = 10.dp
    val BottomDockBottomInset: Dp = 12.dp

    // Mini-player capsule geometry
    val MiniPlayerHeight: Dp = 66.dp
    val MiniPlayerArtSize: Dp = 46.dp

    // Segmented controls & sub-segments (true Infinity Rebound scale)
    val SegmentedRadius: Dp = 999.dp
    val SubSegmentHeight: Dp = 40.dp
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
        val isSakura = LocalSakuraPinkTheme.current
        val bg = colorScheme.background
        val fg = colorScheme.onBackground
        val surface = when {
            isSakura && isDark -> InfinityColors.SakuraDarkContainer
            isSakura && !isDark -> InfinityColors.SakuraLightSurface
            isDark -> InfinityColors.ObsidianContainer
            else -> Color.White
        }

        // Smoked obsidian translucent glass for dark mode; crisp frosted porcelain for light mode;
        // velvety rose-plum or blush cream when Sakura Pink is enabled.
        val cardAlpha = if (isDark) (0.58f + c * 0.16f) else (0.76f + c * 0.12f)
        val barAlpha = if (isDark) (0.54f + c * 0.18f) else (0.74f + c * 0.14f)
        val sheetAlpha = if (isDark) 0.88f else 0.95f
        val controlAlpha = if (isDark) (0.48f + c * 0.16f) else (0.70f + c * 0.14f)

        val surfaceTinted = when {
            isSakura && isDark -> lerp(InfinityColors.SakuraDarkContainer, InfinityColors.SakuraDarkContainerHigh, 0.25f)
            isSakura && !isDark -> lerp(Color.White, InfinityColors.SakuraLightContainer, 0.45f)
            isDark -> lerp(InfinityColors.ObsidianContainer, colorScheme.surfaceContainer, 0.28f)
            else -> lerp(Color.White, colorScheme.surfaceContainer, 0.22f)
        }

        val fallbackCard = lerp(bg, surfaceTinted, if (isDark) 0.82f else 0.90f).copy(alpha = 0.94f)
        val fallbackBar = lerp(bg, surfaceTinted, if (isDark) 0.88f else 0.92f).copy(alpha = 0.96f)
        val fallbackSheet = lerp(bg, surfaceTinted, if (isDark) 0.24f else 0.08f).copy(alpha = 0.98f)
        val primaryCol = colorScheme.primary
        val accentCol = when {
            isSakura && isDark -> InfinityColors.SakuraDarkAccent
            isSakura && !isDark -> InfinityColors.SakuraLightAccent
            isDark -> InfinityColors.ObsidianAccent
            else -> InfinityColors.FrostAccent
        }
        val dangerCol = if (isDark) InfinityColors.ObsidianDanger else InfinityColors.FrostDanger

        return InfinityMaterialPalette(
            isDark = isDark,
            clarity = c,
            background = bg,
            foreground = fg,
            mutedForeground = when {
                isSakura && isDark -> InfinityColors.SakuraDarkMuted
                isSakura && !isDark -> InfinityColors.SakuraLightMuted
                isDark -> lerp(InfinityColors.ObsidianMuted, colorScheme.onSurfaceVariant, 0.35f)
                else -> colorScheme.onSurfaceVariant
            },
            surfaceBase = surfaceTinted,
            primary = primaryCol,
            onPrimary = colorScheme.onPrimary,
            accent = accentCol,
            danger = dangerCol,
            fillCard = surfaceTinted.copy(alpha = cardAlpha.coerceIn(0.42f, 0.94f)),
            fillBar = surface.copy(alpha = barAlpha.coerceIn(0.38f, 0.92f)),
            fillSheet = lerp(bg, surfaceTinted, if (isDark) 0.22f else 0.08f).copy(alpha = sheetAlpha),
            fillControl = surfaceTinted.copy(alpha = controlAlpha.coerceIn(0.36f, 0.90f)),
            fallbackCard = fallbackCard,
            fallbackBar = fallbackBar,
            fallbackSheet = fallbackSheet,
            borderSubtle = when {
                isSakura && isDark -> InfinityColors.SakuraDarkAccentSoft.copy(alpha = 0.08f)
                isSakura && !isDark -> InfinityColors.SakuraLightAccent.copy(alpha = 0.10f)
                isDark -> Color.White.copy(alpha = 0.055f)
                else -> Color(0xFF101218).copy(alpha = 0.05f)
            },
            borderStrong = when {
                isSakura && isDark -> InfinityColors.SakuraDarkAccentSoft.copy(alpha = 0.13f)
                isSakura && !isDark -> InfinityColors.SakuraLightAccent.copy(alpha = 0.15f)
                isDark -> Color.White.copy(alpha = 0.085f)
                else -> Color(0xFF101218).copy(alpha = 0.075f)
            },
            topHighlight = if (isDark) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.62f),
            topHighlightStrong = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.78f),
            dockPuckFill = when {
                isSakura && isDark -> InfinityColors.SakuraDarkAccent.copy(alpha = 0.20f)
                isSakura && !isDark -> Color.White
                isDark -> Color.White.copy(alpha = 0.14f)
                else -> Color.White
            },
            dockPuckBorder = Color.Transparent,
            dividerHairline = when {
                isSakura && isDark -> InfinityColors.SakuraDarkAccentSoft.copy(alpha = 0.10f)
                isSakura && !isDark -> InfinityColors.SakuraLightAccent.copy(alpha = 0.10f)
                isDark -> Color.White.copy(alpha = 0.07f)
                else -> Color(0xFF101218).copy(alpha = 0.06f)
            },
        )
    }
}
