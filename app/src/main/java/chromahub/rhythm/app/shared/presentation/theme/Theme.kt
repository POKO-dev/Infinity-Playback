/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.ui.theme

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import chromahub.rhythm.app.R
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.shared.presentation.infinity.InfinityColors
import chromahub.rhythm.app.shared.presentation.infinity.LocalEnhancedTexturesEnabled
import chromahub.rhythm.app.shared.presentation.infinity.LocalEnhancedTexturesScope
import chromahub.rhythm.app.shared.presentation.infinity.LocalInfinityBlurEnabled
import chromahub.rhythm.app.shared.presentation.infinity.LocalInfinityClarity
import chromahub.rhythm.app.shared.presentation.infinity.LocalOxytocinHdrConfig
import chromahub.rhythm.app.shared.presentation.infinity.LocalSakuraPinkTheme
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinHdrConfig
import chromahub.rhythm.app.shared.presentation.theme.dynamic.LocalRhythmDynamicTheme
import chromahub.rhythm.app.shared.presentation.theme.dynamic.RhythmThemeBlendMode
import chromahub.rhythm.app.shared.presentation.theme.dynamic.RhythmThemeColorMutator
import chromahub.rhythm.app.shared.presentation.theme.dynamic.RhythmThemeEffectTrigger
import chromahub.rhythm.app.shared.presentation.theme.dynamic.RhythmThemeRegistry
import chromahub.rhythm.app.shared.presentation.theme.dynamic.RhythmThemeSelectionMode
import chromahub.rhythm.app.utils.FontLoader
import chromahub.rhythm.app.util.ColorExtractor
import chromahub.rhythm.app.util.ExtractedColors
import com.google.android.material.color.utilities.Hct
import androidx.compose.runtime.getValue
import java.time.LocalDate

private val InfinityObsidianDarkScheme = darkColorScheme(
    primary = InfinityColors.ObsidianFg,
    onPrimary = Color(0xFF0A0B0F),
    primaryContainer = Color(0xFF23283A),
    onPrimaryContainer = InfinityColors.ObsidianFg,
    secondary = InfinityColors.ObsidianAccent,
    onSecondary = Color(0xFF0B0D14),
    secondaryContainer = Color(0xFF1F2538),
    onSecondaryContainer = Color(0xFFDDE2FF),
    tertiary = Color(0xFF7FD1AE),
    onTertiary = Color(0xFF091410),
    tertiaryContainer = Color(0xFF1B2E28),
    onTertiaryContainer = Color(0xFFD4F5E6),
    background = InfinityColors.ObsidianBg,
    onBackground = InfinityColors.ObsidianFg,
    surface = InfinityColors.ObsidianSurface,
    onSurface = InfinityColors.ObsidianFg,
    surfaceVariant = InfinityColors.ObsidianContainerHigh,
    onSurfaceVariant = InfinityColors.ObsidianMuted,
    surfaceContainerLowest = Color(0xFF06070A),
    surfaceContainerLow = Color(0xFF0D0F15),
    surfaceContainer = InfinityColors.ObsidianContainer,
    surfaceContainerHigh = InfinityColors.ObsidianContainerHigh,
    surfaceContainerHighest = InfinityColors.ObsidianContainerHighest,
    outline = Color(0xFF3A4154),
    outlineVariant = Color(0xFF232836),
    error = InfinityColors.ObsidianDanger,
    onError = Color(0xFF1E060A),
    errorContainer = Color(0xFF3A141A),
    onErrorContainer = Color(0xFFFFD6DC),
)

private val InfinityFrostLightScheme = lightColorScheme(
    primary = InfinityColors.FrostFg,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3E7F2),
    onPrimaryContainer = InfinityColors.FrostFg,
    secondary = InfinityColors.FrostAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE4E8FF),
    onSecondaryContainer = Color(0xFF151F52),
    tertiary = Color(0xFF1F7A5D),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDDF5EB),
    onTertiaryContainer = Color(0xFF0C2E22),
    background = InfinityColors.FrostBg,
    onBackground = InfinityColors.FrostFg,
    surface = InfinityColors.FrostSurface,
    onSurface = InfinityColors.FrostFg,
    surfaceVariant = InfinityColors.FrostContainerHigh,
    onSurfaceVariant = InfinityColors.FrostMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF6F8FC),
    surfaceContainer = InfinityColors.FrostContainer,
    surfaceContainerHigh = InfinityColors.FrostContainerHigh,
    surfaceContainerHighest = Color(0xFFD8DFEC),
    outline = Color(0xFF9EA8BC),
    outlineVariant = Color(0xFFDCE2EE),
    error = InfinityColors.FrostDanger,
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E7),
    onErrorContainer = Color(0xFF4F0E16),
)

private val InfinitySakuraDarkScheme = darkColorScheme(
    primary = InfinityColors.SakuraDarkAccent,
    onPrimary = Color(0xFF2B0F1F),
    primaryContainer = Color(0xFF422235),
    onPrimaryContainer = InfinityColors.SakuraDarkFg,
    secondary = InfinityColors.SakuraDarkAccentSoft,
    onSecondary = Color(0xFF2B0F1F),
    secondaryContainer = Color(0xFF392030),
    onSecondaryContainer = InfinityColors.SakuraDarkFg,
    tertiary = Color(0xFFFFC9B9),
    onTertiary = Color(0xFF2E1510),
    tertiaryContainer = Color(0xFF432620),
    onTertiaryContainer = Color(0xFFFFEDE8),
    background = InfinityColors.SakuraDarkBg,
    onBackground = InfinityColors.SakuraDarkFg,
    surface = InfinityColors.SakuraDarkSurface,
    onSurface = InfinityColors.SakuraDarkFg,
    surfaceVariant = InfinityColors.SakuraDarkContainerHigh,
    onSurfaceVariant = InfinityColors.SakuraDarkMuted,
    surfaceContainerLowest = Color(0xFF0E080D),
    surfaceContainerLow = Color(0xFF170F16),
    surfaceContainer = InfinityColors.SakuraDarkContainer,
    surfaceContainerHigh = InfinityColors.SakuraDarkContainerHigh,
    surfaceContainerHighest = InfinityColors.SakuraDarkContainerHighest,
    outline = Color(0xFF5D4053),
    outlineVariant = Color(0xFF352432),
    error = InfinityColors.ObsidianDanger,
    onError = Color(0xFF1E060A),
    errorContainer = Color(0xFF3A141A),
    onErrorContainer = Color(0xFFFFD6DC),
)

private val InfinitySakuraLightScheme = lightColorScheme(
    primary = InfinityColors.SakuraLightAccent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDFEC),
    onPrimaryContainer = InfinityColors.SakuraLightFg,
    secondary = Color(0xFFF38BBC),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE5F0),
    onSecondaryContainer = InfinityColors.SakuraLightFg,
    tertiary = Color(0xFFD9789B),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE8F0),
    onTertiaryContainer = InfinityColors.SakuraLightFg,
    background = InfinityColors.SakuraLightBg,
    onBackground = InfinityColors.SakuraLightFg,
    surface = InfinityColors.SakuraLightSurface,
    onSurface = InfinityColors.SakuraLightFg,
    surfaceVariant = InfinityColors.SakuraLightContainerHigh,
    onSurfaceVariant = InfinityColors.SakuraLightMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFF8FA),
    surfaceContainer = InfinityColors.SakuraLightContainer,
    surfaceContainerHigh = InfinityColors.SakuraLightContainerHigh,
    surfaceContainerHighest = InfinityColors.SakuraLightContainerHighest,
    outline = Color(0xFFD8B0C2),
    outlineVariant = Color(0xFFF3D7E4),
    error = InfinityColors.FrostDanger,
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E7),
    onErrorContainer = Color(0xFF4F0E16),
)

private val DarkColorScheme: androidx.compose.material3.ColorScheme
    get() = InfinityObsidianDarkScheme

private val LightColorScheme: androidx.compose.material3.ColorScheme
    get() = InfinityFrostLightScheme

/**
 * Data class for theme customization color scheme option
 */
data class ColorSchemeOption(
    val name: String,
    val displayName: String,
    val description: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val tertiaryColor: Color
)

/**
 * Specification for a preset color scheme
 */
data class ThemePresetDefinition(
    val name: String,
    val titleRes: Int,
    val descRes: Int,
    val seedColor: Color,
    val paletteStyle: String = "VIBRANT"
)

val PRESET_THEMES = listOf(
    ThemePresetDefinition("Default", R.string.color_scheme_default_title, R.string.color_scheme_default_desc, PresetDefaultSeed, "TONAL_SPOT"),
    ThemePresetDefinition("Warm", R.string.color_scheme_warm_title, R.string.color_scheme_warm_desc, PresetWarmSeed, "VIBRANT"),
    ThemePresetDefinition("Cool", R.string.color_scheme_cool_title, R.string.color_scheme_cool_desc, PresetCoolSeed, "VIBRANT"),
    ThemePresetDefinition("Forest", R.string.color_scheme_forest_title, R.string.color_scheme_forest_desc, PresetForestSeed, "TONAL_SPOT"),
    ThemePresetDefinition("Rose", R.string.color_scheme_rose_title, R.string.color_scheme_rose_desc, PresetRoseSeed, "VIBRANT"),
    ThemePresetDefinition("Monochrome", R.string.color_scheme_monochrome_title, R.string.color_scheme_monochrome_desc, PresetMonochromeSeed, "MONOCHROME"),
    ThemePresetDefinition("Lavender", R.string.color_scheme_lavender_title, R.string.color_scheme_lavender_desc, PresetLavenderSeed, "EXPRESSIVE"),
    ThemePresetDefinition("Ocean", R.string.color_scheme_ocean_title, R.string.color_scheme_ocean_desc, PresetOceanSeed, "VIBRANT"),
    ThemePresetDefinition("Aurora", R.string.color_scheme_aurora_title, R.string.color_scheme_aurora_desc, PresetAuroraSeed, "VIBRANT"),
    ThemePresetDefinition("Amber", R.string.color_scheme_amber_title, R.string.color_scheme_amber_desc, PresetAmberSeed, "VIBRANT"),
    ThemePresetDefinition("Crimson", R.string.color_scheme_crimson_title, R.string.color_scheme_crimson_desc, PresetCrimsonSeed, "VIBRANT"),
    ThemePresetDefinition("Emerald", R.string.color_scheme_emerald_title, R.string.color_scheme_emerald_desc, PresetEmeraldSeed, "VIBRANT"),
    ThemePresetDefinition("Mint", R.string.color_scheme_mint_title, R.string.color_scheme_mint_desc, PresetMintSeed, "EXPRESSIVE"),
    ThemePresetDefinition("Sakura", R.string.color_scheme_sakura_title, R.string.color_scheme_sakura_desc, InfinityColors.SakuraLightAccent, "EXPRESSIVE")
)

private val PRESET_THEMES_MAP = PRESET_THEMES.associateBy { it.name }
private val presetSchemeCache = java.util.concurrent.ConcurrentHashMap<String, ColorScheme>()

/**
 * Resolve contrast level and chroma multiplier based on theme intensity setting
 */
fun resolveIntensity(themeIntensity: String): Pair<Double, Double> {
    return when (themeIntensity.uppercase()) {
        "VIVID" -> Pair(0.22, 1.25)
        "MEDIUM" -> Pair(0.12, 1.12)
        else -> Pair(0.0, 1.0)
    }
}

/**
 * Get preset color scheme options for settings and onboarding screens
 */
fun getPresetColorSchemeOptions(
    context: Context,
    darkTheme: Boolean = false,
    themeIntensity: String = "STANDARD"
): List<ColorSchemeOption> {
    return PRESET_THEMES.map { preset ->
        val scheme = getCustomColorScheme(preset.name, darkTheme, themeIntensity)
        ColorSchemeOption(
            name = preset.name,
            displayName = context.getString(preset.titleRes),
            description = context.getString(preset.descRes),
            primaryColor = scheme.primary,
            secondaryColor = scheme.secondary,
            tertiaryColor = scheme.tertiary
        )
    }
}

/**
 * Get custom color scheme based on preset name
 */
@SuppressLint("RestrictedApi")
fun getCustomColorScheme(
    schemeName: String,
    darkTheme: Boolean,
    themeIntensity: String = "STANDARD"
): ColorScheme {
    // Check if it's a custom hex color scheme first
    val customScheme = parseCustomColorScheme(schemeName, darkTheme, themeIntensity)
    if (customScheme != null) {
        return customScheme
    }

    val cacheKey = "${schemeName}_${if (darkTheme) "dark" else "light"}_${themeIntensity}"
    presetSchemeCache[cacheKey]?.let { return it }

    val preset = PRESET_THEMES_MAP[schemeName] ?: return if (darkTheme) DarkColorScheme else LightColorScheme
    if (schemeName == "Default") {
        return if (darkTheme) InfinityObsidianDarkScheme else InfinityFrostLightScheme
    }
    if (schemeName == "Sakura") {
        return if (darkTheme) InfinitySakuraDarkScheme else InfinitySakuraLightScheme
    }
    val hct = Hct.fromInt(preset.seedColor.toArgb())
    val (contrastLevel, chromaMultiplier) = resolveIntensity(themeIntensity)
    val scheme = ColorExtractor.createDynamicScheme(
        hct,
        preset.paletteStyle,
        darkTheme,
        contrastLevel = contrastLevel,
        chromaMultiplier = chromaMultiplier
    )
    presetSchemeCache[cacheKey] = scheme
    return scheme
}

/**
 * Parse custom color scheme from format: custom_primaryHex_secondaryHex_tertiaryHex or custom_primaryHex
 */
@SuppressLint("RestrictedApi")
fun parseCustomColorScheme(
    schemeName: String,
    darkTheme: Boolean,
    themeIntensity: String = "STANDARD"
): ColorScheme? {
    if (!schemeName.startsWith("custom_")) return null

    val cacheKey = "${schemeName}_${if (darkTheme) "dark" else "light"}_${themeIntensity}"
    presetSchemeCache[cacheKey]?.let { return it }

    val parts = schemeName.split("_")
    if (parts.size < 2) return null

    return try {
        val primaryHex = parts[1].padStart(6, '0')
        val primaryArgb = ("FF$primaryHex").toLong(16).toInt()
        val hct = Hct.fromInt(primaryArgb)
        val (contrastLevel, chromaMultiplier) = resolveIntensity(themeIntensity)
        val scheme = ColorExtractor.createDynamicScheme(
            hct,
            "TONAL_SPOT",
            darkTheme,
            contrastLevel = contrastLevel,
            chromaMultiplier = chromaMultiplier
        )
        presetSchemeCache[cacheKey] = scheme
        scheme
    } catch (e: Exception) {
        null
    }
}

/**
 * Create a color scheme from extracted album art colors
 */
@SuppressLint("RestrictedApi")
fun getAlbumArtColorScheme(
    colorsJson: String,
    darkTheme: Boolean,
    themeIntensity: String = "STANDARD"
): androidx.compose.material3.ColorScheme {
    val extractedColors = chromahub.rhythm.app.util.ColorExtractor.jsonToColors(colorsJson)
    
    // Fallback to default if parsing fails
    if (extractedColors == null) {
        return getCustomColorScheme("Default", darkTheme, themeIntensity)
    }
    
    val seedArgb = if (extractedColors.seedColor != 0) extractedColors.seedColor else {
        if (darkTheme) extractedColors.darkPrimary else extractedColors.primary
    }
    val sourceHct = com.google.android.material.color.utilities.Hct.fromInt(seedArgb)

    val isMonochrome = extractedColors.isMonochrome ||
        sourceHct.chroma <= 8.0 ||
        chromahub.rhythm.app.util.ColorExtractor.isArgbNearGrayscale(seedArgb)

    val (contrastLevel, chromaMultiplier) = resolveIntensity(themeIntensity)

    return if (isMonochrome) {
        chromahub.rhythm.app.util.ColorExtractor.createDynamicScheme(
            sourceHct,
            "MONOCHROME",
            darkTheme,
            contrastLevel = contrastLevel,
            chromaMultiplier = chromaMultiplier
        )
    } else {
        val schemeType = when {
            sourceHct.chroma > 18.0 -> "VIBRANT"
            else -> "TONAL_SPOT"
        }
        chromahub.rhythm.app.util.ColorExtractor.createDynamicScheme(
            sourceHct,
            schemeType,
            darkTheme,
            contrastLevel = contrastLevel,
            chromaMultiplier = chromaMultiplier
        )
    }
}

@Composable
fun RhythmTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    amoledTheme: Boolean = false,
    dynamicColor: Boolean = false,
    customColorScheme: String = "Default",
    customFont: String = "PlusJakarta",
    fontSource: String = "SYSTEM",
    customFontPath: String? = null,
    colorSource: String = "CUSTOM",
    extractedAlbumColorsJson: String? = null,
    expressiveColors: Boolean = true,
    themeIntensity: String = "STANDARD",
    sakuraPinkTheme: Boolean = false,
    enableDynamicEventTheme: Boolean = false,
    enableThemeEffects: Boolean = true,
    dynamicThemeMode: String = "AUTO",
    dynamicThemeSelectedId: String = RhythmThemeRegistry.ID_DOOM,
    dynamicThemeBlendMode: String = RhythmThemeBlendMode.FULL_PALETTE.name,
    dynamicThemeEffectsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isDoomTakeoverActive by RhythmThemeEffectTrigger.isDoomTakeoverActive.collectAsState()
    val activeDoomVariantIndex by RhythmThemeEffectTrigger.activeDoomVariantIndex.collectAsState()

    var currentDate by remember {
        mutableStateOf(
            if (view.isInEditMode) LocalDate.of(2026, 12, 1) else LocalDate.now()
        )
    }

    if (!view.isInEditMode && enableDynamicEventTheme) {
        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    val now = LocalDate.now()
                    if (now != currentDate) {
                        currentDate = now
                    }
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }
    }

    val activeDynamicTheme = remember(
        enableDynamicEventTheme,
        enableThemeEffects,
        currentDate,
        dynamicThemeMode,
        dynamicThemeSelectedId,
        dynamicThemeBlendMode,
        dynamicThemeEffectsEnabled,
        isDoomTakeoverActive
    ) {
        if (!enableDynamicEventTheme) {
            null
        } else {
            RhythmThemeRegistry.resolveActiveState(
                today = currentDate,
                mode = RhythmThemeSelectionMode.fromStorage(dynamicThemeMode),
                manualPackId = dynamicThemeSelectedId,
                blendMode = RhythmThemeBlendMode.fromStorage(dynamicThemeBlendMode),
                effectsEnabled = dynamicThemeEffectsEnabled && enableThemeEffects,
                isReactiveTakeoverActive = isDoomTakeoverActive && dynamicThemeEffectsEnabled && enableThemeEffects
            )
        }
    }
    
    val isSakuraActive = sakuraPinkTheme || (colorSource == "CUSTOM" && customColorScheme == "Sakura")

    val colorScheme = remember(
        darkTheme, amoledTheme, dynamicColor, customColorScheme,
        colorSource, extractedAlbumColorsJson, expressiveColors, themeIntensity,
        isSakuraActive, activeDynamicTheme, activeDoomVariantIndex
    ) {
        val rawBaseScheme = when {
            // Explicit Sakura Pink toggle overrides with handcrafted pastel sakura/rose-plum palette
            isSakuraActive -> {
                if (darkTheme) InfinitySakuraDarkScheme else InfinitySakuraLightScheme
            }
            // Album art colors take highest priority when available
            colorSource == "ALBUM_ART" && extractedAlbumColorsJson != null -> {
                getAlbumArtColorScheme(extractedAlbumColorsJson, darkTheme, themeIntensity)
            }
            // Dynamic Material You colors
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            // Custom preset color schemes & default scheme
            else -> getCustomColorScheme(customColorScheme, darkTheme, themeIntensity)
        }

        val baseScheme = if (activeDynamicTheme != null && activeDynamicTheme.isTakeoverActive) {
            val resolvedPack = if (activeDynamicTheme.pack.id == RhythmThemeRegistry.ID_DOOM) {
                val variant = RhythmThemeEffectTrigger.currentDoomVariant()
                activeDynamicTheme.pack.copy(
                    seedColor = variant.seedColor,
                    paletteStyle = variant.paletteStyle,
                    tintStrength = variant.tintStrength
                )
            } else {
                activeDynamicTheme.pack
            }
            RhythmThemeColorMutator.applyThemePack(
                baseScheme = rawBaseScheme,
                pack = resolvedPack,
                blendMode = activeDynamicTheme.blendMode,
                darkTheme = darkTheme,
                themeIntensity = themeIntensity
            )
        } else {
            rawBaseScheme
        }

    // Apply Expressive Color Set (skip overriding Sakura Pink's handcrafted surfaces)
        val expressiveScheme = if (expressiveColors && !isSakuraActive) {
            if (darkTheme) {
                baseScheme.copy(
                    background = baseScheme.surfaceContainerLowest,
                    surface = baseScheme.surfaceContainerLowest,
                    surfaceContainerLowest = baseScheme.surfaceContainerLowest,
                    surfaceContainerLow = baseScheme.surfaceContainerLow,
                    surfaceContainer = baseScheme.surfaceContainer,
                    surfaceContainerHigh = baseScheme.surfaceContainerHigh,
                    surfaceContainerHighest = baseScheme.surfaceContainerHighest
                )
            } else {
                baseScheme.copy(
                    background = baseScheme.surfaceContainerLow,
                    surface = baseScheme.surfaceContainerLow,
                    surfaceContainerLowest = Color.White,
                    surfaceContainerLow = baseScheme.surfaceContainerLow,
                    surfaceContainer = Color.White,
                    surfaceContainerHigh = baseScheme.surfaceContainerHigh,
                    surfaceContainerHighest = baseScheme.surfaceContainerHighest
                )
            }
        } else {
            baseScheme
        }

        // Apply AMOLED theme modifications if enabled and in dark mode
        if (amoledTheme && darkTheme) {
            expressiveScheme.copy(
                background = Color.Black,
                surface = Color.Black,
                surfaceVariant = Color(0xFF121212),
                surfaceContainer = Color(0xFF121212),
                surfaceContainerLow = Color(0xFF0A0A0A),
                surfaceContainerLowest = Color.Black,
                surfaceContainerHigh = Color(0xFF1E1E1E),
                surfaceContainerHighest = Color(0xFF2A2A2A),
                surfaceDim = Color.Black,
                surfaceBright = Color(0xFF2A2A2A)
            )
        } else {
            expressiveScheme
        }
    }
    
    // Load typography based on font source (cached across recompositions)
    val typography = remember(customFont, fontSource, customFontPath, context) {
        when (fontSource) {
            "CUSTOM" -> {
                // Try to load custom font
                val customFontFamily = FontLoader.loadCustomFont(context, customFontPath)
                if (customFontFamily != null) {
                    getTypographyWithCustomFont(customFontFamily)
                } else {
                    // Fall back to system font if custom font fails to load
                    getTypographyForFont(customFont)
                }
            }
            else -> {
                // Use system fonts
                getTypographyForFont(customFont)
            }
        }
    }
    
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    val appSettings = remember(context) { AppSettings.getInstance(context) }
    val infinityClarity by appSettings.infinityClarity.collectAsState()
    val infinityBlurEnabled by appSettings.infinityBlurEnabled.collectAsState()
    val batterySaverEnabled by appSettings.batterySaverEnabled.collectAsState()
    val enhancedTexturesEnabled by appSettings.enhancedTexturesEnabled.collectAsState()
    val enhancedTexturesScope by appSettings.enhancedTexturesScope.collectAsState()
    val experimentalHdrEnabled by appSettings.experimentalHdrEnabled.collectAsState()
    val hdrScope by appSettings.hdrScope.collectAsState()
    val hdrPeakHeadroom by appSettings.hdrPeakHeadroom.collectAsState()
    val hdrToneMapping by appSettings.hdrToneMapping.collectAsState()
    val hdrGlowIntensity by appSettings.hdrGlowIntensity.collectAsState()
    val hdrLyricsBadges by appSettings.hdrLyricsBadges.collectAsState()
    val hdrPresetMode by appSettings.hdrPresetMode.collectAsState()
    val twelveBitColorEnabled by appSettings.twelveBitColorEnabled.collectAsState()
    val twelveBitColorGamut by appSettings.twelveBitColorGamut.collectAsState()
    val twelveBitDithering by appSettings.twelveBitDithering.collectAsState()
    val hdrConfig = remember(
        experimentalHdrEnabled,
        hdrPresetMode,
        hdrScope,
        hdrPeakHeadroom,
        hdrToneMapping,
        hdrGlowIntensity,
        hdrLyricsBadges,
        twelveBitColorEnabled,
        twelveBitColorGamut,
        twelveBitDithering,
    ) {
        OxytocinHdrConfig(
            enabled = experimentalHdrEnabled,
            presetMode = hdrPresetMode,
            scope = hdrScope,
            peakHeadroom = hdrPeakHeadroom,
            toneMapping = hdrToneMapping,
            glowIntensity = hdrGlowIntensity,
            hdrLyricsAndBadges = hdrLyricsBadges,
            twelveBitEnabled = twelveBitColorEnabled,
            colorGamut = twelveBitColorGamut,
            twelveBitDithering = twelveBitDithering,
        )
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    CompositionLocalProvider(
        LocalRhythmDynamicTheme provides activeDynamicTheme,
        LocalInfinityClarity provides infinityClarity,
        LocalInfinityBlurEnabled provides (infinityBlurEnabled && !batterySaverEnabled),
        LocalSakuraPinkTheme provides isSakuraActive,
        LocalEnhancedTexturesEnabled provides enhancedTexturesEnabled,
        LocalEnhancedTexturesScope provides enhancedTexturesScope,
        LocalOxytocinHdrConfig provides hdrConfig,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            typography = typography,
            shapes = Shapes,
            content = content
        )
    }
}
