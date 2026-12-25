/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.screens.settings

import chromahub.rhythm.app.infrastructure.audio.rememberBpmGlowPulse
import chromahub.rhythm.app.shared.presentation.infinity.InfinityAmbientHeaderGlow
import chromahub.rhythm.app.shared.presentation.infinity.rememberLivingAmbientPalette
import chromahub.rhythm.app.shared.presentation.viewmodel.rememberMusicViewModel
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.AdaptiveSheetScrollContainer
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.RhythmAdaptiveModalSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.SheetAdaptiveType
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.StandardBottomSheetHeader
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.groupedBottomSheetItemShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.theme.dynamic.RhythmThemeEffectTrigger
import chromahub.rhythm.app.shared.presentation.theme.dynamic.RhythmThemeGlitchAction

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.SpringSpec
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.util.lerp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.absoluteValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import chromahub.rhythm.app.shared.data.repository.PlaybackStatsRepository
import chromahub.rhythm.app.shared.presentation.navigation.RhythmGuardRiskLevel
import chromahub.rhythm.app.shared.presentation.navigation.rhythmGuardResolveRiskLevel
import androidx.compose.ui.draw.clip
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.SheetValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.runtime.mutableIntStateOf
import chromahub.rhythm.app.R
import chromahub.rhythm.app.BuildConfig
import chromahub.rhythm.app.shared.presentation.components.common.CollapsibleHeaderScreen
import chromahub.rhythm.app.ui.utils.LazyListStateSaver
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurface
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurfaceVariant
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySwitch
import chromahub.rhythm.app.shared.presentation.infinity.InfinityMotion
import chromahub.rhythm.app.shared.presentation.infinity.InfinityTokens
import chromahub.rhythm.app.shared.presentation.infinity.InfinityHapticKind
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinIcons
import chromahub.rhythm.app.shared.presentation.infinity.performInfinityHaptic
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.interaction.collectIsPressedAsState
import chromahub.rhythm.app.ui.LocalMiniPlayerPadding
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.features.local.presentation.components.settings.LanguageSwitcherBottomSheet
import chromahub.rhythm.app.shared.presentation.components.dialogs.FdroidUpdateWarningDialog
import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalConfiguration
import chromahub.rhythm.app.ui.theme.RhythmTheme
import chromahub.rhythm.app.util.HapticUtils
import chromahub.rhythm.app.util.HapticType
import androidx.lifecycle.viewmodel.compose.viewModel
import chromahub.rhythm.app.shared.presentation.components.player.SleepTimerBottomSheetNew
import chromahub.rhythm.app.features.local.presentation.navigation.Screen
import chromahub.rhythm.app.features.local.presentation.viewmodel.MusicViewModel
import chromahub.rhythm.app.shared.presentation.components.Material3SettingsGroup
import chromahub.rhythm.app.shared.presentation.components.Material3SettingsItem
import androidx.compose.ui.res.stringResource
import chromahub.rhythm.app.util.windowScreenWidthDp
import chromahub.rhythm.app.util.windowScreenHeightDp

import chromahub.rhythm.app.shared.presentation.components.SettingsBadgePalette
import chromahub.rhythm.app.shared.presentation.components.SettingsPalettes

// Define routes for navigation
object SettingsRoutes {
    const val NOTIFICATIONS = "notifications_settings"
    const val LABS = "labs_settings"
    const val EXPERIMENTAL_FEATURES = LABS
    const val ABOUT = "about_screen"
    const val UPDATES = "updates_screen"
    const val MEDIA_SCAN = "media_scan_settings"
    const val ARTIST_SEPARATORS = "artist_separators_settings"
    const val PLAYLISTS = "playlist_settings"
    const val DEFAULT_PLAYLISTS = "default_playlists_settings"
    const val API_MANAGEMENT = "api_management_settings"
    const val OFFLINE_DOWNLOADS = "offline_downloads_settings"
    const val HYPEROS_SYSTEM = "hyperos_system_settings"
    const val CACHE_MANAGEMENT = "cache_management_settings"
    const val BACKUP_RESTORE = "backup_restore_settings"
    const val THEME_CUSTOMIZATION = "theme_customization_settings"
    const val PLAYER_CUSTOMIZATION = "player_customization_settings"
    const val MINIPLAYER_CUSTOMIZATION = "miniplayer_customization_settings"
    const val EXTERNAL_PLAYER_CUSTOMIZATION = "tuner_external_player_customization_settings"
    const val EQUALIZER = "equalizer_settings"
    const val VIPER = "viper_settings"
    const val SLEEP_TIMER = "sleep_timer_settings"
    const val CRASH_LOG_HISTORY = "crash_log_history_settings"
    const val QUEUE = "queue_settings"
    const val PLAYBACK = "playback_settings"
    const val LYRICS = "lyrics_settings"
    const val WIDGET = "widget_settings"
    const val HOME_SCREEN = "home_screen_settings"
    const val GESTURES = "gestures_settings"
    const val RHYTHM_STATS = "rhythm_stats"
    const val EXPRESSIVE_SHAPES = "expressive_shapes_settings"
    const val LIBRARY_SETTINGS = "library_settings"
    const val RHYTHM_GUARD = "rhythm_guard_settings"
    @Deprecated("Use RHYTHM_GUARD")
    const val RHYTHM_AURA = RHYTHM_GUARD
    const val GO_SETTINGS = "go_settings"
    const val BATTERY_SAVER = "battery_saver_settings"
    const val REPLAY_GAIN = "replay_gain_settings"
    const val CROSSFADE = "crossfade_settings"
    const val RHYTHM_HAPTICS = "rhythm_haptics_settings"
    const val RHYTHM_THEMES = "rhythm_themes_settings"
    const val NATIVE_CAPABILITIES = "tuner_native_capabilities_settings"
    const val EXTERNAL_CAPABILITIES = "tuner_external_capabilities_settings"
    const val DECODER_EXTENSIONS = "tuner_decoder_extensions_settings"
    const val DEVICE_CAPABILITIES = NATIVE_CAPABILITIES
    const val AUDIO_CAPABILITIES = EXTERNAL_CAPABILITIES
    const val AUDIO_ENGINE = EXTERNAL_CAPABILITIES
    const val FALLBACK_ENGINES = DECODER_EXTENSIONS
}

data class SettingItem(
    val icon: MaterialSymbolIcon? = null,
    val title: String,
    val description: String? = null,
    val onClick: (() -> Unit)? = null,
    val toggleState: Boolean? = null,
    val onToggleChange: ((Boolean) -> Unit)? = null,
    val data: Any? = null,
    val enabled: Boolean = true,
    val palette: SettingsBadgePalette? = null,
    val settingKey: String? = null
)

data class SettingGroup(
    val title: String,
    val items: List<SettingItem>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    onNavigateTo: (String) -> Unit, // Add navigation callback
    scrollState: LazyListState? = null, // Optional scroll state parameter
    isTablet: Boolean = false // Whether this is displayed on a tablet
) {
    val hapticFeedback = LocalHapticFeedback.current
    val context = LocalContext.current
    val appSettings = AppSettings.getInstance(context)
    
    // Collect states for toggles
    val updatesEnabled by appSettings.updatesEnabled.collectAsState()
    val hapticFeedbackEnabled by appSettings.hapticFeedbackEnabled.collectAsState()
    val defaultScreen by appSettings.defaultScreen.collectAsState()
    val showAlphabetBar by appSettings.showAlphabetBar.collectAsState()
    val showScrollToTop by appSettings.showScrollToTop.collectAsState()
    val appMode by appSettings.appMode.collectAsState()
    val rhythmGuardMode by appSettings.rhythmGuardMode.collectAsState()
    val showSettingsSuggestions by appSettings.showSettingsSuggestions.collectAsState()
    val showKeyboardOnSearchOpen by appSettings.showKeyboardOnSearchOpen.collectAsState()
    val cuteCatsEnabled by appSettings.cuteCatsEnabled.collectAsState()
    val musicViewModel = rememberMusicViewModel()
    val currentSong by musicViewModel.currentSong.collectAsState()
    val isPlaying by musicViewModel.isPlaying.collectAsState()
    val bpmPulse by rememberBpmGlowPulse(isPlaying = isPlaying)
    val trackAmbient = rememberLivingAmbientPalette(currentSong?.artworkUri)
    val settingsPalette = InfinityTokens.palette()

    var showDefaultScreenDialog by remember { mutableStateOf(false) }
    var showLanguageSwitcher by remember { mutableStateOf(false) }
    var showFdroidWarningDialog by remember { mutableStateOf(false) }
    
    // Search state
    var searchQuery by remember { mutableStateOf("") }
    val searchIndex = remember(context) { buildSettingsSearchIndex(context) }
    val searchResults = remember(searchQuery, searchIndex) { 
        searchSettings(searchQuery, searchIndex) 
    }
    val isSearchActive = searchQuery.isNotEmpty()
    var isGridMode by rememberSaveable { mutableStateOf(true) }
    val horizontalPad = if (isTablet) 28.dp else 18.dp
    val lazyListState = scrollState ?: rememberSaveable(
        saver = LazyListStateSaver
    ) {
        LazyListState()
    }
    val showCollapsedTitle by remember {
        derivedStateOf {
            lazyListState.firstVisibleItemIndex > 0 || lazyListState.firstVisibleItemScrollOffset > 88
        }
    }

    val settingGroups = listOf(
        // 1. Look & Feel
        SettingGroup(
            title = context.getString(R.string.settings_section_appearance),
            items = buildList {
                add(SettingItem(RhythmIcons.Palette, context.getString(R.string.settings_theme_customization), context.getString(R.string.settings_theme_customization_desc), palette = SettingsPalettes.Purple, onClick = { onNavigateTo(SettingsRoutes.THEME_CUSTOMIZATION) }))
                add(SettingItem(RhythmIcons.MusicNote, context.getString(R.string.settings_player_customization), context.getString(R.string.settings_player_customization_desc), palette = SettingsPalettes.SkyBlue, onClick = { onNavigateTo(SettingsRoutes.PLAYER_CUSTOMIZATION) }))
                add(SettingItem(MaterialSymbolIcon("dock_to_bottom"), context.getString(R.string.settings_miniplayer_customization), context.getString(R.string.settings_miniplayer_customization_desc), palette = SettingsPalettes.Rose, onClick = { onNavigateTo(SettingsRoutes.MINIPLAYER_CUSTOMIZATION) }))
                add(SettingItem(MaterialSymbolIcon("open_in_new"), context.getString(R.string.settings_external_player_customization), context.getString(R.string.settings_external_player_customization_desc), palette = SettingsPalettes.Amber, onClick = { onNavigateTo(SettingsRoutes.EXTERNAL_PLAYER_CUSTOMIZATION) }))
                add(
                    SettingItem(
                        icon = MaterialSymbolIcon("pets", filled = cuteCatsEnabled),
                        title = "Cute Cats",
                        description = "Anime cat companion on pull-to-refresh & empty states",
                        palette = SettingsPalettes.Rose,
                        toggleState = cuteCatsEnabled,
                        onToggleChange = { appSettings.setCuteCatsEnabled(it) },
                        settingKey = "oxytocin_cute_cats_enabled"
                    )
                )
            }
        ),
        // 2. Home & Widgets - only show in LOCAL mode
        if (appMode == "LOCAL") SettingGroup(
            title = context.getString(R.string.settings_section_home_widgets),
            items = listOf(
                SettingItem(RhythmIcons.Home, context.getString(R.string.settings_home_customization), context.getString(R.string.settings_home_customization_desc), palette = SettingsPalettes.Orange, onClick = { onNavigateTo(SettingsRoutes.HOME_SCREEN) }),
                SettingItem(MaterialSymbolIcon("widgets"), context.getString(R.string.settings_widget), context.getString(R.string.settings_widget_desc), palette = SettingsPalettes.Cyan, onClick = { onNavigateTo(SettingsRoutes.WIDGET) })
            )
        ) else null,
        // 3. Navigation & Controls
        SettingGroup(
            title = context.getString(R.string.settings_section_user_interface),
            items = buildList {
                if (appMode == "LOCAL") {
                    add(SettingItem(
                        RhythmIcons.Home,
                        context.getString(R.string.settings_default_screen),
                        if (defaultScreen == "library") context.getString(R.string.library) else context.getString(R.string.home),
                        palette = SettingsPalettes.Amber,
                        onClick = { showDefaultScreenDialog = true }
                    ))
                }
                add(SettingItem(
                    RhythmIcons.Public,
                    context.getString(R.string.settings_language),
                    context.getString(R.string.settings_language_desc),
                    palette = SettingsPalettes.SkyBlue,
                    onClick = { showLanguageSwitcher = true }
                ))
                add(SettingItem(
                    MaterialSymbolIcon("touch_app"),
                    context.getString(R.string.settings_haptic_feedback),
                    context.getString(R.string.settings_haptic_feedback_desc),
                    palette = SettingsPalettes.SkyBlue,
                    toggleState = hapticFeedbackEnabled,
                    onToggleChange = { appSettings.setHapticFeedbackEnabled(it) }
                ))
                add(SettingItem(
                    MaterialSymbolIcon("gesture"),
                    context.getString(R.string.settings_gestures),
                    context.getString(R.string.settings_gestures_desc),
                    palette = SettingsPalettes.Purple,
                    onClick = { onNavigateTo(SettingsRoutes.GESTURES) }
                ))
                add(SettingItem(
                    RhythmIcons.Search,
                    context.getString(R.string.settings_show_keyboard_on_search_open),
                    context.getString(R.string.settings_show_keyboard_on_search_open_desc),
                    palette = SettingsPalettes.SkyBlue,
                    toggleState = showKeyboardOnSearchOpen,
                    onToggleChange = { appSettings.setShowKeyboardOnSearchOpen(it) }
                ))
                add(SettingItem(
                    MaterialSymbolIcon("lightbulb"),
                    context.getString(R.string.settings_suggestions),
                    context.getString(R.string.settings_suggestions_desc),
                    palette = SettingsPalettes.Amber,
                    toggleState = showSettingsSuggestions,
                    onToggleChange = { appSettings.setShowSettingsSuggestions(it) }
                ))
            }
        ),
        // 4. Queue & Playback
        SettingGroup(
            title = context.getString(R.string.settings_section_queue_playback),
            items = buildList {
                add(SettingItem(RhythmIcons.Queue, context.getString(R.string.settings_queue), context.getString(R.string.settings_queue_desc), palette = SettingsPalettes.SkyBlue, onClick = { onNavigateTo(SettingsRoutes.QUEUE) }))
                add(SettingItem(RhythmIcons.Play, context.getString(R.string.settings_playback), context.getString(R.string.settings_playback_desc), palette = SettingsPalettes.Emerald, onClick = { onNavigateTo(SettingsRoutes.PLAYBACK) }))
                add(SettingItem(RhythmIcons.AccessTime, context.getString(R.string.sleep_timer), context.getString(R.string.sleep_timer_set_control), palette = SettingsPalettes.Orange, onClick = { onNavigateTo(SettingsRoutes.SLEEP_TIMER) }))
            }
        ),
        // 5. Audio & Lyrics
        SettingGroup(
            title = context.getString(R.string.settings_section_audio_lyrics),
            items = buildList {
                add(SettingItem(RhythmIcons.Equalizer, context.getString(R.string.settings_equalizer_title), context.getString(R.string.settings_equalizer_desc), palette = SettingsPalettes.Coral, onClick = { onNavigateTo(SettingsRoutes.EQUALIZER) }))
                add(SettingItem(
                    icon = MaterialSymbolIcon("subtitles"),
                    title = context.getString(R.string.settings_lyrics_source),
                    description = context.getString(R.string.playback_lyrics_priority_desc),
                    palette = SettingsPalettes.Cyan,
                    onClick = { onNavigateTo(SettingsRoutes.LYRICS) }
                ))
                add(SettingItem(
                    icon = MaterialSymbolIcon("speed"),
                    title = stringResource(R.string.performancesettingsscreen_performance),
                    description = context.getString(R.string.settings_performance_desc_optimized),
                    palette = SettingsPalettes.Lime,
                    onClick = { onNavigateTo(SettingsRoutes.BATTERY_SAVER) }
                ))
            }
        ),
        // 6. Library & Media - only show in LOCAL mode
        if (appMode == "LOCAL") SettingGroup(
            title = context.getString(R.string.settings_section_library_content),
            items = listOf(
                SettingItem(RhythmIcons.Folder, context.getString(R.string.settings_media_scan_title), context.getString(R.string.settings_media_scan_desc), palette = SettingsPalettes.Amber, onClick = { onNavigateTo(SettingsRoutes.MEDIA_SCAN) }),
                SettingItem(RhythmIcons.Artist, context.getString(R.string.settings_artist_parsing), context.getString(R.string.settings_artist_parsing_desc), palette = SettingsPalettes.Rose, onClick = { onNavigateTo(SettingsRoutes.ARTIST_SEPARATORS) }),
                SettingItem(MaterialSymbolIcon("playlist_add_check_circle"), context.getString(R.string.settings_playlists_title), context.getString(R.string.settings_playlists_desc), palette = SettingsPalettes.Coral, onClick = { onNavigateTo(SettingsRoutes.PLAYLISTS) }),
                SettingItem(RhythmIcons.Library, context.getString(R.string.settings_library_settings), context.getString(R.string.settings_library_settings_desc), palette = SettingsPalettes.Teal, onClick = { onNavigateTo(SettingsRoutes.LIBRARY_SETTINGS) })
            )
        ) else null,
        // 7. Notifications & Services
        SettingGroup(
            title = context.getString(R.string.settings_section_notifications_services),
            items = buildList {
                add(SettingItem(RhythmIcons.Notifications, context.getString(R.string.settings_notifications), context.getString(R.string.settings_notifications_desc), palette = SettingsPalettes.Coral, onClick = { onNavigateTo(SettingsRoutes.NOTIFICATIONS) }))
                add(SettingItem(MaterialSymbolIcon("hub"), context.getString(R.string.settings_api_management), context.getString(R.string.settings_api_management_desc), palette = SettingsPalettes.Slate, onClick = { onNavigateTo(SettingsRoutes.API_MANAGEMENT) }))
            }
        ),
        // 8. Data & Storage
        SettingGroup(
            title = context.getString(R.string.settings_section_storage_data),
            items = buildList {
                add(SettingItem(MaterialSymbolIcon("auto_graph"), context.getString(R.string.settings_rhythm_stats), context.getString(R.string.settings_rhythm_stats_desc), palette = SettingsPalettes.Purple, onClick = { onNavigateTo(SettingsRoutes.RHYTHM_STATS) }))
                add(SettingItem(RhythmIcons.Security, context.getString(R.string.settings_rhythm_guard), context.getString(R.string.settings_rhythm_guard_list_desc), palette = SettingsPalettes.Emerald, onClick = { onNavigateTo(SettingsRoutes.RHYTHM_GUARD) }))
                if (appMode == "LOCAL") {
                    add(SettingItem(MaterialSymbolIcon("download_for_offline", filled = true), "Offline & Downloads", "Cache Dynamic Covers, artwork, word-synced lyrics and metadata", palette = SettingsPalettes.Cyan, onClick = { onNavigateTo(SettingsRoutes.OFFLINE_DOWNLOADS) }))
                    add(SettingItem(RhythmIcons.Storage, context.getString(R.string.settings_cache_management_title), context.getString(R.string.settings_cache_management_desc), palette = SettingsPalettes.Yellow, onClick = { onNavigateTo(SettingsRoutes.CACHE_MANAGEMENT) }))
                    add(SettingItem(MaterialSymbolIcon("backup"), context.getString(R.string.settings_backup_restore_title), context.getString(R.string.settings_backup_restore_desc), palette = SettingsPalettes.Emerald, onClick = { onNavigateTo(SettingsRoutes.BACKUP_RESTORE) }))
                }
                add(SettingItem(MaterialSymbolIcon("smartphone", filled = true), "System & HyperOS", "Super Island focus lyrics, keep-alive, Autostart and 120Hz hint", palette = SettingsPalettes.Amber, onClick = { onNavigateTo(SettingsRoutes.HYPEROS_SYSTEM) }))
            }
        ),
        // 9. Updates & Info
        SettingGroup(
            title = context.getString(R.string.settings_section_updates_info),
            items = listOf(
                SettingItem(
                    RhythmIcons.Update,
                    context.getString(R.string.settings_updates_title),
                    context.getString(R.string.settings_updates_desc),
                    palette = SettingsPalettes.SkyBlue,
                    toggleState = updatesEnabled,
                    onToggleChange = { enabled ->
                        if (enabled) {
                            if (BuildConfig.FLAVOR == "fdroid") {
                                showFdroidWarningDialog = true
                            } else {
                                appSettings.setUpdatesEnabled(true)
                            }
                        } else {
                            appSettings.setUpdatesEnabled(false)
                        }
                    },
                    onClick = { onNavigateTo(SettingsRoutes.UPDATES) }
                ),
                SettingItem(RhythmIcons.Info, context.getString(R.string.settings_about_title), context.getString(R.string.settings_about_desc), palette = SettingsPalettes.Slate, onClick = { onNavigateTo(SettingsRoutes.ABOUT) })
            )
        ),
        // 10. Advanced
        SettingGroup(
            title = context.getString(R.string.settings_section_advanced),
            items = listOf(
                SettingItem(RhythmIcons.BugReport, context.getString(R.string.settings_crash_log_history), context.getString(R.string.settings_crash_log_history_desc), palette = SettingsPalettes.Coral, onClick = { onNavigateTo(SettingsRoutes.CRASH_LOG_HISTORY) }),
                SettingItem(MaterialSymbolIcon("science"), context.getString(R.string.settings_labs), context.getString(R.string.settings_labs_desc), palette = SettingsPalettes.Purple, onClick = { onNavigateTo(SettingsRoutes.LABS) })
            )
        )
    ).filterNotNull()

    Box(modifier = Modifier.fillMaxSize().background(settingsPalette.background)) {
        InfinityAmbientHeaderGlow(
            modifier = Modifier.fillMaxWidth(),
            leftColor = if (currentSong?.artworkUri != null) trackAmbient.seamLeft else null,
            rightColor = if (currentSong?.artworkUri != null) trackAmbient.accent else null,
            depth = 290.dp,
            peakAlpha = (0.18f + bpmPulse * 0.16f).coerceIn(0f, 0.42f),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // === Compact Glass Top Bar (Back + Collapsed Title + Grid/List Segmented Toggle) ===
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .padding(horizontal = horizontalPad),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!isTablet) {
                    val backInteraction = remember { MutableInteractionSource() }
                    val backPressed by backInteraction.collectIsPressedAsState()
                    val backScale by animateFloatAsState(
                        targetValue = if (backPressed) InfinityMotion.PRESS_SCALE else 1f,
                        animationSpec = InfinityMotion.fastTween(),
                        label = "settings_back_scale"
                    )
                    InfinitySurface(
                        variant = InfinitySurfaceVariant.PILL,
                        shape = CircleShape,
                        customTint = settingsPalette.fillCard,
                        borderWidth = 0.5.dp,
                        modifier = Modifier
                            .size(40.dp)
                            .graphicsLayer {
                                scaleX = backScale
                                scaleY = backScale
                            }
                            .clickable(
                                interactionSource = backInteraction,
                                indication = null
                            ) {
                                if (isSearchActive) {
                                    searchQuery = ""
                                } else {
                                    HapticUtils.performHapticFeedback(context, hapticFeedback, HapticType.LIGHT)
                                    onBackClick()
                                }
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                imageVector = RhythmIcons.Navigation.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = settingsPalette.foreground,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showCollapsedTitle || isSearchActive,
                    enter = fadeIn(InfinityMotion.fastTween()),
                    exit = fadeOut(InfinityMotion.fastTween()),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = context.getString(R.string.settings_title),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp
                        ),
                        color = settingsPalette.foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!(showCollapsedTitle || isSearchActive)) {
                    Spacer(modifier = Modifier.weight(1f))
                }

                // Segmented Grid / List view switcher pill
                InfinitySurface(
                    variant = InfinitySurfaceVariant.PILL,
                    shape = CircleShape,
                    customTint = settingsPalette.fillCard,
                    borderWidth = 0.5.dp,
                    modifier = Modifier.height(38.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val activeSegFill = if (settingsPalette.isDark) {
                            Color.White.copy(alpha = 0.14f)
                        } else {
                            Color(0xFF101218).copy(alpha = 0.10f)
                        }
                        listOf(true to "grid_view", false to "view_agenda").forEach { (gridTarget, iconName) ->
                            val selected = isGridMode == gridTarget
                            val bg by animateColorAsState(
                                targetValue = if (selected) activeSegFill else Color.Transparent,
                                animationSpec = InfinityMotion.fastTween(),
                                label = "settings_view_seg_bg"
                            )
                            Box(
                                modifier = Modifier
                                    .size(width = 36.dp, height = 32.dp)
                                    .clip(CircleShape)
                                    .background(bg, CircleShape)
                                    .clickable {
                                        if (isGridMode != gridTarget) {
                                            HapticUtils.performHapticFeedback(context, hapticFeedback, HapticType.LIGHT)
                                            isGridMode = gridTarget
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = MaterialSymbolIcon(iconName, filled = selected),
                                    contentDescription = if (gridTarget) "Grid view" else "List view",
                                    tint = if (selected) settingsPalette.foreground else settingsPalette.mutedForeground,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (isSearchActive) {
                OxytocinSettingsSearchPill(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    hint = context.getString(R.string.search_settings_hint),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPad)
                        .padding(top = 4.dp, bottom = 10.dp)
                )
                SettingsSearchResults(
                    results = searchResults,
                    query = searchQuery,
                    onResultClick = { result ->
                        SettingHighlightController.requestHighlight(
                            settingKey = result.settingKey,
                            title = result.title
                        )
                        if (result.route != null) {
                            onNavigateTo(result.route)
                        }
                        searchQuery = ""
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPad)
                )
            } else {
                LazyColumn(
                    state = lazyListState,
                    contentPadding = PaddingValues(
                        bottom = 28.dp + LocalMiniPlayerPadding.current.calculateBottomPadding()
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPad)
                ) {
                    // Editorial Header
                    item(key = "settings_editorial_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 14.dp),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = context.getString(R.string.settings_title),
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontSize = 33.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.9).sp
                                ),
                                color = settingsPalette.foreground
                            )
                            Box(
                                modifier = Modifier
                                    .padding(bottom = 6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (settingsPalette.isDark) Color.White.copy(alpha = 0.08f)
                                        else Color(0xFF101218).copy(alpha = 0.06f)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Oxytocin v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = settingsPalette.mutedForeground
                                )
                            }
                        }
                    }

                    // Frosted Inline Search Pill
                    item(key = "settings_search_pill") {
                        OxytocinSettingsSearchPill(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            hint = context.getString(R.string.search_settings_hint),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 14.dp)
                        )
                    }

                    if (showSettingsSuggestions) {
                        item(key = "settings_suggestions") {
                            SettingsTipsRow(
                                onNavigateTo = onNavigateTo,
                                rhythmGuardMode = rhythmGuardMode,
                                appMode = appMode,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp)
                            )
                        }
                    }

                    item(key = "settings_body_mode") {
                        AnimatedContent(
                            targetState = isGridMode,
                            transitionSpec = {
                                (fadeIn(InfinityMotion.baseTween()) + scaleIn(initialScale = 0.985f, animationSpec = InfinityMotion.baseTween())) togetherWith
                                    (fadeOut(InfinityMotion.fastTween()) + scaleOut(targetScale = 0.99f, animationSpec = InfinityMotion.fastTween()))
                            },
                            label = "settings_grid_list_switch"
                        ) { gridActive ->
                            if (gridActive) {
                                val openRoute: (String) -> Unit = { route ->
                                    HapticUtils.performHapticFeedback(context, hapticFeedback, HapticType.LIGHT)
                                    onNavigateTo(route)
                                }
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Top Featured Bento Duo
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OxytocinBentoCard(
                                            title = "Theme & Look",
                                            subtitle = "Colors, glass & typography",
                                            icon = RhythmIcons.Palette,
                                            featured = true,
                                            modifier = Modifier.weight(1f),
                                            onClick = { openRoute(SettingsRoutes.THEME_CUSTOMIZATION) }
                                        )
                                        OxytocinBentoCard(
                                            title = "Now Playing",
                                            subtitle = "Cover, blur & layout",
                                            icon = RhythmIcons.MusicNote,
                                            featured = true,
                                            modifier = Modifier.weight(1f),
                                            onClick = { openRoute(SettingsRoutes.PLAYER_CUSTOMIZATION) }
                                        )
                                    }

                                    OxytocinSettingsSectionLabel("Sound & Playback")
                                    OxytocinBentoGrid(
                                        cards = listOf(
                                            OxytocinBentoEntry("Audio & EQ", "Equalizer & tuning", RhythmIcons.Equalizer) { openRoute(SettingsRoutes.EQUALIZER) },
                                            OxytocinBentoEntry("Playback", "Crossfade & engine", RhythmIcons.Play) { openRoute(SettingsRoutes.PLAYBACK) },
                                            OxytocinBentoEntry("Lyrics & Sync", "Sources & style", MaterialSymbolIcon("subtitles")) { openRoute(SettingsRoutes.LYRICS) },
                                            OxytocinBentoEntry("Queue", "Auto-queue & order", RhythmIcons.Queue) { openRoute(SettingsRoutes.QUEUE) },
                                            OxytocinBentoEntry("Sleep Timer", "Auto-stop timer", RhythmIcons.AccessTime) { openRoute(SettingsRoutes.SLEEP_TIMER) },
                                            OxytocinBentoEntry("Performance", "Smoothness & battery", MaterialSymbolIcon("speed")) { openRoute(SettingsRoutes.BATTERY_SAVER) },
                                        )
                                    )

                                    OxytocinSettingsSectionLabel("Customize & Controls")
                                    OxytocinBentoGrid(
                                        cards = buildList {
                                            add(OxytocinBentoEntry("Mini-Player", "Aura & floating bar", MaterialSymbolIcon("dock_to_bottom")) { openRoute(SettingsRoutes.MINIPLAYER_CUSTOMIZATION) })
                                            add(OxytocinBentoEntry("External Player", "Opened audio files", MaterialSymbolIcon("open_in_new")) { openRoute(SettingsRoutes.EXTERNAL_PLAYER_CUSTOMIZATION) })
                                            if (appMode == "LOCAL") {
                                                add(OxytocinBentoEntry("Home Screen", "Hero & sections", RhythmIcons.Home) { openRoute(SettingsRoutes.HOME_SCREEN) })
                                                add(OxytocinBentoEntry("Widgets", "Home screen cards", MaterialSymbolIcon("widgets")) { openRoute(SettingsRoutes.WIDGET) })
                                            }
                                            add(OxytocinBentoEntry("Gestures", "Swipes & shortcuts", MaterialSymbolIcon("gesture")) { openRoute(SettingsRoutes.GESTURES) })
                                            add(OxytocinBentoEntry("Language", context.getString(R.string.settings_language_desc), RhythmIcons.Public) {
                                                HapticUtils.performHapticFeedback(context, hapticFeedback, HapticType.LIGHT)
                                                showLanguageSwitcher = true
                                            })
                                            if (appMode == "LOCAL") {
                                                add(
                                                    OxytocinBentoEntry(
                                                        title = "Default Screen",
                                                        subtitle = if (defaultScreen == "library") context.getString(R.string.library) else context.getString(R.string.home),
                                                        icon = RhythmIcons.Home
                                                    ) {
                                                        HapticUtils.performHapticFeedback(context, hapticFeedback, HapticType.LIGHT)
                                                        showDefaultScreenDialog = true
                                                    }
                                                )
                                            }
                                        }
                                    )

                                    // Compact Quick Toggles Glass Card
                                    OxytocinSettingsSectionLabel("Quick Toggles")
                                    InfinitySurface(
                                        variant = InfinitySurfaceVariant.CARD,
                                        shape = RoundedCornerShape(24.dp),
                                        customTint = settingsPalette.fillCard,
                                        borderWidth = 0.5.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            OxytocinQuickToggleRow(
                                                title = "Cute Cats",
                                                subtitle = "Cat companion on refresh & empty states",
                                                icon = MaterialSymbolIcon("pets", filled = cuteCatsEnabled),
                                                checked = cuteCatsEnabled,
                                                onCheckedChange = {
                                                    HapticUtils.performHapticFeedback(context, hapticFeedback, HapticType.LIGHT)
                                                    appSettings.setCuteCatsEnabled(it)
                                                }
                                            )
                                            OxytocinHairlineInset()
                                            OxytocinQuickToggleRow(
                                                title = context.getString(R.string.settings_haptic_feedback),
                                                subtitle = "Tactile ticks across controls",
                                                icon = MaterialSymbolIcon("touch_app"),
                                                checked = hapticFeedbackEnabled,
                                                onCheckedChange = {
                                                    HapticUtils.performHapticFeedback(context, hapticFeedback, HapticType.LIGHT)
                                                    appSettings.setHapticFeedbackEnabled(it)
                                                }
                                            )
                                            OxytocinHairlineInset()
                                            OxytocinQuickToggleRow(
                                                title = context.getString(R.string.settings_show_keyboard_on_search_open),
                                                subtitle = "Raise keyboard immediately in Search",
                                                icon = RhythmIcons.Search,
                                                checked = showKeyboardOnSearchOpen,
                                                onCheckedChange = {
                                                    HapticUtils.performHapticFeedback(context, hapticFeedback, HapticType.LIGHT)
                                                    appSettings.setShowKeyboardOnSearchOpen(it)
                                                }
                                            )
                                            OxytocinHairlineInset()
                                            OxytocinQuickToggleRow(
                                                title = context.getString(R.string.settings_suggestions),
                                                subtitle = "Contextual tips strip at the top",
                                                icon = MaterialSymbolIcon("lightbulb"),
                                                checked = showSettingsSuggestions,
                                                onCheckedChange = {
                                                    HapticUtils.performHapticFeedback(context, hapticFeedback, HapticType.LIGHT)
                                                    appSettings.setShowSettingsSuggestions(it)
                                                }
                                            )
                                        }
                                    }

                                    OxytocinSettingsSectionLabel("Library & Storage")
                                    OxytocinBentoGrid(
                                        cards = buildList {
                                            if (appMode == "LOCAL") {
                                                add(OxytocinBentoEntry("Offline & Downloads", "Covers, art & lyrics", MaterialSymbolIcon("download_for_offline", filled = true)) { openRoute(SettingsRoutes.OFFLINE_DOWNLOADS) })
                                                add(OxytocinBentoEntry("Media Scan", "Folders & filters", RhythmIcons.Folder) { openRoute(SettingsRoutes.MEDIA_SCAN) })
                                                add(OxytocinBentoEntry("Artist Parsing", "Collaborator splits", RhythmIcons.Artist) { openRoute(SettingsRoutes.ARTIST_SEPARATORS) })
                                                add(OxytocinBentoEntry("Playlists", "Import, sync & rules", MaterialSymbolIcon("playlist_add_check_circle")) { openRoute(SettingsRoutes.PLAYLISTS) })
                                                add(OxytocinBentoEntry("Library", "Tabs & sorting", RhythmIcons.Library) { openRoute(SettingsRoutes.LIBRARY_SETTINGS) })
                                                add(OxytocinBentoEntry("Cache & Storage", "Inspect & clear", RhythmIcons.Storage) { openRoute(SettingsRoutes.CACHE_MANAGEMENT) })
                                                add(OxytocinBentoEntry("Backup & Restore", "Export preferences", MaterialSymbolIcon("backup")) { openRoute(SettingsRoutes.BACKUP_RESTORE) })
                                            }
                                            add(OxytocinBentoEntry("Listening Stats", "Play counts & recap", MaterialSymbolIcon("auto_graph")) { openRoute(SettingsRoutes.RHYTHM_STATS) })
                                        }
                                    )

                                    OxytocinSettingsSectionLabel("System & Services")
                                    OxytocinBentoGrid(
                                        cards = listOf(
                                            OxytocinBentoEntry("System & HyperOS", "Super Island & 120Hz", MaterialSymbolIcon("smartphone", filled = true)) { openRoute(SettingsRoutes.HYPEROS_SYSTEM) },
                                            OxytocinBentoEntry("Notifications", "Media card & alerts", RhythmIcons.Notifications) { openRoute(SettingsRoutes.NOTIFICATIONS) },
                                            OxytocinBentoEntry("Integrations", "APIs & metadata", MaterialSymbolIcon("hub")) { openRoute(SettingsRoutes.API_MANAGEMENT) },
                                            OxytocinBentoEntry("Guard", "Privacy & diagnostics", RhythmIcons.Security) { openRoute(SettingsRoutes.RHYTHM_GUARD) },
                                            OxytocinBentoEntry("Labs", "HDR & experiments", MaterialSymbolIcon("science")) { openRoute(SettingsRoutes.LABS) },
                                            OxytocinBentoEntry("Crash Logs", "Recent error reports", RhythmIcons.BugReport) { openRoute(SettingsRoutes.CRASH_LOG_HISTORY) },
                                        )
                                    )

                                    OxytocinSettingsSectionLabel("Updates & Info")
                                    InfinitySurface(
                                        variant = InfinitySurfaceVariant.CARD,
                                        shape = RoundedCornerShape(24.dp),
                                        customTint = settingsPalette.fillCard,
                                        borderWidth = 0.5.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { openRoute(SettingsRoutes.UPDATES) }
                                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(38.dp)
                                                        .clip(RoundedCornerShape(13.dp))
                                                        .background(
                                                            if (settingsPalette.isDark) Color.White.copy(alpha = 0.08f)
                                                            else Color(0xFF101218).copy(alpha = 0.06f)
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = RhythmIcons.Update,
                                                        contentDescription = null,
                                                        tint = settingsPalette.foreground,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(14.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = context.getString(R.string.settings_updates_title),
                                                        style = MaterialTheme.typography.titleMedium.copy(
                                                            fontSize = 15.5.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        ),
                                                        color = settingsPalette.foreground
                                                    )
                                                    Text(
                                                        text = "Check for Oxytocin releases",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = settingsPalette.mutedForeground
                                                    )
                                                }
                                                InfinitySwitch(
                                                    checked = updatesEnabled,
                                                    onCheckedChange = { enabled ->
                                                        if (enabled) {
                                                            if (BuildConfig.FLAVOR == "fdroid") {
                                                                showFdroidWarningDialog = true
                                                            } else {
                                                                appSettings.setUpdatesEnabled(true)
                                                            }
                                                        } else {
                                                            appSettings.setUpdatesEnabled(false)
                                                        }
                                                    }
                                                )
                                            }
                                            OxytocinHairlineInset()
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { openRoute(SettingsRoutes.ABOUT) }
                                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(38.dp)
                                                        .clip(RoundedCornerShape(13.dp))
                                                        .background(
                                                            if (settingsPalette.isDark) Color.White.copy(alpha = 0.08f)
                                                            else Color(0xFF101218).copy(alpha = 0.06f)
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = RhythmIcons.Info,
                                                        contentDescription = null,
                                                        tint = settingsPalette.foreground,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(14.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = context.getString(R.string.settings_about_title),
                                                        style = MaterialTheme.typography.titleMedium.copy(
                                                            fontSize = 15.5.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        ),
                                                        color = settingsPalette.foreground
                                                    )
                                                    Text(
                                                        text = "Oxytocin v${BuildConfig.VERSION_NAME} · Credits & license",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = settingsPalette.mutedForeground
                                                    )
                                                }
                                                Icon(
                                                    imageVector = MaterialSymbolIcon("chevron_right"),
                                                    contentDescription = null,
                                                    tint = settingsPalette.mutedForeground.copy(alpha = 0.7f),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                // Unified List Mode using rewritten Material3SettingsGroup
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    settingGroups.forEach { group ->
                                        val materialItems = group.items.map { item ->
                                            Material3SettingsItem(
                                                icon = item.icon,
                                                palette = item.palette,
                                                settingKey = item.settingKey,
                                                settingTitle = item.title,
                                                title = { Text(item.title) },
                                                description = item.description?.let { descriptionText ->
                                                    { Text(descriptionText) }
                                                },
                                                trailingContent = when {
                                                    item.toggleState != null && item.onClick != null -> {
                                                        {
                                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                                Icon(
                                                                    imageVector = MaterialSymbolIcon("chevron_right"),
                                                                    contentDescription = null,
                                                                    modifier = Modifier.size(18.dp),
                                                                    tint = settingsPalette.mutedForeground.copy(alpha = 0.65f)
                                                                )
                                                                Spacer(modifier = Modifier.width(10.dp))
                                                                InfinitySwitch(
                                                                    checked = item.toggleState,
                                                                    onCheckedChange = {
                                                                        HapticUtils.performHapticFeedback(context, hapticFeedback, HapticType.LIGHT)
                                                                        item.onToggleChange?.invoke(it)
                                                                    }
                                                                )
                                                            }
                                                        }
                                                    }
                                                    item.toggleState != null -> {
                                                        {
                                                            InfinitySwitch(
                                                                checked = item.toggleState,
                                                                onCheckedChange = {
                                                                    HapticUtils.performHapticFeedback(context, hapticFeedback, HapticType.LIGHT)
                                                                    item.onToggleChange?.invoke(it)
                                                                }
                                                            )
                                                        }
                                                    }
                                                    item.onClick != null -> {
                                                        {
                                                            Icon(
                                                                imageVector = MaterialSymbolIcon("chevron_right"),
                                                                contentDescription = null,
                                                                modifier = Modifier.size(18.dp),
                                                                tint = settingsPalette.mutedForeground.copy(alpha = 0.65f)
                                                            )
                                                        }
                                                    }
                                                    else -> null
                                                },
                                                isHighlighted = false,
                                                enabled = item.enabled,
                                                onClick = when {
                                                    item.onClick != null -> {
                                                        {
                                                            HapticUtils.performHapticFeedback(context, hapticFeedback, HapticType.LIGHT)
                                                            item.onClick.invoke()
                                                        }
                                                    }
                                                    item.toggleState != null && item.onToggleChange != null -> {
                                                        {
                                                            HapticUtils.performHapticFeedback(context, hapticFeedback, HapticType.LIGHT)
                                                            item.onToggleChange.invoke(!item.toggleState)
                                                        }
                                                    }
                                                    else -> null
                                                }
                                            )
                                        }
                                        Material3SettingsGroup(
                                            title = group.title,
                                            items = materialItems,
                                            containerColor = settingsPalette.fillCard
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showDefaultScreenDialog) {
            DefaultScreenDialog(
                onDismiss = { showDefaultScreenDialog = false },
                appSettings = appSettings,
                haptic = hapticFeedback
            )
        }

        if (showLanguageSwitcher) {
            LanguageSwitcherBottomSheet(
                onDismiss = { showLanguageSwitcher = false }
            )
        }

        if (showFdroidWarningDialog) {
            FdroidUpdateWarningDialog(
                onDismiss = { showFdroidWarningDialog = false },
                onConfirm = {
                    appSettings.setUpdatesEnabled(true)
                }
            )
        }
    }
}

private class OxytocinBentoEntry(
    val title: String,
    val subtitle: String,
    val icon: Any,
    val onClick: () -> Unit,
)

@Composable
private fun OxytocinSettingsSectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.75.sp
        ),
        color = InfinityTokens.palette().mutedForeground,
        modifier = Modifier.padding(start = 6.dp, top = 12.dp, bottom = 2.dp)
    )
}

@Composable
private fun OxytocinHairlineInset() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 68.dp, end = 18.dp)
            .height(0.5.dp)
            .background(InfinityTokens.palette().dividerHairline)
    )
}

@Composable
private fun OxytocinBentoGrid(cards: List<OxytocinBentoEntry>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        cards.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { entry ->
                    OxytocinBentoCard(
                        title = entry.title,
                        subtitle = entry.subtitle,
                        icon = entry.icon,
                        modifier = Modifier.weight(1f),
                        onClick = entry.onClick
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun OxytocinBentoCard(
    title: String,
    subtitle: String,
    icon: Any,
    modifier: Modifier = Modifier,
    featured: Boolean = false,
    onClick: () -> Unit,
) {
    val palette = InfinityTokens.palette()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) InfinityMotion.PRESS_SCALE else 1f,
        animationSpec = InfinityMotion.fastTween(),
        label = "bento_card_scale"
    )
    val badgeBg = if (palette.isDark) Color.White.copy(alpha = 0.085f) else Color(0xFF101218).copy(alpha = 0.065f)
    val ringColor = if (palette.isDark) Color.White.copy(alpha = 0.055f) else Color(0xFF101218).copy(alpha = 0.05f)

    InfinitySurface(
        variant = InfinitySurfaceVariant.CARD,
        shape = RoundedCornerShape(24.dp),
        customTint = palette.fillCard,
        borderWidth = 0.5.dp,
        modifier = modifier
            .height(if (featured) 122.dp else 104.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle architectural corner arc accent
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension * if (featured) 0.58f else 0.46f
                drawCircle(
                    color = ringColor,
                    radius = r,
                    center = Offset(size.width * 0.96f, size.height * 0.08f),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    modifier = Modifier.size(if (featured) 38.dp else 34.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = badgeBg,
                    border = BorderStroke(0.5.dp, palette.borderSubtle),
                    tonalElevation = 0.dp
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        when (icon) {
                            is MaterialSymbolIcon -> Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = palette.foreground.copy(alpha = 0.92f),
                                modifier = Modifier.size(if (featured) 20.dp else 18.dp)
                            )
                            is ImageVector -> Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = palette.foreground.copy(alpha = 0.92f),
                                modifier = Modifier.size(if (featured) 20.dp else 18.dp)
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = if (featured) 15.5.sp else 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.2).sp
                        ),
                        color = palette.foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            lineHeight = 14.sp
                        ),
                        color = palette.mutedForeground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun OxytocinQuickToggleRow(
    title: String,
    subtitle: String,
    icon: MaterialSymbolIcon,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val palette = InfinityTokens.palette()
    val badgeBg = if (palette.isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF101218).copy(alpha = 0.06f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(38.dp),
            shape = RoundedCornerShape(13.dp),
            color = badgeBg,
            border = BorderStroke(0.5.dp, palette.borderSubtle),
            tonalElevation = 0.dp
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.foreground.copy(alpha = 0.92f),
                    modifier = Modifier.size(19.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                color = palette.mutedForeground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        InfinitySwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun OxytocinSettingsSearchPill(
    query: String,
    onQueryChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
) {
    val palette = InfinityTokens.palette()
    InfinitySurface(
        variant = InfinitySurfaceVariant.PILL,
        shape = CircleShape,
        customTint = palette.fillCard,
        borderWidth = 0.5.dp,
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = RhythmIcons.Search,
                contentDescription = null,
                tint = palette.mutedForeground,
                modifier = Modifier.size(19.dp)
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp),
                        color = palette.mutedForeground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = palette.foreground,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    cursorBrush = SolidColor(palette.accent),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(
                            if (palette.isDark) Color.White.copy(alpha = 0.12f)
                            else Color(0xFF101218).copy(alpha = 0.08f)
                        )
                        .clickable { onQueryChange("") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = MaterialSymbolIcon("close"),
                        contentDescription = "Clear search",
                        tint = palette.foreground,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SettingRow(item: SettingItem) {
    val hapticFeedback = LocalHapticFeedback.current
    val context = LocalContext.current
    val appSettings = AppSettings.getInstance(context)
    val hapticFeedbackEnabled by appSettings.hapticFeedbackEnabled.collectAsState()
    
    // Animation states
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "setting_scale"
    )
    
    val iconBackgroundColor by animateColorAsState(
        targetValue = when {
            item.toggleState == true -> MaterialTheme.colorScheme.primaryContainer
            isPressed -> MaterialTheme.colorScheme.secondaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerHighest
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "icon_bg_color"
    )
    
    val iconTintColor by animateColorAsState(
        targetValue = when {
            item.toggleState == true -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "icon_tint_color"
    )
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Icon container with expressive design
        item.icon?.let { icon ->
            Surface(
                modifier = Modifier.size(40.dp),
                shape = RoundedCornerShape(24.dp),
                color = iconBackgroundColor,
                tonalElevation = if (item.toggleState == true) 2.dp else 0.dp
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = item.title,
                        modifier = Modifier.size(24.dp),
                        tint = iconTintColor
                    )
                }
            }
            
            Spacer(modifier = Modifier.width(16.dp))
        }
        
        Column(
            modifier = Modifier
                .weight(1f)
                .then(
                    if (item.onClick != null && item.toggleState == null) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                isPressed = true
                                HapticUtils.performHapticFeedback(context, hapticFeedback, HapticType.HEAVY)
                                item.onClick()
                            }
                        )
                    } else if (item.onClick != null && item.toggleState != null) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                isPressed = true
                                HapticUtils.performHapticFeedback(context, hapticFeedback, HapticType.HEAVY)
                                item.onClick()
                            }
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            item.description?.let {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = MaterialTheme.typography.bodyMedium.lineHeight
                )
            }
        }

        if (item.toggleState != null && item.onClick != null) {
            Icon(
                imageVector = MaterialSymbolIcon("arrow_forward_ios", filled = true),
                contentDescription = stringResource(R.string.cd_navigate),
                modifier = Modifier
                    .size(18.dp)
                    .padding(end = 8.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
            AnimatedSwitch(
                checked = item.toggleState,
                onCheckedChange = {
                    HapticUtils.performHapticFeedback(context, hapticFeedback, HapticType.LIGHT)
                    item.onToggleChange?.invoke(it)
                }
            )
        } else if (item.toggleState != null) {
            AnimatedSwitch(
                checked = item.toggleState,
                onCheckedChange = {
                    HapticUtils.performHapticFeedback(context, hapticFeedback, HapticType.LIGHT)
                    item.onToggleChange?.invoke(it)
                }
            )
        } else if (item.onClick != null) {
            Icon(
                imageVector = MaterialSymbolIcon("arrow_forward_ios", filled = true),
                contentDescription = stringResource(R.string.cd_navigate),
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SettingsScreenPreview() {
    RhythmTheme {
        SettingsScreen(onBackClick = {}, onNavigateTo = {})
    }
}

// Wrapper function for navigation
@OptIn(ExperimentalAnimationApi::class)
@Composable
fun SettingsScreenWrapper(
    onBack: () -> Unit,
    appSettings: chromahub.rhythm.app.shared.data.model.AppSettings,
    navController: androidx.navigation.NavController,
    musicViewModel: MusicViewModel
) {
    val isTablet = windowScreenWidthDp() >= 600
    val isLandscapeTablet = isTablet && windowScreenWidthDp() > windowScreenHeightDp()

    var routeStack by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var showSleepTimerBottomSheet by rememberSaveable { mutableStateOf(false) }
    val currentSong by musicViewModel.currentSong.collectAsState()
    val isPlaying by musicViewModel.isPlaying.collectAsState()
    val appMode by appSettings.appMode.collectAsState()

    // Hoist the main settings scroll state to persist across navigation
    val mainSettingsScrollState = rememberSaveable(
        saver = LazyListStateSaver
    ) {
        LazyListState()
    }

    // Handle back navigation
    val handleBack: () -> Unit = {
        if (routeStack.isNotEmpty()) {
            routeStack = routeStack.dropLast(1)
        } else {
            onBack()
        }
    }

    // Consume any initial subroute requested by external callers (e.g., open settings -> specific pane)
    val pendingSettingsSubroute by appSettings.pendingSettingsSubroute.collectAsState()
    LaunchedEffect(pendingSettingsSubroute) {
        val pending = pendingSettingsSubroute ?: appSettings.consumeInitialSettingsSubroute()
        if (!pending.isNullOrBlank()) {
            routeStack = listOf(pending)
            appSettings.consumeInitialSettingsSubroute()
        }
    }

    // Handle system back gestures when in subsettings
    BackHandler(enabled = routeStack.isNotEmpty()) {
        handleBack()
    }

    val onNavigateToSubsetting: (String) -> Unit = { route: String ->
        if (route == SettingsRoutes.RHYTHM_STATS) {
            val localStatsRoute = Screen.RhythmStats.route
            val streamingStatsRoute = "streaming_rhythm_stats"
            when {
                navController.graph.findNode(streamingStatsRoute) != null -> navController.navigate(streamingStatsRoute)
                navController.graph.findNode(localStatsRoute) != null -> navController.navigate(localStatsRoute)
                appMode == "STREAMING" -> {
                    appSettings.setInitialStreamingRoute(streamingStatsRoute)
                    if (!navController.popBackStack()) {
                        safeNavigateToMain(navController)
                    }
                }
                else -> {
                    appSettings.setInitialStreamingRoute(localStatsRoute)
                    if (!navController.popBackStack()) {
                        safeNavigateToMain(navController)
                    }
                }
            }
        } else if (route == SettingsRoutes.EQUALIZER) {
            navController.navigate(Screen.Equalizer.route)
        } else if (route == SettingsRoutes.VIPER) {
            navController.navigate(Screen.TunerViper.route)
        } else if (route == SettingsRoutes.SLEEP_TIMER) {
            showSleepTimerBottomSheet = true
        } else {
            if (routeStack.lastOrNull() != route) {
                routeStack = routeStack + route
                RhythmThemeEffectTrigger.onPlaybackAction(RhythmThemeGlitchAction.UI_NAVIGATION)
            }
        }
    }

    if (isLandscapeTablet) {
        // Tablet layout: Master-detail with settings always visible on left
        Row(modifier = Modifier.fillMaxSize()) {
            // Master pane - always visible settings list
            Surface(
                modifier = Modifier
                    .weight(0.35f)
                    .fillMaxHeight(),
            ) {
                SettingsScreen(
                    onBackClick = handleBack,
                    onNavigateTo = { route ->
                        if (route == SettingsRoutes.RHYTHM_STATS || route == SettingsRoutes.EQUALIZER || route == SettingsRoutes.VIPER || route == SettingsRoutes.SLEEP_TIMER) {
                            onNavigateToSubsetting(route)
                        } else {
                            routeStack = listOf(route)
                        }
                    },
                    scrollState = mainSettingsScrollState,
                    isTablet = true
                )
            }

            // Divider

            // Detail pane - subsettings or placeholder
            Surface(
                modifier = Modifier
                    .weight(0.65f)
                    .fillMaxHeight(),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp
            ) {
                AnimatedContent(
                    targetState = routeStack,
                    transitionSpec = {
                        val isBacking = targetState.size < initialState.size
                        if (!isBacking && targetState.isNotEmpty()) {
                            slideInHorizontally(
                                initialOffsetX = { it },
                                animationSpec = tween(
                                    durationMillis = 400,
                                    easing = androidx.compose.animation.core.EaseOutCubic
                                )
                            ) + fadeIn(
                                animationSpec = tween(
                                    durationMillis = 350,
                                    delayMillis = 50
                                )
                            ) togetherWith
                            slideOutHorizontally(
                                targetOffsetX = { -it / 4 },
                                animationSpec = tween(
                                    durationMillis = 350,
                                    easing = androidx.compose.animation.core.EaseInCubic
                                )
                            ) + fadeOut(
                                animationSpec = tween(durationMillis = 250)
                            )
                        } else {
                            slideInHorizontally(
                                initialOffsetX = { -it / 4 },
                                animationSpec = tween(
                                    durationMillis = 400,
                                    easing = androidx.compose.animation.core.EaseOutCubic
                                )
                            ) + fadeIn(
                                animationSpec = tween(
                                    durationMillis = 350,
                                    delayMillis = 50
                                )
                            ) togetherWith
                            slideOutHorizontally(
                                targetOffsetX = { it },
                                animationSpec = tween(
                                    durationMillis = 350,
                                    easing = androidx.compose.animation.core.EaseInCubic
                                )
                            ) + fadeOut(
                                animationSpec = tween(durationMillis = 250)
                            )
                        }
                    },
                    label = "tablet_detail_navigation",
                    contentKey = { it.lastOrNull() ?: "placeholder" }
                ) { stack ->
                    val route = stack.lastOrNull()
                    when (route) {
                        SettingsRoutes.NOTIFICATIONS -> NotificationsSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.PLAYLISTS -> PlaylistsSettingsScreen(
                            onBackClick = handleBack,
                            onNavigateTo = onNavigateToSubsetting
                        )
                        SettingsRoutes.DEFAULT_PLAYLISTS -> DefaultPlaylistsSettingsScreen(
                            onBackClick = handleBack
                        )
                        SettingsRoutes.MEDIA_SCAN -> MediaScanSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.ARTIST_SEPARATORS -> ArtistSeparatorsSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.ABOUT -> chromahub.rhythm.app.shared.presentation.screens.settings.AboutScreen(
                            onBackClick = handleBack,
                            onNavigateToUpdates = { onNavigateToSubsetting(SettingsRoutes.UPDATES) },
                            onNavigateTo = onNavigateToSubsetting
                        )
                        SettingsRoutes.NATIVE_CAPABILITIES, SettingsRoutes.DEVICE_CAPABILITIES -> NativeCapabilitiesSettingsScreen(
                            onBackClick = handleBack
                        )
                        SettingsRoutes.EXTERNAL_CAPABILITIES, SettingsRoutes.AUDIO_CAPABILITIES, SettingsRoutes.AUDIO_ENGINE -> ExternalCapabilitiesSettingsScreen(
                            onBackClick = handleBack,
                            onNavigateTo = onNavigateToSubsetting
                        )
                        SettingsRoutes.DECODER_EXTENSIONS, SettingsRoutes.FALLBACK_ENGINES -> DecoderExtensionsSettingsScreen(
                            onBackClick = handleBack
                        )
                        SettingsRoutes.UPDATES -> UpdatesSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.LABS, SettingsRoutes.EXPERIMENTAL_FEATURES -> LabsSettingsScreen(
                            onBackClick = handleBack,
                            onNavigateTo = onNavigateToSubsetting,
                            onNavigateToGoSettings = { onNavigateToSubsetting(SettingsRoutes.GO_SETTINGS) }
                        )
                        SettingsRoutes.GO_SETTINGS -> chromahub.rhythm.app.features.streaming.presentation.screens.GoSettingsScreen(
                            onBackClick = handleBack,
                            onConfigureCurrentProvider = { serviceId ->
                                appSettings.setInitialStreamingRoute("streaming_service_setup/$serviceId")
                                appSettings.setAppMode("STREAMING")
                                if (!navController.popBackStack()) {
                                    safeNavigateToMain(navController)
                                }
                            }
                        )
                        SettingsRoutes.API_MANAGEMENT -> ApiManagementSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.OFFLINE_DOWNLOADS -> OfflineDownloadsSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.HYPEROS_SYSTEM -> HyperOsSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.CACHE_MANAGEMENT -> CacheManagementSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.BACKUP_RESTORE -> BackupRestoreSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.THEME_CUSTOMIZATION -> ThemeCustomizationSettingsScreen(
                            onBackClick = handleBack,
                            onNavigateToRhythmThemes = { }
                        )
                        SettingsRoutes.PLAYER_CUSTOMIZATION -> PlayerCustomizationSettingsScreen(
                            onBackClick = handleBack,
                            onNavigateToOfflineDownloads = { onNavigateToSubsetting(SettingsRoutes.OFFLINE_DOWNLOADS) }
                        )
                        SettingsRoutes.MINIPLAYER_CUSTOMIZATION -> MiniPlayerCustomizationSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.EXTERNAL_PLAYER_CUSTOMIZATION -> ExternalPlayerCustomizationSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.CRASH_LOG_HISTORY -> CrashLogHistorySettingsScreen(onBackClick = handleBack, appSettings = appSettings)
                        SettingsRoutes.QUEUE -> QueueSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.PLAYBACK -> PlaybackSettingsScreen(
                            onBackClick = handleBack,
                            onNavigateTo = onNavigateToSubsetting
                        )
                        SettingsRoutes.REPLAY_GAIN -> ReplayGainSettingsScreen(
                            onBackClick = handleBack,
                            onNavigateTo = onNavigateToSubsetting
                        )
                        SettingsRoutes.CROSSFADE -> CrossfadeSettingsScreen(
                            onBackClick = handleBack,
                            onNavigateTo = onNavigateToSubsetting
                        )
                        SettingsRoutes.RHYTHM_HAPTICS -> RhythmHapticsSettingsScreen(
                            onBackClick = handleBack,
                            onNavigateTo = onNavigateToSubsetting
                        )
                        SettingsRoutes.LYRICS -> LyricsSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.WIDGET -> WidgetSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.HOME_SCREEN -> HomeScreenCustomizationSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.GESTURES -> GesturesSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.LIBRARY_SETTINGS -> LibrarySettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.RHYTHM_GUARD -> RhythmGuardSettingsScreen(onBackClick = handleBack)
                        SettingsRoutes.BATTERY_SAVER -> PerformanceSettingsScreen(onBackClick = handleBack)
                        else -> PlaceholderSettingsScreen()
                    }
                }
            }
        }
    } else {
        // Phone layout: Traditional navigation with AnimatedContent
        AnimatedContent(
            targetState = routeStack,
            transitionSpec = {
                val isBacking = targetState.size < initialState.size
                if (!isBacking && targetState.isNotEmpty()) {
                    slideInHorizontally(
                        initialOffsetX = { it },
                        animationSpec = tween(
                            durationMillis = 400,
                            easing = androidx.compose.animation.core.EaseOutCubic
                        )
                    ) + fadeIn(
                        animationSpec = tween(
                            durationMillis = 350,
                            delayMillis = 50
                        )
                    ) + scaleIn(
                        initialScale = 0.92f,
                        animationSpec = tween(
                            durationMillis = 400,
                            easing = androidx.compose.animation.core.EaseOutCubic
                        )
                    ) togetherWith
                    slideOutHorizontally(
                        targetOffsetX = { -it / 4 },
                        animationSpec = tween(
                            durationMillis = 350,
                            easing = androidx.compose.animation.core.EaseInCubic
                        )
                    ) + fadeOut(
                        animationSpec = tween(durationMillis = 250)
                    ) + scaleOut(
                        targetScale = 0.95f,
                        animationSpec = tween(
                            durationMillis = 350,
                            easing = androidx.compose.animation.core.EaseInCubic
                        )
                    )
                } else {
                    slideInHorizontally(
                        initialOffsetX = { -it / 4 },
                        animationSpec = tween(
                            durationMillis = 400,
                            easing = androidx.compose.animation.core.EaseOutCubic
                        )
                    ) + fadeIn(
                        animationSpec = tween(
                            durationMillis = 350,
                            delayMillis = 50
                        )
                    ) + scaleIn(
                        initialScale = 0.95f,
                        animationSpec = tween(
                            durationMillis = 400,
                            easing = androidx.compose.animation.core.EaseOutCubic
                        )
                    ) togetherWith
                    slideOutHorizontally(
                        targetOffsetX = { it },
                        animationSpec = tween(
                            durationMillis = 350,
                            easing = androidx.compose.animation.core.EaseInCubic
                        )
                    ) + fadeOut(
                        animationSpec = tween(durationMillis = 250)
                    ) + scaleOut(
                        targetScale = 0.92f,
                        animationSpec = tween(
                            durationMillis = 350,
                            easing = androidx.compose.animation.core.EaseInCubic
                        )
                    )
                }
            },
            label = "settings_navigation",
            contentKey = { it.lastOrNull() ?: "main_settings" }
        ) { stack ->
            val route = stack.lastOrNull()
            when (route) {
                SettingsRoutes.NOTIFICATIONS -> NotificationsSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.PLAYLISTS -> PlaylistsSettingsScreen(
                    onBackClick = handleBack,
                    onNavigateTo = onNavigateToSubsetting
                )
                SettingsRoutes.DEFAULT_PLAYLISTS -> DefaultPlaylistsSettingsScreen(
                    onBackClick = handleBack
                )
                SettingsRoutes.MEDIA_SCAN -> MediaScanSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.ARTIST_SEPARATORS -> ArtistSeparatorsSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.ABOUT -> chromahub.rhythm.app.shared.presentation.screens.settings.AboutScreen(
                    onBackClick = handleBack,
                    onNavigateToUpdates = { onNavigateToSubsetting(SettingsRoutes.UPDATES) },
                    onNavigateTo = onNavigateToSubsetting
                )
                SettingsRoutes.NATIVE_CAPABILITIES, SettingsRoutes.DEVICE_CAPABILITIES -> NativeCapabilitiesSettingsScreen(
                    onBackClick = handleBack
                )
                SettingsRoutes.EXTERNAL_CAPABILITIES, SettingsRoutes.AUDIO_CAPABILITIES, SettingsRoutes.AUDIO_ENGINE -> ExternalCapabilitiesSettingsScreen(
                    onBackClick = handleBack,
                    onNavigateTo = onNavigateToSubsetting
                )
                SettingsRoutes.DECODER_EXTENSIONS, SettingsRoutes.FALLBACK_ENGINES -> DecoderExtensionsSettingsScreen(
                    onBackClick = handleBack
                )
                SettingsRoutes.UPDATES -> UpdatesSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.LABS, SettingsRoutes.EXPERIMENTAL_FEATURES -> LabsSettingsScreen(
                    onBackClick = handleBack,
                    onNavigateTo = onNavigateToSubsetting,
                    onNavigateToGoSettings = { onNavigateToSubsetting(SettingsRoutes.GO_SETTINGS) }
                )
                SettingsRoutes.GO_SETTINGS -> chromahub.rhythm.app.features.streaming.presentation.screens.GoSettingsScreen(
                    onBackClick = handleBack,
                    onConfigureCurrentProvider = { serviceId ->
                        appSettings.setInitialStreamingRoute("streaming_service_setup/$serviceId")
                        appSettings.setAppMode("STREAMING")
                        if (!navController.popBackStack()) {
                            safeNavigateToMain(navController)
                        }
                    }
                )
                SettingsRoutes.API_MANAGEMENT -> ApiManagementSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.OFFLINE_DOWNLOADS -> OfflineDownloadsSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.HYPEROS_SYSTEM -> HyperOsSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.CACHE_MANAGEMENT -> CacheManagementSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.BACKUP_RESTORE -> BackupRestoreSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.THEME_CUSTOMIZATION -> ThemeCustomizationSettingsScreen(
                    onBackClick = handleBack,
                    onNavigateToRhythmThemes = { }
                )
                SettingsRoutes.PLAYER_CUSTOMIZATION -> PlayerCustomizationSettingsScreen(
                    onBackClick = handleBack,
                    onNavigateToOfflineDownloads = { onNavigateToSubsetting(SettingsRoutes.OFFLINE_DOWNLOADS) }
                )
                SettingsRoutes.MINIPLAYER_CUSTOMIZATION -> MiniPlayerCustomizationSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.EXTERNAL_PLAYER_CUSTOMIZATION -> ExternalPlayerCustomizationSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.CRASH_LOG_HISTORY -> CrashLogHistorySettingsScreen(onBackClick = handleBack, appSettings = appSettings)
                SettingsRoutes.QUEUE -> QueueSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.PLAYBACK -> PlaybackSettingsScreen(
                    onBackClick = handleBack,
                    onNavigateTo = onNavigateToSubsetting
                )
                SettingsRoutes.REPLAY_GAIN -> ReplayGainSettingsScreen(
                    onBackClick = handleBack,
                    onNavigateTo = onNavigateToSubsetting
                )
                SettingsRoutes.CROSSFADE -> CrossfadeSettingsScreen(
                    onBackClick = handleBack,
                    onNavigateTo = onNavigateToSubsetting
                )
                SettingsRoutes.RHYTHM_HAPTICS -> RhythmHapticsSettingsScreen(
                    onBackClick = handleBack,
                    onNavigateTo = onNavigateToSubsetting
                )
                SettingsRoutes.LYRICS -> LyricsSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.WIDGET -> WidgetSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.HOME_SCREEN -> HomeScreenCustomizationSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.GESTURES -> GesturesSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.LIBRARY_SETTINGS -> LibrarySettingsScreen(onBackClick = handleBack)
                SettingsRoutes.RHYTHM_GUARD -> RhythmGuardSettingsScreen(onBackClick = handleBack)
                SettingsRoutes.BATTERY_SAVER -> PerformanceSettingsScreen(onBackClick = handleBack)
                else -> SettingsScreen(
                    onBackClick = handleBack,
                    onNavigateTo = onNavigateToSubsetting,
                    scrollState = mainSettingsScrollState
                )
            }
        }
    }

    if (showSleepTimerBottomSheet) {
        SleepTimerBottomSheetNew(
            onDismiss = { showSleepTimerBottomSheet = false },
            currentSong = currentSong,
            isPlaying = isPlaying,
            musicViewModel = musicViewModel
        )
    }
}

private fun safeNavigateToMain(navController: androidx.navigation.NavController) {
    if (navController.graph.findNode("main") != null) {
        navController.navigate("main") { launchSingleTop = true }
    } else {
        val startDest = navController.graph.startDestinationRoute
        if (startDest != null) {
            navController.navigate(startDest) {
                popUpTo(startDest) { inclusive = true }
                launchSingleTop = true
            }
        }
    }
}

@Composable
fun AnimatedSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    InfinitySwitch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier
    )
}

data class SettingsTipData(
    val icon: MaterialSymbolIcon,
    val title: String,
    val text: String,
    val route: String? = null,
    val isPrimary: Boolean = false,
    val riskLevel: RhythmGuardRiskLevel? = null,
    val fillProgress: Float? = null
)

@Composable
fun SettingsTipsRow(
    onNavigateTo: (String) -> Unit,
    rhythmGuardMode: String,
    appMode: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var todayExposureMinutes by remember { mutableIntStateOf(0) }
    var currentVolumePercent by remember { mutableIntStateOf(0) }
    var currentRiskLevel by remember { mutableStateOf(RhythmGuardRiskLevel.LOW) }

    val appSettings = remember { chromahub.rhythm.app.shared.data.model.AppSettings.getInstance(context) }
    val limitMinutes by appSettings.rhythmGuardAlertThresholdMinutes.collectAsState()
    val manualVolumeFloat by appSettings.rhythmGuardManualVolumeThreshold.collectAsState()
    val autoBackupEnabled by appSettings.autoBackupEnabled.collectAsState()
    val lastBackupTimestamp by appSettings.lastBackupTimestamp.collectAsState()
    val updatesEnabled by appSettings.updatesEnabled.collectAsState()
    val equalizerEnabled by appSettings.equalizerEnabled.collectAsState()
    val crossfade by appSettings.crossfade.collectAsState()
    val crossfadeDuration by appSettings.crossfadeDuration.collectAsState()
    val replayGain by appSettings.replayGain.collectAsState()
    val playerThemeId by appSettings.playerThemeId.collectAsState()
    val playerAmbientBackdropEnabled by appSettings.playerAmbientBackdropEnabled.collectAsState()
    val agslFluidBackdropEnabled by appSettings.uiPrefs.agslFluidBackdropEnabled.collectAsState()
    val materialMoveControlsUp by appSettings.materialMoveControlsUp.collectAsState()
    val gesturePlayerSwipeDismiss by appSettings.gesturePlayerSwipeDismiss.collectAsState()
    val gesturePlayerSwipeUpQueue by appSettings.gesturePlayerSwipeUpQueue.collectAsState()
    val gesturePlayerSwipeTracks by appSettings.gesturePlayerSwipeTracks.collectAsState()
    val gestureArtworkDoubleTap by appSettings.gestureArtworkDoubleTap.collectAsState()
    val manualLibraryScanOnly by appSettings.manualLibraryScanOnly.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(limitMinutes, manualVolumeFloat, lifecycleOwner) {
        val statsRepo = chromahub.rhythm.app.shared.data.repository.PlaybackStatsRepository.getInstance(context)
        val audioManager = context.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager

        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val stats = statsRepo.loadSummary(chromahub.rhythm.app.shared.data.repository.StatsTimeRange.TODAY)
                todayExposureMinutes = (stats.totalDurationMs / 60000).toInt()

                val maxVol = audioManager.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC)
                val currentVol = audioManager.getStreamVolume(android.media.AudioManager.STREAM_MUSIC)
                val volumePercent = if (maxVol > 0) ((currentVol.toFloat() / maxVol) * 100).toInt() else 0
                currentVolumePercent = volumePercent

                val safeLimit = if (limitMinutes > 0) limitMinutes else 90
                val safeThreshold = (manualVolumeFloat * 100).toInt().coerceAtLeast(1)

                currentRiskLevel = chromahub.rhythm.app.shared.presentation.navigation.rhythmGuardResolveRiskLevel(
                    currentVolumePercent = volumePercent,
                    safeThresholdPercent = safeThreshold,
                    exposureMinutes = todayExposureMinutes,
                    exposureLimitMinutes = safeLimit
                )
                kotlinx.coroutines.delay(5000)
            }
        }
    }

    val tips = remember(
        rhythmGuardMode,
        appMode,
        todayExposureMinutes,
        currentVolumePercent,
        currentRiskLevel,
        autoBackupEnabled,
        lastBackupTimestamp,
        updatesEnabled,
        equalizerEnabled,
        crossfade,
        crossfadeDuration,
        replayGain,
        playerThemeId,
        playerAmbientBackdropEnabled,
        agslFluidBackdropEnabled,
        materialMoveControlsUp,
        gesturePlayerSwipeDismiss,
        gesturePlayerSwipeUpQueue,
        gesturePlayerSwipeTracks,
        gestureArtworkDoubleTap,
        manualLibraryScanOnly
    ) {
        val isLocalMode = appMode == "LOCAL"
        val hourOfDay = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)

        buildList {
            if (isLocalMode) {
                val guardStatus = when (rhythmGuardMode) {
                    "OFF" -> "Protection is off · $todayExposureMinutes min today at $currentVolumePercent% volume"
                    "MANUAL" -> "Manual guard active · $todayExposureMinutes min today at $currentVolumePercent% volume"
                    else -> "Auto guard active · $todayExposureMinutes min today at $currentVolumePercent% volume"
                }
                val safeLimit = if (limitMinutes > 0) limitMinutes else 90
                val progress = (todayExposureMinutes.toFloat() / safeLimit.toFloat()).coerceIn(0.05f, 1f)
                add(
                    SettingsTipData(
                        icon = RhythmIcons.Security,
                        title = context.getString(R.string.settings_rhythm_guard),
                        text = guardStatus,
                        route = SettingsRoutes.RHYTHM_GUARD,
                        isPrimary = true,
                        riskLevel = if (rhythmGuardMode == "OFF") null else currentRiskLevel,
                        fillProgress = if (rhythmGuardMode == "OFF") null else progress
                    )
                )
            }

            if (isLocalMode && !autoBackupEnabled) {
                val backupText = if (lastBackupTimestamp <= 0L) {
                    "No backup saved yet — enable auto backup to protect playlists and settings"
                } else {
                    "Auto backup is off — enable scheduled backups to keep changes safe"
                }
                add(
                    SettingsTipData(
                        icon = MaterialSymbolIcon("backup"),
                        title = context.getString(R.string.settings_backup_restore),
                        text = backupText,
                        route = SettingsRoutes.BACKUP_RESTORE
                    )
                )
            }

            if (isLocalMode && (!equalizerEnabled || !crossfade || !replayGain)) {
                val offFeatures = buildList {
                    if (!equalizerEnabled) add("Equalizer")
                    if (!crossfade) add("Crossfade")
                    if (!replayGain) add("ReplayGain")
                }
                add(
                    SettingsTipData(
                        icon = RhythmIcons.Equalizer,
                        title = context.getString(R.string.settingsscreen_audio_equalizer),
                        text = "${offFeatures.joinToString(", ")} ${if (offFeatures.size == 1) "is" else "are"} off — tune playback sound",
                        route = if (!equalizerEnabled) SettingsRoutes.EQUALIZER else SettingsRoutes.PLAYBACK
                    )
                )
            }

            val enabledGestures = listOf(
                gesturePlayerSwipeDismiss,
                gesturePlayerSwipeUpQueue,
                gesturePlayerSwipeTracks,
                gestureArtworkDoubleTap
            ).count { it }
            if (enabledGestures < 4) {
                add(
                    SettingsTipData(
                        icon = MaterialSymbolIcon("gesture"),
                        title = context.getString(R.string.settings_gestures),
                        text = "$enabledGestures of 4 player gestures enabled — configure swipe and tap controls",
                        route = SettingsRoutes.GESTURES
                    )
                )
            }

            val playerSummary = when (playerThemeId) {
                "EXPRESSIVE" -> {
                    val styleLabel = if (playerAmbientBackdropEnabled) {
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU && agslFluidBackdropEnabled) {
                            "Reactive ambient"
                        } else {
                            "Blur ambient"
                        }
                    } else {
                        "Accent color"
                    }
                    "Expressive player active with $styleLabel backdrop"
                }
                else -> "Infinity player active with living ambient backdrop"
            }
            add(
                SettingsTipData(
                    icon = RhythmIcons.MusicNote,
                    title = context.getString(R.string.settings_player_customization),
                    text = playerSummary,
                    route = SettingsRoutes.PLAYER_CUSTOMIZATION
                )
            )

            if (isLocalMode && manualLibraryScanOnly) {
                add(
                    SettingsTipData(
                        icon = RhythmIcons.Folder,
                        title = context.getString(R.string.settings_media_scan),
                        text = "Manual library scan active — pull to refresh or use Scan Now",
                        route = SettingsRoutes.MEDIA_SCAN
                    )
                )
            }

            if (!updatesEnabled) {
                add(
                    SettingsTipData(
                        icon = RhythmIcons.Update,
                        title = context.getString(R.string.cd_app_updates),
                        text = "Automatic update checks are paused",
                        route = SettingsRoutes.UPDATES
                    )
                )
            }

            if (isLocalMode && (hourOfDay >= 21 || hourOfDay <= 4)) {
                add(
                    SettingsTipData(
                        icon = RhythmIcons.AccessTime,
                        title = context.getString(R.string.settings_sleep_timer_search),
                        text = "Late listening — set a timer to fade out playback automatically",
                        route = SettingsRoutes.SLEEP_TIMER
                    )
                )
            }
        }.take(6)
    }

    if (tips.isNotEmpty()) {
        SettingsTipsCarousel(
            tips = tips,
            onTipClick = { tip -> tip.route?.let { onNavigateTo(it) } },
            modifier = modifier
        )
    }
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun SettingsTipsCarousel(
    tips: List<SettingsTipData>,
    onTipClick: (SettingsTipData) -> Unit,
    modifier: Modifier = Modifier
) {
    if (tips.isEmpty()) return

    val pagerState = rememberPagerState { tips.size }
    val palette = InfinityTokens.palette()
    val view = androidx.compose.ui.platform.LocalView.current
    val coroutineScope = rememberCoroutineScope()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth(),
            pageSpacing = 12.dp,
        ) { page ->
            val tip = tips[page]
            val indicatorColor = when (tip.riskLevel) {
                RhythmGuardRiskLevel.LOW -> Color(0xFF4CAF50)
                RhythmGuardRiskLevel.MODERATE -> Color(0xFFFF9800)
                RhythmGuardRiskLevel.HIGH -> Color(0xFFFF5722)
                RhythmGuardRiskLevel.SEVERE -> MaterialTheme.colorScheme.error
                null -> palette.accent
            }
            InfinitySurface(
                variant = InfinitySurfaceVariant.CARD,
                shape = RoundedCornerShape(InfinityTokens.RadiusCard),
                customTint = if (tip.isPrimary) {
                    indicatorColor.copy(alpha = if (palette.isDark) 0.14f else 0.10f)
                } else {
                    palette.fillCard
                },
                borderWidth = 0.5.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        performInfinityHaptic(view, InfinityHapticKind.TICK)
                        onTipClick(tip)
                    },
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(indicatorColor.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = tip.icon,
                                contentDescription = null,
                                tint = indicatorColor,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = tip.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.foreground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = tip.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedForeground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 16.sp,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(
                                    if (palette.isDark) Color.White.copy(alpha = 0.08f)
                                    else Color(0xFF101218).copy(alpha = 0.06f)
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = MaterialSymbolIcon("chevron_right"),
                                contentDescription = null,
                                tint = palette.foreground.copy(alpha = 0.72f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    if (tip.fillProgress != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(
                                    if (palette.isDark) Color.White.copy(alpha = 0.10f)
                                    else Color(0xFF101218).copy(alpha = 0.08f)
                                ),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(tip.fillProgress.coerceIn(0.04f, 1f))
                                    .clip(CircleShape)
                                    .background(indicatorColor),
                            )
                        }
                    }
                }
            }
        }

        if (tips.size > 1) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(tips.size) { index ->
                    val active = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(5.dp)
                            .width(if (active) 18.dp else 5.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) palette.primary else palette.foreground.copy(alpha = 0.22f)
                            )
                            .clickable {
                                coroutineScope.launch { pagerState.animateScrollToPage(index) }
                            },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun RowScope.SettingsTipCard(
    tip: SettingsTipData,
    dist: Float,
    isToTheLeft: Boolean,
    interactionSource: MutableInteractionSource,
    containerColor: Color,
    cornerRadius: Dp,
    modifier: Modifier = Modifier,
    motionSpec: SpringSpec<Float>,
    onClick: () -> Unit
) {
    val isFocused = dist < 0.6f
    val isPrimary = tip.isPrimary
    val contentColor = if (isPrimary) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    val iconColor = if (isPrimary) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.secondary
    }

    // Use health status directly for icon background if available, looks much cleaner than partial filling!
    val indicatorColor = if (tip.riskLevel != null) {
        when (tip.riskLevel) {
            RhythmGuardRiskLevel.LOW -> Color(0xFF4CAF50)
            RhythmGuardRiskLevel.MODERATE -> Color(0xFFFF9800)
            RhythmGuardRiskLevel.HIGH -> Color(0xFFFF5722)
            RhythmGuardRiskLevel.SEVERE -> MaterialTheme.colorScheme.error
        }
    } else null

    Card(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(cornerRadius))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {}
            ),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(cornerRadius)
    ) {
        AnimatedContent(
            targetState = isFocused,
            transitionSpec = {
                val springSpec = spring<IntOffset>(
                    stiffness = motionSpec.stiffness,
                    dampingRatio = motionSpec.dampingRatio
                )

                val slideIn = if (targetState) {
                    slideInHorizontally(animationSpec = springSpec) { if (isToTheLeft) -it else it }
                } else {
                    slideInHorizontally(animationSpec = springSpec) { if (isToTheLeft) it else -it }
                }

                val slideOut = if (targetState) {
                    slideOutHorizontally(animationSpec = springSpec) { if (isToTheLeft) it else -it }
                } else {
                    slideOutHorizontally(animationSpec = springSpec) { if (isToTheLeft) -it else it }
                }

                (fadeIn(animationSpec = spring(stiffness = motionSpec.stiffness, dampingRatio = motionSpec.dampingRatio)) + slideIn +
                    scaleIn(initialScale = 0.92f, animationSpec = spring(stiffness = motionSpec.stiffness, dampingRatio = motionSpec.dampingRatio)))
                    .togetherWith(
                        fadeOut(animationSpec = spring(stiffness = motionSpec.stiffness, dampingRatio = motionSpec.dampingRatio)) + slideOut +
                            scaleOut(targetScale = 0.92f, animationSpec = spring(stiffness = motionSpec.stiffness, dampingRatio = motionSpec.dampingRatio))
                    )
            },
            label = "TipCardContentTransition",
            modifier = Modifier.fillMaxSize()
        ) { focused ->
            if (focused) {
                // Card content layout (icon row, title, description) minus the close button
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = tip.icon,
                            contentDescription = null,
                            tint = indicatorColor ?: iconColor,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = tip.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = tip.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = contentColor.copy(alpha = 0.85f),
                        lineHeight = 18.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.weight(1f))
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isToTheLeft)
                            MaterialSymbolIcon("chevron_left")
                        else
                            MaterialSymbolIcon("chevron_right"),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = contentColor.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}
