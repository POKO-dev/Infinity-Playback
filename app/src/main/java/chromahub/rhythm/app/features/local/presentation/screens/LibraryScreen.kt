/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
package chromahub.rhythm.app.features.local.presentation.screens

import chromahub.rhythm.app.shared.presentation.infinity.ApplyOxytocinDialogWindowBlur

import chromahub.rhythm.app.shared.presentation.components.bottomsheets.RhythmAdaptiveModalSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.SheetAdaptiveType
import chromahub.rhythm.app.shared.presentation.components.common.dragToSelect

import androidx.compose.ui.draw.blur
import chromahub.rhythm.app.shared.presentation.infinity.InfinityIconPill
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurface
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurfaceVariant
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySegmentItem
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySegmentedRail
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySubSegmentedRail
import chromahub.rhythm.app.shared.presentation.infinity.InfinityTokens
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinBlurAnimatedText
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinProgressiveScrollBlurEdge
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinFrostedPopover
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinIcons
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.core.domain.library.LibraryTabPolicy
import chromahub.rhythm.app.core.domain.library.UnifiedLibraryMerger
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.util.ArtistSeparator
import chromahub.rhythm.app.util.NaturalSortComparator
import chromahub.rhythm.app.shared.presentation.viewmodel.rememberMusicViewModel

import kotlin.math.abs

import android.widget.Toast
import android.os.Environment
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import java.io.File
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import chromahub.rhythm.app.network.AppleMusicCanvasProvider
import chromahub.rhythm.app.network.CanvasArtwork
import chromahub.rhythm.app.infrastructure.provider.RhythmAlbumArtProvider
import chromahub.rhythm.app.shared.presentation.infinity.InfinityMotion
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinCatEmptyBadge
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinCatMood
import chromahub.rhythm.app.shared.presentation.infinity.infinityPress
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.interaction.collectIsPressedAsState
import coil.size.Precision
import coil.size.Size
import android.app.Activity
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import kotlin.collections.sortedBy
import kotlin.collections.mutableListOf
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.runtime.collectAsState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.dp
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import chromahub.rhythm.app.shared.presentation.components.Material3SettingsGroup
import chromahub.rhythm.app.shared.presentation.components.Material3SettingsItem
import chromahub.rhythm.app.shared.presentation.components.common.RhythmSortMenuContent
import chromahub.rhythm.app.shared.presentation.components.common.RhythmSortMenuElevation
import chromahub.rhythm.app.shared.presentation.components.common.RhythmSortMenuShape
import chromahub.rhythm.app.shared.presentation.components.common.RhythmSongMenuContent
import chromahub.rhythm.app.shared.presentation.components.common.RhythmSortOption
import chromahub.rhythm.app.shared.presentation.components.common.RhythmSortOptionList
import chromahub.rhythm.app.shared.presentation.components.common.HeaderAction
import chromahub.rhythm.app.shared.presentation.components.common.HeaderActionGroup
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveScrollBar
import chromahub.rhythm.app.shared.presentation.components.common.songFastScrollLabel
import chromahub.rhythm.app.shared.presentation.components.common.albumFastScrollLabel
import chromahub.rhythm.app.shared.presentation.components.common.artistFastScrollLabel
import chromahub.rhythm.app.shared.presentation.components.common.playlistFastScrollLabel
import chromahub.rhythm.app.shared.presentation.components.common.horizontalEdgeBlend
import android.net.Uri
import android.util.Log
import chromahub.rhythm.app.util.PlaylistImportExportUtils
import chromahub.rhythm.app.util.AppRestarter
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults.animateIcon
import chromahub.rhythm.app.ui.UiConstants
import chromahub.rhythm.app.ui.theme.ActiveItemShape
import chromahub.rhythm.app.ui.theme.MusicDimensions
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import chromahub.rhythm.app.ui.LocalMiniPlayerPadding
import androidx.compose.material3.SheetState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.derivedStateOf
import chromahub.rhythm.app.util.rememberOffMain
import chromahub.rhythm.app.util.sortedByLowercase
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import chromahub.rhythm.app.R
import chromahub.rhythm.app.features.streaming.domain.model.OfflineSummary
import chromahub.rhythm.app.shared.presentation.components.common.OfflineStatusChip
import chromahub.rhythm.app.shared.data.model.Album
import chromahub.rhythm.app.shared.data.model.Artist
import chromahub.rhythm.app.shared.data.model.Playlist
import chromahub.rhythm.app.shared.data.model.Song
import chromahub.rhythm.app.shared.data.model.findAlbumForSong
import chromahub.rhythm.app.core.domain.library.LibraryGridScale
import chromahub.rhythm.app.shared.data.model.AlbumViewType
import chromahub.rhythm.app.shared.data.model.ArtistViewType
import chromahub.rhythm.app.shared.data.model.PlaylistViewType
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.shared.data.model.SongSwipeAction
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.LocalSongShareHandler
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.SongShareRequest
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.shareSongAudioFile
import chromahub.rhythm.app.shared.presentation.components.common.icon
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.AddToPlaylistBottomSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.SongOverflowBottomSheet
import chromahub.rhythm.app.shared.presentation.components.dialogs.CreatePlaylistDialog
import chromahub.rhythm.app.shared.presentation.components.player.MiniPlayer
import chromahub.rhythm.app.shared.presentation.components.common.M3PlaceholderType
import chromahub.rhythm.app.shared.presentation.components.common.M3CircularLoader
import chromahub.rhythm.app.shared.presentation.components.common.rememberExpressiveShapeFor
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveShapeTarget
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveFilledButton
import chromahub.rhythm.app.shared.presentation.theme.ExpressiveMaterialShape
import chromahub.rhythm.app.shared.presentation.theme.rememberExpressiveShape
import chromahub.rhythm.app.shared.presentation.components.dialogs.BulkPlaylistExportDialog
import chromahub.rhythm.app.shared.presentation.components.dialogs.PlaylistImportDialog
import chromahub.rhythm.app.shared.presentation.components.dialogs.PlaylistOperationProgressDialog
import chromahub.rhythm.app.shared.presentation.components.dialogs.PlaylistOperationResultDialog
import chromahub.rhythm.app.shared.presentation.components.dialogs.AppRestartDialog
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.SongInfoBottomSheet

import chromahub.rhythm.app.features.local.presentation.components.settings.LibraryTabOrderBottomSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.BatchEditTagsSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.MultiSelectionBottomSheet
import chromahub.rhythm.app.util.ImageUtils
import chromahub.rhythm.app.util.M3ImageUtils
import chromahub.rhythm.app.util.HapticUtils
import chromahub.rhythm.app.util.HapticType
import chromahub.rhythm.app.features.local.presentation.viewmodel.MusicViewModel
import chromahub.rhythm.app.shared.data.model.ScanPhase
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import androidx.compose.material3.ListItemDefaults
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.zIndex
import chromahub.rhythm.app.shared.presentation.components.player.PlayingEqIcon
import chromahub.rhythm.app.shared.presentation.components.common.ContentLoadingIndicator
import chromahub.rhythm.app.shared.presentation.components.common.DataProcessingLoader
import chromahub.rhythm.app.shared.presentation.components.common.AlphabetBar
import chromahub.rhythm.app.shared.presentation.components.common.ScrollToTopButton
import chromahub.rhythm.app.shared.presentation.components.common.TabAnimation
import chromahub.rhythm.app.util.AudioFormatDetector
import chromahub.rhythm.app.util.AudioQualityDetector
import chromahub.rhythm.app.shared.presentation.components.common.ActionProgressLoader
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveButtonGroup
import chromahub.rhythm.app.shared.presentation.components.common.ButtonGroupStyle
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveElevation
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveGroupButton
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveFilledIconButton
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveShapes
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import chromahub.rhythm.app.util.windowScreenWidthDp
import chromahub.rhythm.app.util.windowScreenHeightDp

private fun LazyListState.shouldShowScrollbar(): Boolean {
    val layoutInfo = this.layoutInfo
    val visibleItems = layoutInfo.visibleItemsInfo
    if (visibleItems.isEmpty()) return false
    val totalItems = layoutInfo.totalItemsCount
    if (visibleItems.size < totalItems) return true
    val lastItem = visibleItems.last()
    val lastItemBottom = lastItem.offset + lastItem.size
    return lastItemBottom > layoutInfo.viewportEndOffset - 80
}

private fun LazyGridState.shouldShowScrollbar(): Boolean {
    val layoutInfo = this.layoutInfo
    val visibleItems = layoutInfo.visibleItemsInfo
    if (visibleItems.isEmpty()) return false
    val totalItems = layoutInfo.totalItemsCount
    if (visibleItems.size < totalItems) return true
    val lastItem = visibleItems.last()
    val lastItemBottom = lastItem.offset.y + lastItem.size.height
    return lastItemBottom > layoutInfo.viewportEndOffset - 120
}

enum class LibraryTab { SONGS, LIKED, PLAYLISTS, ALBUMS, ARTISTS, ALBUM_ARTISTS, DATES, EXPLORER }

enum class LibraryPlaylistSortOrder {
    NAME_ASC,
    NAME_DESC,
    DATE_CREATED_ASC,
    DATE_CREATED_DESC,
    SONG_COUNT_ASC,
    SONG_COUNT_DESC
}

/**
 * Main library surface with tabbed browsing, playback actions, and library management controls.
 */
@Composable
fun LibraryScreen(
    songs: List<Song>,
    albums: List<Album>,
    playlists: List<Playlist>,
    artists: List<Artist>,
    currentSong: Song?,
    isPlaying: Boolean,
    onSongClick: (Song) -> Unit,
    onPlayPause: () -> Unit,
    onPlayerClick: () -> Unit,
    onPlaylistClick: (Playlist) -> Unit,
    onAddPlaylist: () -> Unit,
    onAlbumClick: (Album) -> Unit,
    onArtistClick: (Artist) -> Unit,
    onAlbumShufflePlay: (Album) -> Unit = { _ -> },
    onPlayQueue: (List<Song>) -> Unit = { _ -> },
    onPlayQueueFromIndex: (List<Song>, Int) -> Unit = { _, _ -> },
    onShuffleQueue: (List<Song>) -> Unit = { _ -> },
    onAlbumBottomSheetClick: (Album) -> Unit = { _ -> },
    onSort: () -> Unit = {},
    onRefreshClick: () -> Unit,
    onAddSongToPlaylist: (Song, String) -> Unit = { _, _ -> },
    onCreatePlaylist: (String) -> Unit = { _ -> },
    sortOrder: MusicViewModel.SortOrder = MusicViewModel.SortOrder.TITLE_ASC,
    onSkipNext: () -> Unit = {},
    onAddToQueue: (Song) -> Unit,
    initialTab: LibraryTab = LibraryTab.SONGS,
    musicViewModel: MusicViewModel,
    onExportAllPlaylists: ((PlaylistImportExportUtils.PlaylistExportFormat, Boolean, Uri?, (Result<String>) -> Unit) -> Unit)? = null,
    onImportPlaylist: ((Uri, (Result<String>) -> Unit, (() -> Unit)?) -> Unit)? = null,
    onRestartApp: (() -> Unit)? = null,
    onNavigateToArtist: (Artist) -> Unit = {},
    isStreamingMode: Boolean = false,
    streamingServiceName: String = "",
    streamingServiceConnected: Boolean = true,
    streamingIsLoading: Boolean = false,
    streamingError: String? = null,
    onConfigureService: (String) -> Unit = {},
    onStreamingPlayNext: ((Song) -> Unit)? = null,
    onStreamingAddToQueue: ((Song) -> Unit)? = null,
    onStreamingToggleFavorite: ((Song) -> Unit)? = null,
    onStreamingSetFavorite: ((Song, Boolean) -> Unit)? = null,
    streamingFavoriteSongIds: Set<String> = emptySet(),
    streamingDownloadedSongIds: Set<String> = emptySet(),
    streamingDownloadingSongIds: Set<String> = emptySet(),
    onStreamingToggleDownload: ((Song) -> Unit)? = null,
    unifiedLibraryEnabled: Boolean = false,
    streamingSongIds: Set<String> = emptySet(),
    locateTrigger: Int = 0,
    onSettingsClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val appSettings = remember { AppSettings.getInstance(context) }
    val tabOrder by appSettings.libraryTabOrder.collectAsState()
    val hiddenTabs by appSettings.hiddenLibraryTabs.collectAsState()
    val showLibraryBottomBarAlways by appSettings.showLibraryBottomBarAlways.collectAsState()
    val showLibraryFilterChips by appSettings.showLibraryFilterChips.collectAsState()
    val libraryHideHeaderTitle by appSettings.libraryHideHeaderTitle.collectAsState()
    val libraryHideHeaderCount by appSettings.libraryHideHeaderCount.collectAsState()
    val libraryHideHeaderPlaytime by appSettings.libraryHideHeaderPlaytime.collectAsState()
    val libraryHideHeaderAll by appSettings.libraryHideHeaderAll.collectAsState()
    val libraryImmersiveArtworkEnabled by appSettings.libraryImmersiveArtworkEnabled.collectAsState()
    val librarySmartBlurShift by appSettings.librarySmartBlurShift.collectAsState()
    val progressiveScrollBlurEnabled by appSettings.progressiveScrollBlur.collectAsState()
    val manualLibraryScanOnly by appSettings.manualLibraryScanOnly.collectAsState()
    val explorerSortOrderString by appSettings.explorerSortOrder.collectAsState()
    val explorerSortOrder = remember(explorerSortOrderString) {
        ExplorerSortOrder.fromStorage(explorerSortOrderString)
    }
    val gestureLibrarySwipeTabs by appSettings.gestureLibrarySwipeTabs.collectAsState()

    val visibleTabIds = remember(tabOrder, hiddenTabs, isStreamingMode, unifiedLibraryEnabled) {
        LibraryTabPolicy.resolveVisibleTabIds(
            tabOrder = tabOrder,
            hiddenTabs = hiddenTabs,
            isStreamingMode = isStreamingMode,
            unifiedLibraryEnabled = unifiedLibraryEnabled
        )
    }

    val tabs = remember(visibleTabIds, context) {
        visibleTabIds.map { tabId ->
            when (tabId) {
                "SONGS" -> context.getString(R.string.settings_tab_songs)
                "LIKED" -> context.getString(R.string.settings_tab_liked)
                "PLAYLISTS" -> context.getString(R.string.settings_tab_playlists)
                "ALBUMS" -> context.getString(R.string.settings_tab_albums)
                "ARTISTS" -> context.getString(R.string.settings_tab_artists)
                "ALBUM_ARTISTS" -> context.getString(R.string.settings_tab_album_artists)
                "DATES" -> context.getString(R.string.settings_tab_dates)
                "EXPLORER" -> context.getString(R.string.settings_tab_explorer)
                else -> tabId
            }
        }
    }

    val initialTabIndex = remember(visibleTabIds, initialTab) {
        visibleTabIds.indexOf(initialTab.name).takeIf { it >= 0 } ?: 0
    }

    var selectedTabIndex by rememberSaveable { mutableIntStateOf(initialTabIndex) }
    var expandedHeaderHeight by remember { mutableIntStateOf(0) }
    val pagerState = rememberPagerState(initialPage = selectedTabIndex) { tabs.size }
    val tabRowState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    var previousVisibleTabIds by remember { mutableStateOf(visibleTabIds) }

    LaunchedEffect(visibleTabIds) {
        if (previousVisibleTabIds != visibleTabIds) {
            val nextIndex = LibraryTabPolicy.resolveActiveTabIndexAfterChange(
                previousVisibleTabIds = previousVisibleTabIds,
                newVisibleTabIds = visibleTabIds,
                currentIndex = selectedTabIndex
            )
            selectedTabIndex = nextIndex
            pagerState.scrollToPage(nextIndex)
            tabRowState.animateScrollToItem(nextIndex)
            previousVisibleTabIds = visibleTabIds
        } else if (selectedTabIndex >= tabs.size && tabs.isNotEmpty()) {
            selectedTabIndex = 0
            pagerState.scrollToPage(0)
        }
    }
    

    
    LaunchedEffect(selectedTabIndex) {
        tabRowState.animateScrollToItem(selectedTabIndex)
    }
    var lastAppliedInitialTab by remember { mutableStateOf(initialTab) }
    LaunchedEffect(initialTab, visibleTabIds) {
        if (initialTab != lastAppliedInitialTab) {
            lastAppliedInitialTab = initialTab
            val targetIdx = visibleTabIds.indexOf(initialTab.name).takeIf { it >= 0 } ?: return@LaunchedEffect
            if (targetIdx != selectedTabIndex) {
                selectedTabIndex = targetIdx
                pagerState.scrollToPage(targetIdx)
            }
        }
    }
    
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var showAddToPlaylistSheet by remember { mutableStateOf(false) }

    var showSongInfoSheet by remember { mutableStateOf(false) }
    var showSongInfoInEditMode by remember { mutableStateOf(false) }
    var showBulkExportDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showOperationProgress by remember { mutableStateOf(false) }
    var operationInProgress by remember { mutableStateOf("") }
    var operationResult by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    
    val pendingWriteRequest by musicViewModel.pendingWriteRequest.collectAsState()
    
    var pendingMetadataEditCompleteCallback by remember { mutableStateOf<((Boolean) -> Unit)?>(null) }

    val writePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            if (musicViewModel.pendingBatchWriteRequest.value != null) {
                musicViewModel.completeBatchMetadataWriteAfterPermission(
                    onSuccess = {
                        Toast.makeText(context, R.string.localnavigation_metadata_saved_successfully, Toast.LENGTH_SHORT).show()
                    },
                    onError = { errorMessage ->
                        Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
                    }
                )
            } else {
                musicViewModel.completeMetadataWriteAfterPermission(
                    onSuccess = {
                        Toast.makeText(context, R.string.localnavigation_metadata_saved_successfully, Toast.LENGTH_SHORT).show()
                        pendingMetadataEditCompleteCallback?.invoke(true)
                        pendingMetadataEditCompleteCallback = null
                    },
                    onError = { errorMessage ->
                        Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
                        pendingMetadataEditCompleteCallback?.invoke(false)
                        pendingMetadataEditCompleteCallback = null
                    }
                )
            }
        } else {
            if (musicViewModel.pendingBatchWriteRequest.value != null) {
                musicViewModel.cancelPendingBatchMetadataWrite()
            } else {
                musicViewModel.cancelPendingMetadataWrite()
                pendingMetadataEditCompleteCallback?.invoke(false)
                pendingMetadataEditCompleteCallback = null
            }
            Toast.makeText(context, R.string.localnavigation_permission_denied_changes_saved, Toast.LENGTH_LONG).show()
        }
    }
    
    var operationProgressText by remember { mutableStateOf("") }
    var operationError by remember { mutableStateOf<String?>(null) }
    var showExportResultDialog by remember { mutableStateOf(false) }
    var exportResultsData by remember { mutableStateOf<List<Pair<String, Boolean>>?>(null) }
    var showImportResultDialog by remember { mutableStateOf(false) }
    var importResult by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var showErrorDialog by remember { mutableStateOf(false) }
    var showRestartDialog by remember { mutableStateOf(false) }
    
    var explorerReloadTrigger by remember { mutableIntStateOf(0) }
    var explorerPath by rememberSaveable { mutableStateOf<String?>(null) }
    var explorerFolderSongs by remember { mutableStateOf<List<Song>>(emptyList()) }
    var selectedSong by remember { mutableStateOf<Song?>(null) }
    var songsToAddToPlaylist by remember { mutableStateOf<List<Song>>(emptyList()) }
    val addToPlaylistSheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))
    
    val multiSelectionState = remember { chromahub.rhythm.app.features.local.presentation.viewmodel.MultiSelectionStateHolder() }
    val selectedSongs by multiSelectionState.selectedSongs.collectAsState()
    val isSelectionMode by multiSelectionState.isSelectionMode.collectAsState()
    val selectedSongIds by multiSelectionState.selectedSongIds.collectAsState()
    var showMultiSelectionSheet by remember { mutableStateOf(false) }
    var showBatchEditSheet by remember { mutableStateOf(false) }
    
    val onSongLongPress: (Song) -> Unit = remember(multiSelectionState) {
        { song -> multiSelectionState.toggleSelection(song) }
    }
    
    val onSongSelectionToggle: (Song) -> Unit = remember(multiSelectionState) {
        { song -> multiSelectionState.toggleSelection(song) }
    }
    
    val localFavoriteSongs by musicViewModel.favoriteSongs.collectAsState()
    val favoriteSongs = remember(isStreamingMode, unifiedLibraryEnabled, streamingFavoriteSongIds, localFavoriteSongs) {
        when {
            isStreamingMode -> streamingFavoriteSongIds
            unifiedLibraryEnabled -> localFavoriteSongs + streamingFavoriteSongIds
            else -> localFavoriteSongs
        }
    }
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    // The Favorites filter chip was replaced by the dedicated Liked tab; reset stale saved state.
    LaunchedEffect(Unit) {
        if (selectedCategory == "❤️ Favorites") selectedCategory = "All"
    }
    LaunchedEffect(showLibraryFilterChips) {
        if (!showLibraryFilterChips && selectedCategory != "All") {
            selectedCategory = "All"
        }
    }
    val breadcrumbScrollState = rememberLazyListState()

    val preparedSongs by rememberOffMain(emptyList<Song>(), songs, sortOrder) {
        val sortedSongs = when (sortOrder) {
            MusicViewModel.SortOrder.TITLE_ASC -> songs.sortedByLowercase { it.title }
            MusicViewModel.SortOrder.TITLE_DESC -> songs.sortedByLowercase(descending = true) { it.title }
            MusicViewModel.SortOrder.ARTIST_ASC -> songs.sortedByLowercase { it.artist }
            MusicViewModel.SortOrder.ARTIST_DESC -> songs.sortedByLowercase(descending = true) { it.artist }
            MusicViewModel.SortOrder.ARTIST_YEAR_ASC -> chromahub.rhythm.app.core.domain.library.AlbumSortPolicy.sortSongsByArtistThenYear(songs, ascending = true)
            MusicViewModel.SortOrder.ARTIST_YEAR_DESC -> chromahub.rhythm.app.core.domain.library.AlbumSortPolicy.sortSongsByArtistThenYear(songs, ascending = false)
            MusicViewModel.SortOrder.ALBUM_ASC -> songs.sortedByLowercase { it.album }
            MusicViewModel.SortOrder.ALBUM_DESC -> songs.sortedByLowercase(descending = true) { it.album }
            MusicViewModel.SortOrder.YEAR_ASC -> songs.sortedBy { it.year }
            MusicViewModel.SortOrder.YEAR_DESC -> songs.sortedByDescending { it.year }
            MusicViewModel.SortOrder.DATE_ADDED_ASC -> songs.sortedBy { it.dateAdded }
            MusicViewModel.SortOrder.DATE_ADDED_DESC -> songs.sortedByDescending { it.dateAdded }
            MusicViewModel.SortOrder.DATE_MODIFIED_ASC -> songs.sortedBy { it.dateModified }
            MusicViewModel.SortOrder.DATE_MODIFIED_DESC -> songs.sortedByDescending { it.dateModified }
        }
        sortedSongs.distinctBy { "${it.id}_${it.uri}" }
    }

    val categories by rememberOffMain(listOf("All"), preparedSongs, streamingDownloadedSongIds, isStreamingMode, unifiedLibraryEnabled) {
        calculateSongCategories(
            preparedSongs,
            hasDownloadedSongs = streamingDownloadedSongIds.isNotEmpty() || ((isStreamingMode || unifiedLibraryEnabled) && preparedSongs.any { it.id in streamingDownloadedSongIds })
        )
    }

    val effectiveCategory = if (showLibraryFilterChips) selectedCategory else "All"
    val filteredSongs by rememberOffMain(emptyList<Song>(), preparedSongs, effectiveCategory, streamingDownloadedSongIds) {
        filterSongsByCategory(preparedSongs, effectiveCategory, streamingDownloadedSongIds)
    }

    val likedSongs by rememberOffMain(emptyList<Song>(), preparedSongs, favoriteSongs) {
        preparedSongs.filter { it.id in favoriteSongs }
    }

    val sortedAlbums by rememberOffMain(emptyList<Album>(), albums, sortOrder) {
        when (sortOrder) {
            MusicViewModel.SortOrder.TITLE_ASC -> albums.sortedBy { it.title.lowercase() }
            MusicViewModel.SortOrder.TITLE_DESC -> albums.sortedByDescending { it.title.lowercase() }
            MusicViewModel.SortOrder.ARTIST_ASC,
            MusicViewModel.SortOrder.ARTIST_YEAR_ASC -> chromahub.rhythm.app.core.domain.library.AlbumSortPolicy.sortAlbumsByArtistThenYear(albums, ascending = true)
            MusicViewModel.SortOrder.ARTIST_DESC,
            MusicViewModel.SortOrder.ARTIST_YEAR_DESC -> chromahub.rhythm.app.core.domain.library.AlbumSortPolicy.sortAlbumsByArtistThenYear(albums, ascending = false)
            MusicViewModel.SortOrder.ALBUM_ASC -> albums.sortedBy { it.title.lowercase() }
            MusicViewModel.SortOrder.ALBUM_DESC -> albums.sortedByDescending { it.title.lowercase() }
            MusicViewModel.SortOrder.YEAR_ASC -> albums.sortedBy { it.year }
            MusicViewModel.SortOrder.YEAR_DESC -> albums.sortedByDescending { it.year }
            MusicViewModel.SortOrder.DATE_ADDED_ASC -> albums.sortedBy { it.songs.minOfOrNull { s -> s.dateAdded } ?: 0L }
            MusicViewModel.SortOrder.DATE_ADDED_DESC -> albums.sortedByDescending { it.songs.minOfOrNull { s -> s.dateAdded } ?: 0L }
            MusicViewModel.SortOrder.DATE_MODIFIED_ASC -> albums.sortedBy { it.dateModified }
            MusicViewModel.SortOrder.DATE_MODIFIED_DESC -> albums.sortedByDescending { it.dateModified }
        }
    }

    var artistSortOption by rememberSaveable { mutableStateOf(ArtistSortOption.NAME_ASC) }
    val sortedArtists by rememberOffMain(emptyList<Artist>(), artists, artistSortOption) {
        val baseList = artists.distinctBy { it.id }
        when (artistSortOption) {
            ArtistSortOption.NAME_ASC -> baseList.sortedBy { it.name.lowercase() }
            ArtistSortOption.NAME_DESC -> baseList.sortedByDescending { it.name.lowercase() }
            ArtistSortOption.TRACK_COUNT_DESC -> baseList.sortedByDescending { it.numberOfTracks }
            ArtistSortOption.ALBUM_COUNT_DESC -> baseList.sortedByDescending { it.numberOfAlbums }
        }
    }

    val artistSeparatorEnabled by appSettings.artistSeparatorEnabled.collectAsState()
    val artistSeparatorDelimiters by appSettings.artistSeparatorDelimiters.collectAsState()
    val albumArtists by rememberOffMain(emptyList<Artist>(), preparedSongs, artists, artistSeparatorEnabled, artistSeparatorDelimiters) {
        val delimitersStr = if (artistSeparatorEnabled) artistSeparatorDelimiters else ""
        val artistSongsMap = java.util.HashMap<String, MutableList<Song>>()
        val artistAlbumsMap = java.util.HashMap<String, java.util.HashSet<String>>()
        val artistNameMap = java.util.HashMap<String, String>()
        for (song in preparedSongs) {
            val albumArtistName = song.albumArtist?.trim().orEmpty()
            val artistField = if (albumArtistName.isNotBlank() && !albumArtistName.equals("<unknown>", ignoreCase = true)) albumArtistName else song.artist
            val names = ArtistSeparator.splitArtistNames(artistField, delimitersStr, artistSeparatorEnabled)
            for (name in names) {
                if (name.equals("<unknown>", ignoreCase = true)) continue
                val key = name.lowercase()
                artistSongsMap.getOrPut(key) { mutableListOf() }.add(song)
                artistAlbumsMap.getOrPut(key) { java.util.HashSet() }.add(song.album.trim().lowercase())
                if (!artistNameMap.containsKey(key)) {
                    artistNameMap[key] = name
                }
            }
        }
        val artistByName = artists.associateBy { it.name.lowercase() }
        artistSongsMap.map { (key, songsOfArtist) ->
            val existing = artistByName[key]
            Artist(
                id = existing?.id ?: "albumartist:$key",
                name = artistNameMap[key] ?: songsOfArtist.first().artist,
                artworkUri = existing?.artworkUri,
                songs = songsOfArtist,
                numberOfTracks = songsOfArtist.size,
                numberOfAlbums = artistAlbumsMap[key]?.size ?: 0
            )
        }
    }
    val sortedAlbumArtists by rememberOffMain(emptyList<Artist>(), albumArtists, artistSortOption) {
        val baseList = albumArtists.distinctBy { it.id }
        when (artistSortOption) {
            ArtistSortOption.NAME_ASC -> baseList.sortedBy { it.name.lowercase() }
            ArtistSortOption.NAME_DESC -> baseList.sortedByDescending { it.name.lowercase() }
            ArtistSortOption.TRACK_COUNT_DESC -> baseList.sortedByDescending { it.numberOfTracks }
            ArtistSortOption.ALBUM_COUNT_DESC -> baseList.sortedByDescending { it.numberOfAlbums }
        }
    }
    
    var showPlaylistFabMenu by remember { mutableStateOf(false) }

    BackHandler(showPlaylistFabMenu) {
        showPlaylistFabMenu = false
    }

    val onCreatePlaylistFromFab: () -> Unit = {
        showCreatePlaylistDialog = true
    }

    val onImportPlaylistFromFab: (() -> Unit)? = if (onImportPlaylist != null) {
        {
            showImportDialog = true
        }
    } else null

    val onExportPlaylistsFromFab: (() -> Unit)? = if (onExportAllPlaylists != null) {
        {
            showBulkExportDialog = true
        }
    } else null

    LaunchedEffect(selectedTabIndex) {
        if (selectedTabIndex != pagerState.currentPage) {
            pagerState.animateScrollToPage(selectedTabIndex)
        }
    }
    


    LaunchedEffect(pagerState.currentPage, pagerState.isScrollInProgress) {
        if (!pagerState.isScrollInProgress && selectedTabIndex != pagerState.currentPage) {
            selectedTabIndex = pagerState.currentPage
            tabRowState.animateScrollToItem(pagerState.currentPage)
        }
    }

    if (showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            onDismiss = { 
                showCreatePlaylistDialog = false
                songsToAddToPlaylist = emptyList()
            },
            onConfirm = { name ->
                if (songsToAddToPlaylist.isEmpty()) {
                    onCreatePlaylist(name)
                } else {
                    musicViewModel.createPlaylist(name, songsToAddToPlaylist)
                    songsToAddToPlaylist = emptyList()
                }
                showCreatePlaylistDialog = false
            }
        )
    }
    
    val currentSelectedSong = selectedSong
    if (showSongInfoSheet && currentSelectedSong != null) {
        val displaySong = songs.find { it.id == currentSelectedSong.id } ?: currentSelectedSong
        val displaySongIsStreaming = isStreamingMode || (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingSong(displaySong, streamingSongIds))

        SongInfoBottomSheet(
            song = displaySong,
            onDismiss = {
                showSongInfoSheet = false
                showSongInfoInEditMode = false
            },
            appSettings = appSettings,
            isStreamingMode = displaySongIsStreaming,
            startInEditMode = showSongInfoInEditMode,
            isDownloaded = streamingDownloadedSongIds.contains(displaySong.id),
            isDownloading = streamingDownloadingSongIds.contains(displaySong.id),
            onToggleDownload = if (displaySongIsStreaming) ({
                onStreamingToggleDownload?.invoke(displaySong)
            }) else null,
            onEditSong = { title, artist, album, genre, year, trackNumber, artworkUri, removeArtwork, albumArtist, composer, discNumber, onComplete ->
                pendingMetadataEditCompleteCallback = onComplete
                musicViewModel.saveMetadataChanges(
                    song = displaySong,
                    title = title,
                    artist = artist,
                    album = album,
                    genre = genre,
                    year = year,
                    trackNumber = trackNumber,
                    artworkUri = artworkUri,
                    removeArtwork = removeArtwork,
                    albumArtist = albumArtist,
                    composer = composer,
                    discNumber = discNumber,
                    onSuccess = { fileWriteSucceeded ->
                        if (fileWriteSucceeded) {
                            Toast.makeText(context, R.string.localnavigation_metadata_saved_successfully_to, Toast.LENGTH_SHORT).show()
                        }
                        pendingMetadataEditCompleteCallback?.invoke(true)
                        pendingMetadataEditCompleteCallback = null
                    },
                    onError = { errorMessage ->
                        Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
                        pendingMetadataEditCompleteCallback?.invoke(false)
                        pendingMetadataEditCompleteCallback = null
                    },
                    onPermissionRequired = { pendingRequest ->
                        try {
                            val intentSenderRequest = androidx.activity.result.IntentSenderRequest.Builder(
                                pendingRequest.intentSender
                            ).build()
                            writePermissionLauncher.launch(intentSenderRequest)
                        } catch (e: Exception) {
                            Toast.makeText(
                                context,
                                "Failed to request permission: ${e.message}",
                                Toast.LENGTH_LONG
                            ).show()
                            musicViewModel.cancelPendingMetadataWrite()
                            pendingMetadataEditCompleteCallback?.invoke(false)
                            pendingMetadataEditCompleteCallback = null
                        }
                    }
                )
            }
        )
    }
    
    if (showAddToPlaylistSheet && songsToAddToPlaylist.isNotEmpty()) {
        AddToPlaylistBottomSheet(
            song = songsToAddToPlaylist.first(),
            playlists = playlists,
            onDismissRequest = { 
                showAddToPlaylistSheet = false
                songsToAddToPlaylist = emptyList()
            },
            onAddToPlaylist = { playlist ->
                if (songsToAddToPlaylist.size == 1) {
                    onAddSongToPlaylist(songsToAddToPlaylist.first(), playlist.id)
                } else {
                    val (successCount, playlistName) = musicViewModel.addSongsToPlaylist(songsToAddToPlaylist, playlist.id)
                    Toast.makeText(
                        context,
                        "Added $successCount songs to $playlistName",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                scope.launch {
                    addToPlaylistSheetState.hide()
                }.invokeOnCompletion {
                    if (!addToPlaylistSheetState.isVisible) {
                        showAddToPlaylistSheet = false
                        songsToAddToPlaylist = emptyList()
                    }
                }
            },
            onCreateNewPlaylist = {
                scope.launch {
                    addToPlaylistSheetState.hide()
                }.invokeOnCompletion {
                    if (!addToPlaylistSheetState.isVisible) {
                        showAddToPlaylistSheet = false
                        showCreatePlaylistDialog = true
                    }
                }
            },
            sheetState = addToPlaylistSheetState
        )
    }

    
    
    val isLibraryRefreshing by musicViewModel.isLibraryRefreshing.collectAsState()
    val pullToRefreshState = rememberPullToRefreshState()
    var isRefreshing by remember { mutableStateOf(false) }

    val songsListState = rememberLazyListState()
    val likedSongsListState = rememberLazyListState()
    val datesListState = rememberLazyListState()
    val playlistsListState = rememberLazyListState()
    val playlistsGridState = rememberLazyGridState()
    val albumsListState = rememberLazyListState()
    val albumsGridState = rememberLazyGridState()
    val artistsListState = rememberLazyListState()
    val artistsGridState = rememberLazyGridState()
    val albumArtistsListState = rememberLazyListState()
    val albumArtistsGridState = rememberLazyGridState()
    val explorerListState = rememberLazyListState()

    val playlistViewType by appSettings.playlistViewType.collectAsState()
    val albumViewType by appSettings.albumViewType.collectAsState()
    val artistViewType by appSettings.artistViewType.collectAsState()
    val playlistGridColumns by appSettings.playlistGridColumns.collectAsState()
    val albumGridColumns by appSettings.albumGridColumns.collectAsState()
    val artistGridColumns by appSettings.artistGridColumns.collectAsState()



    val isListAtTop by remember(
        selectedTabIndex, pagerState.currentPage, visibleTabIds, playlistViewType, albumViewType, artistViewType
    ) {
        derivedStateOf {
            val activeTab = visibleTabIds.getOrNull(pagerState.currentPage) ?: visibleTabIds.getOrNull(selectedTabIndex)
            when (activeTab) {
                "SONGS" -> songsListState.firstVisibleItemIndex == 0 && songsListState.firstVisibleItemScrollOffset == 0
                "LIKED" -> likedSongsListState.firstVisibleItemIndex == 0 && likedSongsListState.firstVisibleItemScrollOffset == 0
                "DATES" -> datesListState.firstVisibleItemIndex == 0 && datesListState.firstVisibleItemScrollOffset == 0
                "PLAYLISTS" -> {
                    if (playlistViewType == PlaylistViewType.GRID) {
                        playlistsGridState.firstVisibleItemIndex == 0 && playlistsGridState.firstVisibleItemScrollOffset == 0
                    } else {
                        playlistsListState.firstVisibleItemIndex == 0 && playlistsListState.firstVisibleItemScrollOffset == 0
                    }
                }
                "ALBUMS" -> {
                    if (albumViewType == AlbumViewType.GRID) {
                        albumsGridState.firstVisibleItemIndex == 0 && albumsGridState.firstVisibleItemScrollOffset == 0
                    } else {
                        albumsListState.firstVisibleItemIndex == 0 && albumsListState.firstVisibleItemScrollOffset == 0
                    }
                }
                "ARTISTS" -> {
                    if (artistViewType == ArtistViewType.GRID) {
                        artistsGridState.firstVisibleItemIndex == 0 && artistsGridState.firstVisibleItemScrollOffset == 0
                    } else {
                        artistsListState.firstVisibleItemIndex == 0 && artistsListState.firstVisibleItemScrollOffset == 0
                    }
                }
                "ALBUM_ARTISTS" -> {
                    if (artistViewType == ArtistViewType.GRID) {
                        albumArtistsGridState.firstVisibleItemIndex == 0 && albumArtistsGridState.firstVisibleItemScrollOffset == 0
                    } else {
                        albumArtistsListState.firstVisibleItemIndex == 0 && albumArtistsListState.firstVisibleItemScrollOffset == 0
                    }
                }
                "EXPLORER" -> explorerListState.firstVisibleItemIndex == 0 && explorerListState.firstVisibleItemScrollOffset == 0
                else -> true
            }
        }
    }
    val isTabletLayout = windowScreenWidthDp() >= 600
    val baseLibraryBottomPadding = LocalMiniPlayerPadding.current.calculateBottomPadding()
    val fabBottomPadding = if (isTabletLayout) {
        (baseLibraryBottomPadding + 12.dp).coerceAtLeast(12.dp)
    } else {
        (baseLibraryBottomPadding - 4.dp).coerceAtLeast(0.dp)
    }
    val libraryBottomOverlayPadding = baseLibraryBottomPadding
    val adjustedSongsBottomPadding = baseLibraryBottomPadding

    
    LaunchedEffect(isLibraryRefreshing) {
        isRefreshing = isLibraryRefreshing
    }
    
    BackHandler(enabled = isSelectionMode) {
        multiSelectionState.clearSelection()
    }
    
    if (showMultiSelectionSheet && selectedSongs.isNotEmpty()) {
        MultiSelectionBottomSheet(
            selectedSongs = selectedSongs,
            favoriteSongIds = favoriteSongs.toSet(),
            onDismiss = {
                showMultiSelectionSheet = false
                multiSelectionState.clearSelection()
            },
            onPlayAll = {
                onPlayQueue(selectedSongs)
                multiSelectionState.clearSelection()
            },
            onAddToQueue = {
                selectedSongs.forEach { song ->
                    val songIsStreaming = isStreamingMode || (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingSong(song, streamingSongIds))
                    if (songIsStreaming) onStreamingAddToQueue?.invoke(song) else onAddToQueue(song)
                }
                multiSelectionState.clearSelection()
            },
            onPlayNext = if (isStreamingMode) null else {
                {
                    selectedSongs.reversed().forEach { song ->
                        if (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingSong(song, streamingSongIds)) {
                            onStreamingPlayNext?.invoke(song)
                        } else {
                            musicViewModel.playNext(song)
                        }
                    }
                    multiSelectionState.clearSelection()
                }
            },
            onAddToPlaylist = {
                songsToAddToPlaylist = selectedSongs
                showMultiSelectionSheet = false
                showAddToPlaylistSheet = true
            },
            onToggleLikeAll = { shouldLike ->
                selectedSongs.forEach { song ->
                    val songIsStreaming = isStreamingMode || (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingSong(song, streamingSongIds))
                    if (songIsStreaming) {
                        val isLiked = streamingFavoriteSongIds.contains(song.id)
                        if (shouldLike != isLiked) onStreamingSetFavorite?.invoke(song, shouldLike)
                    } else {
                        val isFavorited = favoriteSongs.contains(song.id)
                        if (shouldLike != isFavorited) {
                            musicViewModel.toggleFavorite(song)
                        }
                    }
                }
            },
            onAddToBlacklist = if (isStreamingMode) null else {
                {
                    selectedSongs.forEach { song ->
                        if (!unifiedLibraryEnabled || !UnifiedLibraryMerger.isStreamingSong(song, streamingSongIds)) {
                            appSettings.addToBlacklist(song.id)
                        }
                    }
                }
            },
            onBatchEditTags = if (isStreamingMode) null else {
                {
                    showMultiSelectionSheet = false
                    showBatchEditSheet = true
                }
            }
        )
    }

    if (showBatchEditSheet && selectedSongs.isNotEmpty()) {
        BatchEditTagsSheet(
            selectedSongs = selectedSongs,
            onDismiss = {
                showBatchEditSheet = false
                multiSelectionState.clearSelection()
            },
            onSave = { artist, album, genre, year, artworkUri, removeArtwork, onProgress, onComplete ->
                musicViewModel.batchEditMetadata(
                    songs = selectedSongs,
                    artist = artist,
                    album = album,
                    genre = genre,
                    year = year,
                    artworkUri = artworkUri,
                    removeArtwork = removeArtwork,
                    onProgress = onProgress,
                    onComplete = onComplete,
                    onPermissionRequired = { pendingRequest ->
                        try {
                            val intentSenderRequest = androidx.activity.result.IntentSenderRequest.Builder(
                                pendingRequest.intentSender
                            ).build()
                            writePermissionLauncher.launch(intentSenderRequest)
                        } catch (e: Exception) {
                            Log.e("LibraryScreen", "Failed to launch batch write request permission", e)
                        }
                    }
                )
            }
        )
    }

    val activeTabIdOuter = visibleTabIds.getOrNull(pagerState.currentPage) ?: ""
    val bottomBarSongs = remember(activeTabIdOuter, filteredSongs, likedSongs, sortedAlbums, sortedArtists, sortedAlbumArtists, explorerFolderSongs) {
        when (activeTabIdOuter) {
            "SONGS" -> filteredSongs
            "DATES" -> filteredSongs
            "LIKED" -> likedSongs
            "ALBUMS" -> sortedAlbums.flatMap { it.songs }
            "ARTISTS" -> sortedArtists.flatMap { it.songs }
            "ALBUM_ARTISTS" -> sortedAlbumArtists.flatMap { it.songs }
            "EXPLORER" -> explorerFolderSongs
            else -> emptyList()
        }
    }

    val libPalette = InfinityTokens.palette()
    val appleCanvasEnabled by appSettings.appleCanvasEnabled.collectAsState()
    val headerCanvas by produceState<CanvasArtwork?>(
        initialValue = null,
        currentSong?.id,
        currentSong?.album,
        appleCanvasEnabled,
    ) {
        value = null
        val s = currentSong ?: return@produceState
        if (!appleCanvasEnabled) return@produceState
        val offline = runCatching {
            chromahub.rhythm.app.infrastructure.offline.OfflineMediaDownloadManager
                .getInstance(context)
                .resolveLocalCanvasFile(
                    artist = s.artist,
                    title = s.title,
                    album = s.album,
                    songId = s.id,
                )?.toURI()?.toString()
        }.getOrNull()
        if (offline != null) {
            value = CanvasArtwork(animated = offline, videoUrl = null)
            return@produceState
        }
        val live = runCatching {
            AppleMusicCanvasProvider.getBySongArtist(
                song = s.title,
                artist = s.artist,
                album = s.album.takeIf { it.isNotBlank() },
            )
        }.getOrNull()
        if (live?.preferredAnimationUrl != null) {
            value = live
        }
    }
    val heroArtState by produceState<Pair<String, Uri?>>(
        initialValue = (currentSong?.albumId?.takeIf { it.isNotBlank() }?.let { "album:$it" }
            ?: currentSong?.id?.let { "song:$it" }
            ?: "empty") to currentSong?.artworkUri,
        currentSong?.id,
        currentSong?.path,
        currentSong?.albumId,
        currentSong?.album,
        currentSong?.artworkUri,
        albums.size,
        filteredSongs.size,
    ) {
        val s = currentSong
        if (s == null) {
            val fallbackUri = albums.firstOrNull { it.artworkUri != null }?.artworkUri
                ?: filteredSongs.firstOrNull()?.artworkUri
            value = "empty:${fallbackUri ?: ""}" to fallbackUri
            return@produceState
        }
        val isLocal = !s.id.startsWith("streaming_") && !s.id.startsWith("ytm_") &&
            !s.id.startsWith("saavn_") && !s.id.startsWith("piped_")
        val songHighRes = if (isLocal) {
            RhythmAlbumArtProvider.buildSongUri(
                id = s.id,
                path = s.path,
                albumId = s.albumId.takeIf { it.isNotBlank() },
                lossless = true,
            )
        } else {
            s.artworkUri
        }
        val matchingAlbum = albums.firstOrNull {
            it.title.equals(s.album, ignoreCase = true) && it.artworkUri != null
        }
        val albumHighRes = if (matchingAlbum != null) {
            if (!matchingAlbum.id.startsWith("streaming_") && !matchingAlbum.id.startsWith("ytm_")) {
                RhythmAlbumArtProvider.buildAlbumUri(matchingAlbum.id, lossless = true)
            } else {
                matchingAlbum.artworkUri
            }
        } else {
            null
        }
        val canonicalAlbumKey = matchingAlbum?.id?.takeIf { it.isNotBlank() }
            ?: s.albumId.takeIf { it.isNotBlank() }
            ?: s.album.trim().lowercase(java.util.Locale.ROOT).takeIf { it.isNotBlank() }
        val useAlbumArt = matchingAlbum != null &&
            albumHighRes != null &&
            areArtUrisVisuallyDifferent(context, songHighRes, albumHighRes)
        val resolvedUri = if (useAlbumArt) albumHighRes else songHighRes
        val resolvedKey = when {
            matchingAlbum != null && albumHighRes != null && !canonicalAlbumKey.isNullOrBlank() ->
                "album:$canonicalAlbumKey"
            !canonicalAlbumKey.isNullOrBlank() -> "album:$canonicalAlbumKey"
            else -> "song:${resolvedUri ?: s.id}"
        }
        value = resolvedKey to resolvedUri
    }
    val heroArtUri = heroArtState.second
    val activeHeaderKey = headerCanvas?.preferredAnimationUrl?.let { "canvas:$it" } ?: heroArtState.first
    val topBandLuminance by produceState(
        initialValue = 0.25f,
        heroArtUri,
    ) {
        value = if (heroArtUri != null) sampleTopBandLuminance(context, heroArtUri) else 0.25f
    }
    val adaptiveTopScrimAlpha by animateFloatAsState(
        targetValue = (0.20f + (topBandLuminance - 0.22f).coerceAtLeast(0f) * 0.72f).coerceIn(0.20f, 0.68f),
        animationSpec = tween(320),
        label = "oxytocin_lib_top_scrim",
    )
    val hasHeaderArtwork = headerCanvas?.preferredAnimationUrl != null || heroArtUri != null
    val headerTitleColor by animateColorAsState(
        targetValue = if (hasHeaderArtwork) Color.White else libPalette.foreground,
        animationSpec = tween(260),
        label = "oxytocin_lib_title_color",
    )
    val headerSubColor by animateColorAsState(
        targetValue = if (hasHeaderArtwork) Color.White.copy(alpha = 0.80f) else libPalette.mutedForeground,
        animationSpec = tween(260),
        label = "oxytocin_lib_sub_color",
    )
    val headerTextShadow = if (hasHeaderArtwork) {
        androidx.compose.ui.graphics.Shadow(
            color = Color.Black.copy(alpha = 0.45f),
            offset = androidx.compose.ui.geometry.Offset(0f, 1.5f),
            blurRadius = 10f,
        )
    } else {
        androidx.compose.ui.graphics.Shadow.None
    }
    val artTransitionBlur = remember { Animatable(0f) }
    var lastActiveHeaderKey by remember { mutableStateOf(activeHeaderKey) }
    LaunchedEffect(activeHeaderKey) {
        if (activeHeaderKey != lastActiveHeaderKey) {
            lastActiveHeaderKey = activeHeaderKey
            artTransitionBlur.snapTo(1f)
            artTransitionBlur.animateTo(0f, tween(360, easing = InfinityMotion.EasePhysical))
        }
    }
    val headerTabId = visibleTabIds.getOrNull(selectedTabIndex)
    val isHeaderCollapsed by remember(headerTabId, albumViewType, playlistViewType) {
        derivedStateOf {
            when (headerTabId) {
                "SONGS" -> songsListState.firstVisibleItemIndex > 0 || songsListState.firstVisibleItemScrollOffset > 36
                "LIKED" -> likedSongsListState.firstVisibleItemIndex > 0 || likedSongsListState.firstVisibleItemScrollOffset > 36
                "ALBUMS" -> (if (albumViewType == AlbumViewType.GRID) albumsGridState.firstVisibleItemIndex else albumsListState.firstVisibleItemIndex) > 0
                "PLAYLISTS" -> (if (playlistViewType == PlaylistViewType.GRID) playlistsGridState.firstVisibleItemIndex else playlistsListState.firstVisibleItemIndex) > 0
                else -> false
            }
        }
    }
    val collapsedFraction by animateFloatAsState(
        targetValue = if (isHeaderCollapsed) 1f else 0f,
        animationSpec = tween(220),
        label = "oxytocin_lib_header_collapse",
    )
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val headerHazeState = rememberHazeState()
    val listHazeState = rememberHazeState()
    val libHeroAmbient = chromahub.rhythm.app.shared.presentation.infinity.rememberLivingAmbientPalette(
        if (libraryImmersiveArtworkEnabled || librarySmartBlurShift) heroArtUri else null
    )
    // ALWAYS keep the SAME compact header height — never push Songs / Liked / Playlists down!
    val targetHeaderBodyDp = (118f - 46f * collapsedFraction).dp
    val artworkBleedHeight = if (libraryImmersiveArtworkEnabled && hasHeaderArtwork) {
        topInset + (248f - 108f * collapsedFraction).dp
    } else {
        topInset + targetHeaderBodyDp
    }
    var headerToolsExpanded by remember { mutableStateOf(false) }
    var headerToolsPage by remember { mutableStateOf("ROOT") }
    LaunchedEffect(headerTabId) {
        headerToolsExpanded = false
        headerToolsPage = "ROOT"
    }
    val headerPlSortStr by appSettings.playlistSortOrder.collectAsState()
    val headerPlSort = try {
        LibraryPlaylistSortOrder.valueOf(headerPlSortStr)
    } catch (_: Exception) {
        LibraryPlaylistSortOrder.NAME_ASC
    }
    val headerGridScale = when (headerTabId) {
        "ALBUMS" -> LibraryGridScale.fromViewTypeAndColumns(albumViewType == AlbumViewType.GRID, albumGridColumns)
        "ARTISTS", "ALBUM_ARTISTS" -> LibraryGridScale.fromViewTypeAndColumns(artistViewType == ArtistViewType.GRID, artistGridColumns)
        "PLAYLISTS" -> LibraryGridScale.fromViewTypeAndColumns(playlistViewType == PlaylistViewType.GRID, playlistGridColumns)
        else -> null
    }
    val showSortAction = headerTabId == "SONGS" || headerTabId == "ALBUMS" || headerTabId == "DATES" || headerTabId == "PLAYLISTS" || headerTabId == "EXPLORER"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(libPalette.background),
    ) {
        // Shared RAW artwork backdrop (NO dark scrims inside hazeSource so top-right button genuinely blurs cover art!)
        if (hasHeaderArtwork) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(artworkBleedHeight)
                    .align(Alignment.TopCenter)
                    .clipToBounds()
                    .graphicsLayer { clip = true },
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .hazeSource(state = headerHazeState),
                ) {
                    AnimatedContent(
                        targetState = Triple(activeHeaderKey, headerCanvas?.preferredAnimationUrl, heroArtUri),
                        contentKey = { it.first },
                        transitionSpec = {
                            (fadeIn(tween(380, easing = InfinityMotion.EasePhysical)) +
                                scaleIn(
                                    initialScale = 1.06f,
                                    animationSpec = tween(420, easing = InfinityMotion.EasePhysical),
                                )) togetherWith
                                (fadeOut(tween(260)) +
                                    scaleOut(targetScale = 0.96f, animationSpec = tween(260)))
                        },
                        modifier = Modifier
                            .matchParentSize()
                            .then(
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && artTransitionBlur.value > 0.02f) {
                                    Modifier.graphicsLayer {
                                        val px = (artTransitionBlur.value * 16.dp.toPx()).coerceAtLeast(0.5f)
                                        renderEffect = android.graphics.RenderEffect.createBlurEffect(
                                            px,
                                            px,
                                            android.graphics.Shader.TileMode.CLAMP,
                                        ).asComposeRenderEffect()
                                    }
                                } else Modifier
                            ),
                        label = "oxytocin_lib_hero_art",
                    ) { (_, canvasUrl, artUri) ->
                        if (canvasUrl != null) {
                            Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
                                if (artUri != null) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(artUri)
                                            .size(Size.ORIGINAL)
                                            .precision(Precision.INEXACT)
                                            .crossfade(false)
                                            .build(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        alignment = Alignment.TopCenter,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                chromahub.rhythm.app.shared.presentation.components.player.CanvasArtworkPlayer(
                                    primaryUrl = headerCanvas?.animated,
                                    fallbackUrl = headerCanvas?.videoUrl,
                                    isPlaying = true,
                                    alwaysPlay = true,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        } else if (artUri != null) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(artUri)
                                    .size(Size.ORIGINAL)
                                    .precision(Precision.INEXACT)
                                    .crossfade(false)
                                    .build(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.TopCenter,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }

                // Scrim & soft dissolve as sibling AFTER hazeSource (preserves crisp live blur!)
                if (libraryImmersiveArtworkEnabled) {
                    // Bleeds smoothly BEHIND tabs & top rows with smart artwork color + progressive blur!
                    OxytocinProgressiveScrollBlurEdge(
                        hazeState = headerHazeState,
                        enabled = true,
                        visible = true,
                        fromTop = false,
                        height = 132.dp,
                        blurRadius = 22.dp,
                        tintStrength = 0.24f,
                        tintColor = libPalette.background,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                    val seamClear = libHeroAmbient.seamLeft.copy(alpha = 0f)
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    0.00f to Color.Black.copy(alpha = (adaptiveTopScrimAlpha * 0.62f).coerceIn(0.18f, 0.40f)),
                                    0.32f to seamClear,
                                    0.58f to libHeroAmbient.seamLeft.copy(alpha = 0.28f),
                                    0.82f to libPalette.background.copy(alpha = 0.78f),
                                    1.00f to libPalette.background,
                                )
                            ),
                    )
                } else if (librarySmartBlurShift) {
                    OxytocinProgressiveScrollBlurEdge(
                        hazeState = headerHazeState,
                        enabled = true,
                        visible = true,
                        fromTop = false,
                        height = 68.dp,
                        blurRadius = 18.dp,
                        tintStrength = 0.26f,
                        tintColor = libPalette.background,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                    val seamClear = libHeroAmbient.seamLeft.copy(alpha = 0f)
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    0.00f to Color.Black.copy(alpha = (adaptiveTopScrimAlpha * 0.66f).coerceIn(0.20f, 0.44f)),
                                    0.40f to seamClear,
                                    0.68f to libHeroAmbient.seamLeft.copy(alpha = 0.34f),
                                    0.88f to libPalette.background.copy(alpha = 0.78f),
                                    1.00f to libPalette.background,
                                )
                            ),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Black.copy(alpha = (adaptiveTopScrimAlpha + 0.08f).coerceIn(0.22f, 0.66f)),
                                    0.40f to Color.Black.copy(alpha = adaptiveTopScrimAlpha * 0.44f),
                                    0.68f to libPalette.background.copy(alpha = 0.24f),
                                    0.88f to libPalette.background.copy(alpha = 0.78f),
                                    1.0f to libPalette.background,
                                )
                            ),
                    )
                }
            }
        }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(topInset + targetHeaderBodyDp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .onGloballyPositioned { coordinates ->
                            expandedHeaderHeight = coordinates.size.height
                        }
                        .padding(
                            start = 20.dp,
                            end = 16.dp,
                            top = (14f - 6f * collapsedFraction).dp,
                            bottom = (8f - 4f * collapsedFraction).dp,
                        ),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val showTitle = !libraryHideHeaderAll && !libraryHideHeaderTitle
                            if (showTitle) {
                                val titleSize = (32f - 8f * collapsedFraction).sp
                                Text(
                                    text = if (isStreamingMode && streamingServiceConnected && streamingServiceName.isNotBlank()) {
                                        "$streamingServiceName ${context.getString(R.string.library_title)}"
                                    } else {
                                        context.getString(R.string.library_title)
                                    },
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = titleSize,
                                        letterSpacing = (-0.5).sp,
                                        shadow = headerTextShadow,
                                    ),
                                    color = headerTitleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            AnimatedVisibility(
                                visible = !libraryHideHeaderAll && collapsedFraction < 0.45f,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut(),
                            ) {
                                val totalSongsMin = remember(filteredSongs) {
                                    filteredSongs.sumOf { it.duration.coerceAtLeast(0L) } / 60_000L
                                }
                                val headerSubtitle = when (headerTabId) {
                                    "SONGS" -> {
                                        val parts = buildList {
                                            if (!libraryHideHeaderCount && filteredSongs.isNotEmpty()) {
                                                add("${filteredSongs.size} tracks")
                                            }
                                            if (!libraryHideHeaderPlaytime && filteredSongs.isNotEmpty()) {
                                                val hrs = totalSongsMin / 60L
                                                val mins = totalSongsMin % 60L
                                                add(if (hrs > 0L) "${hrs}h ${mins}m" else "${mins}m")
                                            }
                                        }
                                        parts.joinToString(" · ")
                                    }
                                    "LIKED" -> if (!libraryHideHeaderCount && likedSongs.isNotEmpty()) "${likedSongs.size} liked tracks" else ""
                                    "ALBUMS" -> if (!libraryHideHeaderCount && albums.isNotEmpty()) "${albums.size} albums" else ""
                                    "ARTISTS" -> if (!libraryHideHeaderCount && artists.isNotEmpty()) "${artists.size} artists" else ""
                                    "ALBUM_ARTISTS" -> if (!libraryHideHeaderCount && sortedAlbumArtists.isNotEmpty()) "${sortedAlbumArtists.size} album artists" else ""
                                    "PLAYLISTS" -> if (!libraryHideHeaderCount && playlists.isNotEmpty()) "${playlists.size} playlists" else ""
                                    else -> ""
                                }
                                if (headerSubtitle.isNotEmpty()) {
                                    OxytocinBlurAnimatedText(
                                        text = headerSubtitle,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            shadow = headerTextShadow,
                                        ),
                                        color = headerSubColor,
                                        textAlign = TextAlign.Start,
                                        durationMs = 200,
                                        modifier = Modifier.padding(top = 2.dp),
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        // Single clean top-right live-blurred button opening in-window OxytocinFrostedPopover
                        val pillFill = if (hasHeaderArtwork) {
                            Color.White.copy(alpha = 0.16f)
                        } else {
                            libPalette.fillControl
                        }
                        val togglePillSrc = remember { MutableInteractionSource() }
                        InfinitySurface(
                            variant = InfinitySurfaceVariant.PILL,
                            shape = CircleShape,
                            hazeState = headerHazeState,
                            blurEnabled = hasHeaderArtwork,
                            customTint = pillFill,
                            borderWidth = 0.dp,
                            modifier = Modifier
                                .size(40.dp)
                                .infinityPress(interactionSource = togglePillSrc, pressedScale = 0.90f)
                                .clickable(
                                    interactionSource = togglePillSrc,
                                    indication = null,
                                ) {
                                    HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                    headerToolsPage = "ROOT"
                                    headerToolsExpanded = !headerToolsExpanded
                                },
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = MaterialSymbolIcon("library_actions"),
                                    contentDescription = "Library options",
                                    tint = headerTitleColor,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {},
        floatingActionButton = {
            if (visibleTabIds.getOrNull(selectedTabIndex) == "PLAYLISTS") {
                val playlistsScrollingUp = if (playlistViewType == PlaylistViewType.GRID) playlistsGridState.isScrollingUp() else playlistsListState.isScrollingUp()
                val playlistsScrollInProgress = if (playlistViewType == PlaylistViewType.GRID) playlistsGridState.isScrollInProgress else playlistsListState.isScrollInProgress
                val showPlaylistFab = !playlistsScrollInProgress || playlistsScrollingUp
                PlaylistFabMenu(
                    visible = showPlaylistFab,
                    expanded = showPlaylistFabMenu,
                    onExpandedChange = { showPlaylistFabMenu = it },
                    onCreatePlaylist = onCreatePlaylistFromFab,
                    onImportPlaylist = onImportPlaylistFromFab,
                    onExportPlaylists = onExportPlaylistsFromFab,
                    bottomPadding = fabBottomPadding,
                    haptics = haptics
                )
            }
        }
    ) { paddingValues ->
        var showQualityFilters by remember { mutableStateOf(false) }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(if (libraryImmersiveArtworkEnabled && hasHeaderArtwork) Color.Transparent else libPalette.background)
                .clipToBounds()
                .padding(paddingValues)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val segmentItems = remember(tabs, visibleTabIds) {
                    tabs.mapIndexed { index, label ->
                        val tabId = visibleTabIds.getOrNull(index)
                        val icon = when (tabId) {
                            "SONGS" -> RhythmIcons.HeadphonesFilled
                            "LIKED" -> RhythmIcons.FavoriteFilled
                            "PLAYLISTS" -> RhythmIcons.PlaylistFilled
                            "ALBUMS" -> RhythmIcons.Music.Album
                            "ARTISTS" -> RhythmIcons.Artist
                            "ALBUM_ARTISTS" -> MaterialSymbolIcon("person_pin")
                            "DATES" -> RhythmIcons.CalendarMonth
                            "EXPLORER" -> RhythmIcons.Folder
                            else -> RhythmIcons.HeadphonesFilled
                        }
                        InfinitySegmentItem(
                            id = index,
                            label = label,
                            icon = icon
                        )
                    }
                }
                val scrollCurrentTabToPlayingOrTop: suspend () -> Unit = {
                    when (visibleTabIds.getOrNull(selectedTabIndex)) {
                        "SONGS" -> {
                            val idx = filteredSongs.indexOfFirst { it.id == currentSong?.id }
                            if (idx >= 0 && songsListState.firstVisibleItemIndex != (idx - 1).coerceAtLeast(0)) {
                                songsListState.animateScrollToItem((idx - 1).coerceAtLeast(0))
                            } else {
                                songsListState.animateScrollToItem(0)
                            }
                        }
                        "LIKED" -> {
                            val idx = likedSongs.indexOfFirst { it.id == currentSong?.id }
                            if (idx >= 0 && likedSongsListState.firstVisibleItemIndex != (idx - 1).coerceAtLeast(0)) {
                                likedSongsListState.animateScrollToItem((idx - 1).coerceAtLeast(0))
                            } else {
                                likedSongsListState.animateScrollToItem(0)
                            }
                        }
                        "DATES" -> datesListState.animateScrollToItem(0)
                        "PLAYLISTS" -> {
                            if (playlistViewType == PlaylistViewType.GRID) playlistsGridState.animateScrollToItem(0)
                            else playlistsListState.animateScrollToItem(0)
                        }
                        "ALBUMS" -> {
                            if (albumViewType == AlbumViewType.GRID) albumsGridState.animateScrollToItem(0)
                            else albumsListState.animateScrollToItem(0)
                        }
                        "ARTISTS" -> {
                            if (artistViewType == ArtistViewType.GRID) artistsGridState.animateScrollToItem(0)
                            else artistsListState.animateScrollToItem(0)
                        }
                        "ALBUM_ARTISTS" -> {
                            if (artistViewType == ArtistViewType.GRID) albumArtistsGridState.animateScrollToItem(0)
                            else albumArtistsListState.animateScrollToItem(0)
                        }
                        "EXPLORER" -> explorerListState.animateScrollToItem(0)
                    }
                }
                LaunchedEffect(locateTrigger) {
                    if (locateTrigger > 0) {
                        scrollCurrentTabToPlayingOrTop()
                    }
                }
                InfinitySegmentedRail(
                    items = segmentItems,
                    selected = selectedTabIndex,
                    onSelect = { index ->
                        HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                        if (index == selectedTabIndex) {
                            scope.launch { scrollCurrentTabToPlayingOrTop() }
                        } else {
                            selectedTabIndex = index
                            scope.launch {
                                pagerState.animateScrollToPage(index)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            
            val isMediaScanning by musicViewModel.isMediaScanning.collectAsState()
            
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(start = 10.dp, top = 0.dp, end = 10.dp),
                shape = RoundedCornerShape(20.dp),
                color = Color.Transparent,
                shadowElevation = 0.dp
            ) {
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = {
                        HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                        if (visibleTabIds.getOrNull(selectedTabIndex) == "EXPLORER") {
                            explorerReloadTrigger++
                        } else {
                            onRefreshClick()
                        }
                    },
                    state = pullToRefreshState,
                    enabled = !isSelectionMode && isListAtTop,
                    modifier = Modifier.fillMaxSize(),
                    indicator = {
                        chromahub.rhythm.app.shared.presentation.infinity.OxytocinPullToRefreshIndicator(
                            state = pullToRefreshState,
                            isRefreshing = isRefreshing,
                            modifier = Modifier.align(Alignment.TopCenter)
                        )
                    }
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        val currentTabId = visibleTabIds.getOrNull(selectedTabIndex)
                        
                        AnimatedVisibility(
                            visible = (currentTabId == "EXPLORER" && explorerPath != null),
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 2.dp)
                            ) {
                                if (currentTabId == "EXPLORER" && explorerPath != null) {
                                    explorerPath?.let { pathVal ->
                                    ExplorerBreadcrumb(
                                        path = pathVal,
                                        onNavigateTo = { newPath ->
                                            HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                                            explorerPath = newPath
                                        },
                                        onGoHome = {
                                            HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                                            explorerPath = null
                                        },
                                        scrollState = breadcrumbScrollState
                                    )
                                    }
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).clipToBounds()) {
                            val streamingContentEmpty = songs.isEmpty() && albums.isEmpty() && artists.isEmpty() && playlists.isEmpty()
                            when {
                                isStreamingMode && streamingContentEmpty && (!streamingServiceConnected || streamingError != null) -> {
                                    EmptyState(
                                        message = context.getString(R.string.streaming_home_selected_service_unavailable),
                                        icon = RhythmIcons.Connectivity.WifiOff,
                                        subtitle = streamingError?.takeIf { it.isNotBlank() }
                                            ?: context.getString(
                                                R.string.streaming_home_connect_selected_service,
                                                streamingServiceName.ifBlank { context.getString(R.string.streaming_not_selected) }
                                            ),
                                        actionLabel = context.getString(R.string.streaming_service_setup_reconnect),
                                        onRefresh = { onConfigureService(streamingServiceName) }
                                    )
                                }
                                isStreamingMode && streamingContentEmpty && streamingIsLoading -> {
                                    EmptyState(
                                        message = context.getString(R.string.streaming_library_syncing),
                                        icon = MaterialSymbolIcon("sync"),
                                        subtitle = context.getString(R.string.streaming_home_no_content_hint),
                                        actionLabel = null,
                                        onRefresh = null
                                    )
                                }
                                else -> HorizontalPager(
                                    state = pagerState,
                                    contentPadding = PaddingValues(0.dp),
                                    pageSpacing = 0.dp,
                                    userScrollEnabled = gestureLibrarySwipeTabs,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .then(if (progressiveScrollBlurEnabled || !hasHeaderArtwork) Modifier.hazeSource(state = listHazeState) else Modifier)
                                ) { page ->
                                when (visibleTabIds.getOrNull(page)) {
                                    "SONGS" -> {
                                        SingleCardSongsContent(
                                        songs = filteredSongs,
                                        paginatedSongs = musicViewModel.paginatedSongs,
                                        listState = songsListState,
                                        albums = albums,
                                        artists = artists,
                                        onSongClick = onSongClick,
                                        onAddToPlaylist = { song ->
                                            songsToAddToPlaylist = listOf(song)
                                            showAddToPlaylistSheet = true
                                        },
                                        onAddToQueue = { song ->
                                            val songIsStreaming = isStreamingMode || (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingSong(song, streamingSongIds))
                                            if (songIsStreaming) onStreamingAddToQueue?.invoke(song) else onAddToQueue(song)
                                        },
                                        onPlayNext = { song ->
                                            val songIsStreaming = isStreamingMode || (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingSong(song, streamingSongIds))
                                            if (songIsStreaming) onStreamingPlayNext?.invoke(song) else musicViewModel.playNext(song)
                                        },
                                        onToggleFavorite = { song ->
                                            val songIsStreaming = isStreamingMode || (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingSong(song, streamingSongIds))
                                            if (songIsStreaming) onStreamingToggleFavorite?.invoke(song) else musicViewModel.toggleFavorite(song)
                                        },
                                        favoriteSongs = favoriteSongs,
                                        onGoToArtist = onNavigateToArtist,
                                        onGoToAlbum = onAlbumBottomSheetClick,
                                        onShowSongInfo = { song ->
                                            selectedSong = song
                                            showSongInfoSheet = true
                                        },
                                        onEditSong = { song ->
                                            selectedSong = song
                                            showSongInfoInEditMode = true
                                            showSongInfoSheet = true
                                        },
                                        onAddToBlacklist = if (isStreamingMode) null else { song ->
                                            appSettings.addToBlacklist(song.id)
                                        },
                                        onDeleteSong = if (isStreamingMode) null else { song ->
                                            musicViewModel.deleteSong(song)
                                        },
                                        onPlayQueue = onPlayQueue,
                                            onPlayQueueFromIndex = onPlayQueueFromIndex,
                                            onShuffleQueue = onShuffleQueue,
                                            currentSong = currentSong,
                                            isPlaying = isPlaying,
                                            haptics = haptics,
                                            isSelectionMode = isSelectionMode,
                                            selectedSongIds = selectedSongIds,
                                            multiSelectionState = multiSelectionState,
                                            onSongLongPress = onSongLongPress,
                                            onSongSelectionToggle = onSongSelectionToggle,
                                            onShowMultiSelectionSheet = { showMultiSelectionSheet = true },
                                            onRefreshClick = onRefreshClick,
                                            bottomPadding = adjustedSongsBottomPadding,
                                            sortOrder = sortOrder,
                                            isStreamingMode = isStreamingMode,
                                            streamingDownloadedSongIds = streamingDownloadedSongIds,
                                            streamingDownloadingSongIds = streamingDownloadingSongIds,
                                            onStreamingToggleDownload = onStreamingToggleDownload,
                                            unifiedLibraryEnabled = unifiedLibraryEnabled,
                                            streamingSongIds = streamingSongIds,
                                            filterKey = effectiveCategory,
                                            headerContent = if (!isSelectionMode && filteredSongs.isNotEmpty()) {
                                                {
                                                    val inlinePalette = InfinityTokens.palette()
                                                    val filterActive = selectedCategory != "All"
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 6.dp, vertical = 6.dp),
                                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        ) {
                                                            // Play All solid pill
                                                            Box(
                                                                modifier = Modifier
                                                                    .height(38.dp)
                                                                    .clip(CircleShape)
                                                                    .background(
                                                                        if (inlinePalette.isDark) Color.White else inlinePalette.foreground,
                                                                        CircleShape,
                                                                    )
                                                                    .clickable {
                                                                        HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                                                                        onPlayQueue(filteredSongs)
                                                                    }
                                                                    .padding(horizontal = 18.dp),
                                                                contentAlignment = Alignment.Center,
                                                            ) {
                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                                ) {
                                                                    OxytocinIcons.Play(
                                                                        tint = if (inlinePalette.isDark) Color(0xFF0B0C10) else Color.White,
                                                                        modifier = Modifier.size(13.dp),
                                                                    )
                                                                    Text(
                                                                        text = "Play",
                                                                        style = MaterialTheme.typography.labelMedium,
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = if (inlinePalette.isDark) Color(0xFF0B0C10) else Color.White,
                                                                    )
                                                                }
                                                            }
                                                            // Shuffle frosted pill
                                                            Box(
                                                                modifier = Modifier
                                                                    .height(38.dp)
                                                                    .clip(CircleShape)
                                                                    .background(inlinePalette.fillCard, CircleShape)
                                                                    .clickable {
                                                                        HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                                                                        onShuffleQueue(filteredSongs)
                                                                    }
                                                                    .padding(horizontal = 16.dp),
                                                                contentAlignment = Alignment.Center,
                                                            ) {
                                                                Row(
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                                ) {
                                                                    Icon(
                                                                        imageVector = RhythmIcons.Shuffle,
                                                                        contentDescription = null,
                                                                        tint = inlinePalette.foreground,
                                                                        modifier = Modifier.size(15.dp),
                                                                    )
                                                                    Text(
                                                                        text = "Shuffle",
                                                                        style = MaterialTheme.typography.labelMedium,
                                                                        fontWeight = FontWeight.SemiBold,
                                                                        color = inlinePalette.foreground,
                                                                    )
                                                                }
                                                            }
                                                            Spacer(modifier = Modifier.weight(1f))
                                                            if (showLibraryFilterChips) {
                                                                val shortCat = when (selectedCategory) {
                                                                    "Hi-Res Lossless" -> "Hi-Res"
                                                                    "Lossless" -> "Lossless"
                                                                    "Dolby" -> "Dolby"
                                                                    "Downloaded" -> "Offline"
                                                                    "Short (< 3 min)" -> "Short"
                                                                    "Medium (3-5 min)" -> "Medium"
                                                                    "Long (> 5 min)" -> "Long"
                                                                    else -> if (filterActive) selectedCategory else "Filter"
                                                                }
                                                                Box(
                                                                    modifier = Modifier
                                                                        .height(38.dp)
                                                                        .clip(CircleShape)
                                                                        .background(
                                                                            if (filterActive || showQualityFilters) inlinePalette.accent.copy(alpha = 0.22f)
                                                                            else inlinePalette.fillCard,
                                                                            CircleShape,
                                                                        )
                                                                        .clickable {
                                                                            HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                                                            showQualityFilters = !showQualityFilters
                                                                        }
                                                                        .padding(horizontal = 14.dp),
                                                                    contentAlignment = Alignment.Center,
                                                                ) {
                                                                    Row(
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                                    ) {
                                                                        Icon(
                                                                            imageVector = MaterialSymbolIcon("filter_list"),
                                                                            contentDescription = "Filter",
                                                                            tint = if (filterActive || showQualityFilters) inlinePalette.accent else inlinePalette.foreground,
                                                                            modifier = Modifier.size(15.dp),
                                                                        )
                                                                        Text(
                                                                            text = shortCat,
                                                                            style = MaterialTheme.typography.labelMedium,
                                                                            fontWeight = FontWeight.SemiBold,
                                                                            color = if (filterActive || showQualityFilters) inlinePalette.accent else inlinePalette.foreground,
                                                                            maxLines = 1,
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                        AnimatedVisibility(
                                                            visible = showLibraryFilterChips && showQualityFilters,
                                                            enter = expandVertically() + fadeIn(),
                                                            exit = shrinkVertically() + fadeOut(),
                                                        ) {
                                                            val subSegmentItems = remember(categories, context) {
                                                                categories.map { category ->
                                                                    InfinitySegmentItem(
                                                                        id = category,
                                                                        label = when (category) {
                                                                            "All" -> context.getString(R.string.library_category_all)
                                                                            "Downloaded" -> context.getString(R.string.streaming_downloaded)
                                                                            "Short (< 3 min)" -> context.getString(R.string.library_category_short)
                                                                            "Medium (3-5 min)" -> context.getString(R.string.library_category_medium)
                                                                            "Long (> 5 min)" -> context.getString(R.string.library_category_long)
                                                                            "Hi-Res Lossless" -> "Hi-Res"
                                                                            "Lossless" -> "Lossless"
                                                                            "Dolby" -> "Dolby"
                                                                            "Mono" -> context.getString(R.string.library_category_mono)
                                                                            "Stereo" -> context.getString(R.string.library_category_stereo)
                                                                            "High Quality" -> "High Quality"
                                                                            "Standard" -> "Standard"
                                                                            else -> category
                                                                        }
                                                                    )
                                                                }
                                                            }
                                                            InfinitySubSegmentedRail(
                                                                items = subSegmentItems,
                                                                selected = selectedCategory,
                                                                onSelect = { category ->
                                                                    HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                                                    selectedCategory = category
                                                                },
                                                                modifier = Modifier.fillMaxWidth(),
                                                            )
                                                        }
                                                    }
                                                }
                                            } else null
                                        )
                                    }
                                    "LIKED" -> SingleCardSongsContent(
                                        songs = likedSongs,
                                        paginatedSongs = musicViewModel.paginatedSongs,
                                        listState = likedSongsListState,
                                        albums = albums,
                                        artists = artists,
                                        onSongClick = onSongClick,
                                        onAddToPlaylist = { song ->
                                            songsToAddToPlaylist = listOf(song)
                                            showAddToPlaylistSheet = true
                                        },
                                        onAddToQueue = { song ->
                                            val songIsStreaming = isStreamingMode || (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingSong(song, streamingSongIds))
                                            if (songIsStreaming) onStreamingAddToQueue?.invoke(song) else onAddToQueue(song)
                                        },
                                        onPlayNext = { song ->
                                            val songIsStreaming = isStreamingMode || (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingSong(song, streamingSongIds))
                                            if (songIsStreaming) onStreamingPlayNext?.invoke(song) else musicViewModel.playNext(song)
                                        },
                                        onToggleFavorite = { song ->
                                            val songIsStreaming = isStreamingMode || (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingSong(song, streamingSongIds))
                                            if (songIsStreaming) onStreamingToggleFavorite?.invoke(song) else musicViewModel.toggleFavorite(song)
                                        },
                                        favoriteSongs = favoriteSongs,
                                        onGoToArtist = onNavigateToArtist,
                                        onGoToAlbum = onAlbumBottomSheetClick,
                                        onShowSongInfo = { song ->
                                            selectedSong = song
                                            showSongInfoSheet = true
                                        },
                                        onEditSong = { song ->
                                            selectedSong = song
                                            showSongInfoInEditMode = true
                                            showSongInfoSheet = true
                                        },
                                        onAddToBlacklist = if (isStreamingMode) null else { song ->
                                            appSettings.addToBlacklist(song.id)
                                        },
                                        onDeleteSong = if (isStreamingMode) null else { song ->
                                            musicViewModel.deleteSong(song)
                                        },
                                        onPlayQueue = onPlayQueue,
                                            onPlayQueueFromIndex = onPlayQueueFromIndex,
                                            onShuffleQueue = onShuffleQueue,
                                            currentSong = currentSong,
                                            isPlaying = isPlaying,
                                            haptics = haptics,
                                            isSelectionMode = isSelectionMode,
                                            selectedSongIds = selectedSongIds,
                                            multiSelectionState = multiSelectionState,
                                            onSongLongPress = onSongLongPress,
                                            onSongSelectionToggle = onSongSelectionToggle,
                                            onShowMultiSelectionSheet = { showMultiSelectionSheet = true },
                                            onRefreshClick = onRefreshClick,
                                            bottomPadding = adjustedSongsBottomPadding,
                                            sortOrder = sortOrder,
                                            emptyMessage = context.getString(R.string.library_no_liked_songs),
                                            emptySubtitle = context.getString(R.string.library_no_liked_songs_desc),
                                            showEmptyRefresh = false,
                                            isStreamingMode = isStreamingMode,
                                            streamingDownloadedSongIds = streamingDownloadedSongIds,
                                            streamingDownloadingSongIds = streamingDownloadingSongIds,
                                            onStreamingToggleDownload = onStreamingToggleDownload,
                                            unifiedLibraryEnabled = unifiedLibraryEnabled,
                                            streamingSongIds = streamingSongIds,
                                            filterKey = "LIKED"
                                        )
                                    "PLAYLISTS" -> SingleCardPlaylistsContent(
                                        playlists = playlists,
                                        onPlaylistClick = onPlaylistClick,
                                        listState = playlistsListState,
                                        gridState = playlistsGridState,
                                        haptics = haptics,
                                        onCreatePlaylist = { showCreatePlaylistDialog = true },
                                        onImportPlaylist = if (isStreamingMode) null else ({ showImportDialog = true }),
                                        onExportPlaylists = if (isStreamingMode) null else ({ showBulkExportDialog = true }),
                                        appSettings = appSettings,
                                        onRefreshClick = onRefreshClick,
                                        bottomPadding = baseLibraryBottomPadding,
                                        downloadedSongIds = if (isStreamingMode || unifiedLibraryEnabled) streamingDownloadedSongIds else emptySet()
                                    )
                                    "ALBUMS" -> {
                                        SingleCardAlbumsContent(
                                            albums = sortedAlbums,
                                            onAlbumClick = onAlbumClick,
                                            listState = albumsListState,
                                            gridState = albumsGridState,
                                            onSongClick = onSongClick,
                                            onAlbumBottomSheetClick = onAlbumBottomSheetClick,
                                            haptics = haptics,
                                            appSettings = appSettings,
                                            onPlayQueue = onPlayQueue,
                                            onShuffleQueue = onShuffleQueue,
                                            onRefreshClick = onRefreshClick,
                                            bottomPadding = adjustedSongsBottomPadding,
                                            sortOrder = sortOrder
                                        )
                                    }
                                    "ARTISTS" -> SingleCardArtistsContent(
                                        artists = artists,
                                        onArtistClick = { artist ->
                                            onNavigateToArtist(artist)
                                        },
                                        listState = artistsListState,
                                        gridState = artistsGridState,
                                        haptics = haptics,
                                        onPlayQueue = onPlayQueue,
                                        onShuffleQueue = onShuffleQueue,
                                        onRefreshClick = onRefreshClick,
                                        bottomPadding = baseLibraryBottomPadding,
                                        initialSortOption = artistSortOption,
                                        onSortOptionChange = { artistSortOption = it }
                                    )
                                    "ALBUM_ARTISTS" -> SingleCardArtistsContent(
                                        artists = sortedAlbumArtists,
                                        onArtistClick = { artist ->
                                            onNavigateToArtist(artist)
                                        },
                                        listState = albumArtistsListState,
                                        gridState = albumArtistsGridState,
                                        haptics = haptics,
                                        onPlayQueue = onPlayQueue,
                                        onShuffleQueue = onShuffleQueue,
                                        onRefreshClick = onRefreshClick,
                                        bottomPadding = baseLibraryBottomPadding,
                                        initialSortOption = artistSortOption,
                                        onSortOptionChange = { artistSortOption = it }
                                    )
                                    "DATES" -> YearGroupedSongsContent(
                                    songs = filteredSongs,
                                    albums = albums,
                                    listState = datesListState,
                                    onSongClick = onSongClick,
                                    onAddToPlaylist = { song ->
                                        songsToAddToPlaylist = listOf(song)
                                        showAddToPlaylistSheet = true
                                    },
                                    onAddToQueue = { song ->
                                        val songIsStreaming = isStreamingMode || (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingSong(song, streamingSongIds))
                                        if (songIsStreaming) onStreamingAddToQueue?.invoke(song) else onAddToQueue(song)
                                    },
                                    onPlayNext = { song ->
                                        val songIsStreaming = isStreamingMode || (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingSong(song, streamingSongIds))
                                        if (songIsStreaming) onStreamingPlayNext?.invoke(song) else musicViewModel.playNext(song)
                                    },
                                    onToggleFavorite = { song ->
                                        val songIsStreaming = isStreamingMode || (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingSong(song, streamingSongIds))
                                        if (songIsStreaming) onStreamingToggleFavorite?.invoke(song) else musicViewModel.toggleFavorite(song)
                                    },
                                    favoriteSongs = favoriteSongs,
                                    onGoToArtist = onNavigateToArtist,
                                    onGoToAlbum = onAlbumBottomSheetClick,
                                    onShowSongInfo = { song ->
                                        selectedSong = song
                                        showSongInfoSheet = true
                                    },
                                    onEditSong = { song ->
                                        selectedSong = song
                                        showSongInfoInEditMode = true
                                        showSongInfoSheet = true
                                    },
                                    onAddToBlacklist = { song ->
                                        appSettings.addToBlacklist(song.id)
                                    },
                                    onDeleteSong = { musicViewModel.deleteSong(it) },
                                    onPlayQueue = onPlayQueue,
                                        onPlayQueueFromIndex = onPlayQueueFromIndex,
                                        onShuffleQueue = onShuffleQueue,
                                        currentSong = currentSong,
                                        isPlaying = isPlaying,
                                        haptics = haptics,
                                        isSelectionMode = isSelectionMode,
                                        selectedSongIds = selectedSongIds,
                                        multiSelectionState = multiSelectionState,
                                        onSongLongPress = onSongLongPress,
                                        onSongSelectionToggle = onSongSelectionToggle,
                                        onShowMultiSelectionSheet = { showMultiSelectionSheet = true },
                                        onRefreshClick = onRefreshClick,
                                        bottomPadding = adjustedSongsBottomPadding,
                                        sortOrder = sortOrder,
                                        isStreamingMode = isStreamingMode,
                                        streamingDownloadedSongIds = streamingDownloadedSongIds,
                                        streamingDownloadingSongIds = streamingDownloadingSongIds,
                                        onStreamingToggleDownload = onStreamingToggleDownload,
                                        unifiedLibraryEnabled = unifiedLibraryEnabled,
                                        streamingSongIds = streamingSongIds
                                    )
                                    "EXPLORER" -> SingleCardExplorerContent(
                                        songs = songs,
                                        onSongClick = { song ->
                                            val folderSongs = explorerFolderSongs
                                            val index = folderSongs.indexOfFirst {
                                                it.id == song.id || (it.path != null && it.path == song.path)
                                            }
                                            if (index >= 0) {
                                                onPlayQueueFromIndex(folderSongs, index)
                                            } else {
                                                onPlayQueueFromIndex(listOf(song), 0)
                                            }
                                        },
                                        listState = explorerListState,
                                        onAddToPlaylist = { song ->
                                            songsToAddToPlaylist = listOf(song)
                                            showAddToPlaylistSheet = true
                                        },
                                        onAddToQueue = onAddToQueue,
                                        onShowSongInfo = { song ->
                                            selectedSong = song
                                            showSongInfoSheet = true
                                        },
                                        onPlayQueue = onPlayQueue,
                                        onPlayQueueFromIndex = onPlayQueueFromIndex,
                                        onShuffleQueue = onShuffleQueue,
                                        haptics = haptics,
                                        appSettings = appSettings,
                                        reloadTrigger = explorerReloadTrigger,
                                        onCreatePlaylist = onCreatePlaylist,
                                        musicViewModel = musicViewModel,
                                        currentSong = currentSong,
                                        isPlaying = isPlaying,
                                        currentPath = explorerPath,
                                        onPathChanged = { explorerPath = it },
                                        onFolderSongsChanged = { explorerFolderSongs = it },
                                        bottomPadding = adjustedSongsBottomPadding,
                                        isSelectionMode = isSelectionMode,
                                        selectedSongIds = selectedSongIds,
                                        onSongLongPress = onSongLongPress,
                                        onSongSelectionToggle = onSongSelectionToggle,
                                        multiSelectionState = multiSelectionState,
                                        explorerSortOrder = explorerSortOrder
                                    )
                                }
                            }
                            }

                            val topBlendAlpha by androidx.compose.animation.core.animateFloatAsState(
                                targetValue = if (!isListAtTop) 1f else 0f,
                                animationSpec = androidx.compose.animation.core.tween(durationMillis = 200),
                                label = "library_top_blend_alpha"
                            )

                            OxytocinProgressiveScrollBlurEdge(
                                hazeState = listHazeState,
                                enabled = progressiveScrollBlurEnabled,
                                visible = !isListAtTop,
                                fromTop = true,
                                height = 56.dp,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .zIndex(6f),
                            )
                            if (topBlendAlpha > 0f && !progressiveScrollBlurEnabled) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(24.dp)
                                        .align(Alignment.TopCenter)
                                        .graphicsLayer { alpha = topBlendAlpha }
                                        .background(
                                            brush = Brush.verticalGradient(
                                                colors = listOf(
                                                    MaterialTheme.colorScheme.background,
                                                    MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                                                    MaterialTheme.colorScheme.background.copy(alpha = 0.32f),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                        .zIndex(5f)
                                )
                            }
                        androidx.compose.animation.AnimatedVisibility(
                            visible = isMediaScanning,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                            modifier = with(this@Box) {
                                Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.TopCenter)
                                    .padding(top = 8.dp)
                            }
                        ) {
                            LibraryScanProgressBanner(musicViewModel = musicViewModel)
                        }



                        val activeTabId = visibleTabIds.getOrNull(pagerState.currentPage) ?: ""
                        val hasContent = when (activeTabId) {
                            "SONGS" -> songs.isNotEmpty()
                            "LIKED" -> likedSongs.isNotEmpty()
                            "ALBUMS" -> albums.isNotEmpty()
                            "ARTISTS" -> false
                            "ALBUM_ARTISTS" -> albumArtists.isNotEmpty()
                            "DATES" -> songs.isNotEmpty()
                            "EXPLORER" -> explorerPath != null || explorerFolderSongs.isNotEmpty()
                            else -> false
                        }
                        val songsScrollingUp = songsListState.isScrollingUp()
                        val likedSongsScrollingUp = likedSongsListState.isScrollingUp()
                        val albumsListScrollingUp = albumsListState.isScrollingUp()
                        val albumsGridScrollingUp = albumsGridState.isScrollingUp()
                        val explorerScrollingUp = explorerListState.isScrollingUp()
                        val songsScrollInProgress = songsListState.isScrollInProgress
                        val likedSongsScrollInProgress = likedSongsListState.isScrollInProgress
                        val albumsListScrollInProgress = albumsListState.isScrollInProgress
                        val albumsGridScrollInProgress = albumsGridState.isScrollInProgress
                        val explorerScrollInProgress = explorerListState.isScrollInProgress
                        val shouldShowBottomBar = if (isSelectionMode) {
                            hasContent
                        } else {
                            showLibraryBottomBarAlways && hasContent && when (activeTabId) {
                                "SONGS" -> !songsScrollInProgress || songsScrollingUp
                                "LIKED" -> !likedSongsScrollInProgress || likedSongsScrollingUp
                                "DATES" -> !songsScrollInProgress || songsScrollingUp
                                "ALBUMS" -> {
                                    val isScrollingUp = if (albumViewType == AlbumViewType.GRID) albumsGridScrollingUp else albumsListScrollingUp
                                    val isScrolling = if (albumViewType == AlbumViewType.GRID) albumsGridScrollInProgress else albumsListScrollInProgress
                                    !isScrolling || isScrollingUp
                                }
                                "EXPLORER" -> !explorerScrollInProgress || explorerScrollingUp
                                else -> true
                            }
                        }

                            LibraryBottomBar(
                                isVisible = shouldShowBottomBar,
                            activeTab = activeTabId,
                            songs = bottomBarSongs,
                            isSelectionMode = isSelectionMode,
                            selectedSongsCount = selectedSongs.size,
                            explorerPath = explorerPath,
                            onSelectToggle = {
                                if (bottomBarSongs.isNotEmpty()) {
                                    multiSelectionState.toggleSelection(bottomBarSongs.first())
                                }
                            },
                            onCancelSelection = {
                                multiSelectionState.clearSelection()
                            },
                            onPlayAll = {
                                if (bottomBarSongs.isNotEmpty()) onPlayQueue(bottomBarSongs)
                            },
                            onShuffle = {
                                if (bottomBarSongs.isNotEmpty()) onShuffleQueue(bottomBarSongs)
                            },
                            onPlaySelected = {
                                if (selectedSongs.isNotEmpty()) {
                                    onPlayQueueFromIndex(selectedSongs, 0)
                                    multiSelectionState.clearSelection()
                                }
                            },
                            onMoreActions = {
                                showMultiSelectionSheet = true
                            },
                            onBack = {
                                explorerPath?.let { path ->
                                    explorerPath = getParentPath(path)
                                }
                            },
                            modifier = with(this@Box) {
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .zIndex(10f)
                            }
                        )
                    }
                }
            }
        }
    }
    }
    
    if (showBulkExportDialog && onExportAllPlaylists != null) {
        BulkPlaylistExportDialog(
            playlistCount = playlists.size,
            onDismiss = { 
                showBulkExportDialog = false
                operationError = null
            },
            onExport = { format, includeDefault ->
                showBulkExportDialog = false
                showOperationProgress = true
                operationProgressText = context.getString(R.string.exporting_playlists)
                
                onExportAllPlaylists(format, includeDefault, null) { result ->
                    showOperationProgress = false
                    result.fold(
                        onSuccess = { message ->
                        },
                        onFailure = { error ->
                            operationError = error.message ?: "Export failed"
                        }
                    )
                }
            },
            onExportToCustomLocation = { format, includeDefault, directoryUri ->
                showBulkExportDialog = false
                showOperationProgress = true
                operationProgressText = context.getString(R.string.exporting_to_location)
                
                onExportAllPlaylists(format, includeDefault, directoryUri) { result ->
                    showOperationProgress = false
                    result.fold(
                        onSuccess = { message ->
                        },
                        onFailure = { error ->
                            operationError = error.message ?: "Export failed"
                        }
                    )
                }
            }
        )
    }
    
    if (showImportDialog && onImportPlaylist != null) {
        PlaylistImportDialog(
            onDismiss = { 
                showImportDialog = false
                operationError = null
            },
            onImport = { uri, onResult, onRestartRequired ->
                showImportDialog = false
                showOperationProgress = true
                operationProgressText = context.getString(R.string.importing_playlist)
                onImportPlaylist(uri, { result ->
                    showOperationProgress = false
                    result.fold(
                        onSuccess = { message ->
                            operationResult = Pair(message, true)
                            showRestartDialog = true
                        },
                        onFailure = { error ->
                            operationError = error.message ?: "Import failed"
                        }
                    )
                    onResult(result)
                }, onRestartRequired)
            }
        )
    }

    if (showRestartDialog && onRestartApp != null) {
        AppRestartDialog(
            onDismiss = { showRestartDialog = false },
            onRestart = {
                showRestartDialog = false
                onRestartApp()
            },
            onContinue = {
                showRestartDialog = false
            }
        )
    }

    if (showOperationProgress) {
        PlaylistOperationProgressDialog(
            operation = operationProgressText,
            onDismiss = {
                showOperationProgress = false
                operationProgressText = ""
            }
        )
    }
    
    if (operationError != null) {
        AlertDialog(
            onDismissRequest = { operationError = null },
            icon = {
                Icon(
                    imageVector = MaterialSymbolIcon("error", filled = true),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(24.dp)
                )
            },
            title = {
            ApplyOxytocinDialogWindowBlur()
 Text(stringResource(R.string.updates_status_error)) },
            text = { Text(operationError ?: "") },
            confirmButton = {
                Button(onClick = { operationError = null }) {
                    Icon(
                        imageVector = RhythmIcons.Close,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.ui_ok))
                }
            },
            shape = RoundedCornerShape(28.dp),
        containerColor = InfinityTokens.palette().fillSheet.copy(alpha = if (InfinityTokens.palette().isDark) 0.84f else 0.92f)
    )
    }

    if (showImportResultDialog && importResult != null) {
        AlertDialog(
            onDismissRequest = { showImportResultDialog = false; importResult = null },
            icon = {
                Icon(
                    imageVector = MaterialSymbolIcon("restart_alt", filled = true),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            },
            title = {
            ApplyOxytocinDialogWindowBlur()
 Text(stringResource(R.string.import_complete_title)) },
            text = {
                importResult?.let { (count, message) ->
                    Text(pluralStringResource(R.plurals.playlist_import_success, count, count, message))
                }
            },
            confirmButton = {
                Button(onClick = {
                    HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                    showImportResultDialog = false
                    importResult = null
                    AppRestarter.restartApp(context)
                }) {
                    Icon(
                        imageVector = MaterialSymbolIcon("restart_alt", filled = true),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.crash_restart_app))
                }
            },
            dismissButton = {
                OutlinedButton(onClick = {
                    HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                    showImportResultDialog = false
                    importResult = null
                }) {
                    Icon(
                        imageVector = RhythmIcons.Close,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.bottomsheet_lyrics_later))
                }
            },
            shape = RoundedCornerShape(28.dp),
        containerColor = InfinityTokens.palette().fillSheet.copy(alpha = if (InfinityTokens.palette().isDark) 0.84f else 0.92f)
    )
    }

    // In-window live-blurred frosted options popover (replaces unblurred Android DropdownMenu!)
    val currentLayoutLabel = when (headerGridScale) {
        LibraryGridScale.LIST -> context.getString(R.string.library_view_list)
        LibraryGridScale.ONE_BY_ONE -> context.getString(R.string.library_view_grid_1x1)
        LibraryGridScale.TWO_BY_TWO -> context.getString(R.string.library_view_grid_2x2)
        LibraryGridScale.THREE_BY_THREE -> context.getString(R.string.library_view_grid_3x3)
        null -> ""
    }
    OxytocinFrostedPopover(
        expanded = headerToolsExpanded,
        onDismissRequest = {
            headerToolsExpanded = false
            headerToolsPage = "ROOT"
        },
        hazeState = if (hasHeaderArtwork) headerHazeState else listHazeState,
        topPadding = topInset + 58.dp,
        endPadding = 16.dp,
    ) {
        AnimatedContent(
            targetState = headerToolsPage,
            transitionSpec = {
                (fadeIn(tween(170)) + slideInVertically(tween(190, easing = InfinityMotion.EasePhysical)) { it / 16 }) togetherWith
                    fadeOut(tween(110))
            },
            label = "lib_frosted_popover_page",
        ) { menuPage ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                when (menuPage) {
                    "VIEW" -> if (headerGridScale != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                    headerToolsPage = "ROOT"
                                }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = RhythmIcons.Navigation.Back,
                                contentDescription = "Back",
                                tint = libPalette.mutedForeground,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Layout",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = libPalette.foreground,
                            )
                        }
                        val scaleOptions = listOf(
                            LibraryGridScale.LIST to R.string.library_view_list,
                            LibraryGridScale.ONE_BY_ONE to R.string.library_view_grid_1x1,
                            LibraryGridScale.TWO_BY_TWO to R.string.library_view_grid_2x2,
                            LibraryGridScale.THREE_BY_THREE to R.string.library_view_grid_3x3,
                        ).map { (scale, labelRes) ->
                            RhythmSortOption(scale.name, context.getString(labelRes), MaterialSymbolIcon(LibraryGridScale.symbolName(scale), filled = true))
                        }
                        RhythmSortOptionList(
                            selectedKey = headerGridScale.name,
                            options = scaleOptions,
                            modifier = Modifier.padding(2.dp),
                            onKeySelected = { key ->
                                LibraryGridScale.fromKey(key)?.let { scale ->
                                    headerToolsExpanded = false
                                    headerToolsPage = "ROOT"
                                    when (headerTabId) {
                                        "ALBUMS" -> {
                                            if (scale.isGrid) {
                                                appSettings.setAlbumViewType(AlbumViewType.GRID)
                                                appSettings.setAlbumGridColumns(scale.columns)
                                            } else appSettings.setAlbumViewType(AlbumViewType.LIST)
                                        }
                                        "ARTISTS", "ALBUM_ARTISTS" -> {
                                            if (scale.isGrid) {
                                                appSettings.setArtistViewType(ArtistViewType.GRID)
                                                appSettings.setArtistGridColumns(scale.columns)
                                            } else appSettings.setArtistViewType(ArtistViewType.LIST)
                                        }
                                        "PLAYLISTS" -> {
                                            if (scale.isGrid) {
                                                appSettings.setPlaylistViewType(PlaylistViewType.GRID)
                                                appSettings.setPlaylistGridColumns(scale.columns)
                                            } else appSettings.setPlaylistViewType(PlaylistViewType.LIST)
                                        }
                                    }
                                }
                            },
                        )
                    }
                    "SORT" -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                    headerToolsPage = "ROOT"
                                }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = RhythmIcons.Navigation.Back,
                                contentDescription = "Back",
                                tint = libPalette.mutedForeground,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Sort by",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = libPalette.foreground,
                            )
                        }
                        when (headerTabId) {
                            "PLAYLISTS" -> {
                                val cKey = when (headerPlSort) {
                                    LibraryPlaylistSortOrder.NAME_ASC, LibraryPlaylistSortOrder.NAME_DESC -> "NAME"
                                    LibraryPlaylistSortOrder.DATE_CREATED_ASC, LibraryPlaylistSortOrder.DATE_CREATED_DESC -> "DATE_CREATED"
                                    LibraryPlaylistSortOrder.SONG_COUNT_ASC, LibraryPlaylistSortOrder.SONG_COUNT_DESC -> "SONG_COUNT"
                                }
                                val isA = headerPlSort.name.endsWith("_ASC")
                                fun resolvePl(key: String, a: Boolean) = when (key) {
                                    "NAME" -> if (a) LibraryPlaylistSortOrder.NAME_ASC else LibraryPlaylistSortOrder.NAME_DESC
                                    "DATE_CREATED" -> if (a) LibraryPlaylistSortOrder.DATE_CREATED_ASC else LibraryPlaylistSortOrder.DATE_CREATED_DESC
                                    else -> if (a) LibraryPlaylistSortOrder.SONG_COUNT_ASC else LibraryPlaylistSortOrder.SONG_COUNT_DESC
                                }
                                RhythmSortMenuContent(
                                    selectedKey = cKey,
                                    isAscending = isA,
                                    options = listOf(
                                        RhythmSortOption("NAME", context.getString(R.string.sort_name), RhythmIcons.SortByAlpha),
                                        RhythmSortOption("DATE_CREATED", context.getString(R.string.sort_date_created), RhythmIcons.DateRange),
                                        RhythmSortOption("SONG_COUNT", context.getString(R.string.sort_song_count), RhythmIcons.MusicNote),
                                    ),
                                    onKeySelected = { key ->
                                        headerToolsExpanded = false
                                        headerToolsPage = "ROOT"
                                        appSettings.setPlaylistSortOrder(resolvePl(key, isA).name)
                                    },
                                    onDirectionToggled = { a ->
                                        headerToolsExpanded = false
                                        headerToolsPage = "ROOT"
                                        appSettings.setPlaylistSortOrder(resolvePl(cKey, a).name)
                                    },
                                )
                            }
                            "EXPLORER" -> {
                                RhythmSortMenuContent(
                                    selectedKey = explorerSortOrder.key,
                                    isAscending = explorerSortOrder.ascending,
                                    options = listOf(
                                        RhythmSortOption("FILENAME", context.getString(R.string.library_sort_filename), RhythmIcons.Folder),
                                        RhythmSortOption("TITLE", context.getString(R.string.library_sort_title), RhythmIcons.SortByAlpha),
                                        RhythmSortOption("DATE_MODIFIED", context.getString(R.string.library_sort_date_modified), MaterialSymbolIcon("edit_calendar", filled = true)),
                                        RhythmSortOption("DATE_ADDED", context.getString(R.string.library_sort_date_added), RhythmIcons.DateRange),
                                        RhythmSortOption("TRACK_NUMBER", context.getString(R.string.sort_track_number), MaterialSymbolIcon("format_list_numbered")),
                                    ),
                                    onKeySelected = { key ->
                                        headerToolsExpanded = false
                                        headerToolsPage = "ROOT"
                                        appSettings.setExplorerSortOrder(ExplorerSortOrder.fromKey(key, explorerSortOrder.ascending).name)
                                    },
                                    onDirectionToggled = { a ->
                                        headerToolsExpanded = false
                                        headerToolsPage = "ROOT"
                                        appSettings.setExplorerSortOrder(ExplorerSortOrder.fromKey(explorerSortOrder.key, a).name)
                                    },
                                )
                            }
                            else -> {
                                val currentKey = when (sortOrder) {
                                    MusicViewModel.SortOrder.TITLE_ASC, MusicViewModel.SortOrder.TITLE_DESC -> "TITLE"
                                    MusicViewModel.SortOrder.ARTIST_ASC, MusicViewModel.SortOrder.ARTIST_DESC -> "ARTIST"
                                    MusicViewModel.SortOrder.ARTIST_YEAR_ASC, MusicViewModel.SortOrder.ARTIST_YEAR_DESC -> "ARTIST_YEAR"
                                    MusicViewModel.SortOrder.ALBUM_ASC, MusicViewModel.SortOrder.ALBUM_DESC -> "ALBUM"
                                    MusicViewModel.SortOrder.YEAR_ASC, MusicViewModel.SortOrder.YEAR_DESC -> "YEAR"
                                    MusicViewModel.SortOrder.DATE_ADDED_ASC, MusicViewModel.SortOrder.DATE_ADDED_DESC -> "DATE_ADDED"
                                    MusicViewModel.SortOrder.DATE_MODIFIED_ASC, MusicViewModel.SortOrder.DATE_MODIFIED_DESC -> "DATE_MODIFIED"
                                }
                                val isAscending = sortOrder.name.endsWith("_ASC")
                                fun resolveOrder(key: String, a: Boolean) = when (key) {
                                    "TITLE" -> if (a) MusicViewModel.SortOrder.TITLE_ASC else MusicViewModel.SortOrder.TITLE_DESC
                                    "ARTIST" -> if (a) MusicViewModel.SortOrder.ARTIST_ASC else MusicViewModel.SortOrder.ARTIST_DESC
                                    "ARTIST_YEAR" -> if (a) MusicViewModel.SortOrder.ARTIST_YEAR_ASC else MusicViewModel.SortOrder.ARTIST_YEAR_DESC
                                    "ALBUM" -> if (a) MusicViewModel.SortOrder.ALBUM_ASC else MusicViewModel.SortOrder.ALBUM_DESC
                                    "YEAR" -> if (a) MusicViewModel.SortOrder.YEAR_ASC else MusicViewModel.SortOrder.YEAR_DESC
                                    "DATE_ADDED" -> if (a) MusicViewModel.SortOrder.DATE_ADDED_ASC else MusicViewModel.SortOrder.DATE_ADDED_DESC
                                    "DATE_MODIFIED" -> if (a) MusicViewModel.SortOrder.DATE_MODIFIED_ASC else MusicViewModel.SortOrder.DATE_MODIFIED_DESC
                                    else -> MusicViewModel.SortOrder.TITLE_ASC
                                }
                                val sortOptions = listOf(
                                    RhythmSortOption("TITLE", context.getString(R.string.library_sort_title), RhythmIcons.SortByAlpha),
                                    RhythmSortOption("ARTIST", context.getString(R.string.library_sort_artist), RhythmIcons.ArtistFilled),
                                    RhythmSortOption("ALBUM", context.getString(R.string.library_sort_album), RhythmIcons.AlbumFilled),
                                    RhythmSortOption("YEAR", context.getString(R.string.metadata_year), RhythmIcons.CalendarMonth),
                                    RhythmSortOption("ARTIST_YEAR", context.getString(R.string.library_sort_artist_year), MaterialSymbolIcon("perm_contact_calendar", filled = true)),
                                    RhythmSortOption("DATE_ADDED", context.getString(R.string.library_sort_date_added), RhythmIcons.DateRange),
                                    RhythmSortOption("DATE_MODIFIED", context.getString(R.string.library_sort_date_modified), MaterialSymbolIcon("edit_calendar", filled = true)),
                                ).filter { !(headerTabId == "ALBUMS" && it.key == "ALBUM") }
                                RhythmSortMenuContent(
                                    selectedKey = currentKey,
                                    isAscending = isAscending,
                                    options = sortOptions,
                                    onKeySelected = { key ->
                                        headerToolsExpanded = false
                                        headerToolsPage = "ROOT"
                                        val next = resolveOrder(key, isAscending)
                                        if (sortOrder != next) musicViewModel.setSortOrder(next)
                                    },
                                    onDirectionToggled = { a ->
                                        headerToolsExpanded = false
                                        headerToolsPage = "ROOT"
                                        val next = resolveOrder(currentKey, a)
                                        if (sortOrder != next) musicViewModel.setSortOrder(next)
                                    },
                                )
                            }
                        }
                    }
                    else -> {
                        if (headerGridScale != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                        headerToolsPage = "VIEW"
                                    }
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(libPalette.foreground.copy(alpha = 0.08f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = MaterialSymbolIcon(LibraryGridScale.symbolName(headerGridScale), filled = true),
                                        contentDescription = null,
                                        tint = libPalette.foreground,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Layout",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = libPalette.foreground,
                                    )
                                    Text(
                                        text = currentLayoutLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = libPalette.mutedForeground,
                                    )
                                }
                                Icon(
                                    imageVector = MaterialSymbolIcon("chevron_right"),
                                    contentDescription = null,
                                    tint = libPalette.mutedForeground,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        if (showSortAction) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                        headerToolsPage = "SORT"
                                    }
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(libPalette.foreground.copy(alpha = 0.08f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = RhythmIcons.Sort,
                                        contentDescription = null,
                                        tint = libPalette.foreground,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Sort by",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = libPalette.foreground,
                                    )
                                    Text(
                                        text = if (
                                            (headerTabId == "PLAYLISTS" && headerPlSort.name.endsWith("_ASC")) ||
                                            (headerTabId == "EXPLORER" && explorerSortOrder.ascending) ||
                                            (headerTabId != "PLAYLISTS" && headerTabId != "EXPLORER" && sortOrder.name.endsWith("_ASC"))
                                        ) "Ascending" else "Descending",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = libPalette.mutedForeground,
                                    )
                                }
                                Icon(
                                    imageVector = MaterialSymbolIcon("chevron_right"),
                                    contentDescription = null,
                                    tint = libPalette.mutedForeground,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                    headerToolsExpanded = false
                                    headerToolsPage = "ROOT"
                                    onSettingsClick()
                                }
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(libPalette.foreground.copy(alpha = 0.08f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = RhythmIcons.Settings,
                                    contentDescription = null,
                                    tint = libPalette.foreground,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Text(
                                text = "Settings",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = libPalette.foreground,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
fun SingleCardSongsContent(
    songs: List<Song>,
    paginatedSongs: kotlinx.coroutines.flow.Flow<androidx.paging.PagingData<Song>>? = null,
    listState: LazyListState = rememberLazyListState(),
    albums: List<Album> = emptyList(),
    artists: List<Artist> = emptyList(),
    onSongClick: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onPlayNext: (Song) -> Unit = {},
    onToggleFavorite: ((Song) -> Unit)? = null,
    favoriteSongs: Set<String> = emptySet(),
    onGoToArtist: (Artist) -> Unit = {},
    onGoToAlbum: (Album) -> Unit = {},
    onShowSongInfo: (Song) -> Unit,
    onEditSong: ((Song) -> Unit)? = null,
    onAddToBlacklist: ((Song) -> Unit)? = null,
    onDeleteSong: ((Song) -> Unit)? = null,
    onPlayQueue: (List<Song>) -> Unit = { _ -> },
    onPlayQueueFromIndex: (List<Song>, Int) -> Unit = { _, _ -> },
    onShuffleQueue: (List<Song>) -> Unit = { _ -> },
    currentSong: Song? = null,
    isPlaying: Boolean = false,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback,
    isSelectionMode: Boolean = false,
    selectedSongIds: Set<String> = emptySet(),
    multiSelectionState: chromahub.rhythm.app.features.local.presentation.viewmodel.MultiSelectionStateHolder? = null,
    onSongLongPress: (Song) -> Unit = {},
    onSongSelectionToggle: (Song) -> Unit = {},
    onShowMultiSelectionSheet: () -> Unit = {},
    onRefreshClick: (() -> Unit)? = null,
    bottomPadding: androidx.compose.ui.unit.Dp = 0.dp,
    songMenuContent: (@Composable (song: Song, dismissMenu: () -> Unit) -> Unit)? = null,
    sortOrder: MusicViewModel.SortOrder = MusicViewModel.SortOrder.TITLE_ASC,
    emptyMessage: String? = null,
    emptySubtitle: String? = null,
    showEmptyRefresh: Boolean = true,
    isStreamingMode: Boolean = false,
    streamingDownloadedSongIds: Set<String> = emptySet(),
    streamingDownloadingSongIds: Set<String> = emptySet(),
    onStreamingToggleDownload: ((Song) -> Unit)? = null,
    unifiedLibraryEnabled: Boolean = false,
    streamingSongIds: Set<String> = emptySet(),
    filterKey: String = "All",
    headerContent: (@Composable () -> Unit)? = null
) {
    val context = LocalContext.current
    val appSettings = remember { AppSettings.getInstance(context) }
    val groupByAlbumArtist by appSettings.groupByAlbumArtist.collectAsState()
    val songSwipeEnabled by appSettings.gestureSongSwipeActionEnabled.collectAsState()
    val songSwipeAction by appSettings.gestureSongSwipeAction.collectAsState()
    val songShareHandler = LocalSongShareHandler.current
    
    val selectedSongs = multiSelectionState?.selectedSongs?.collectAsState()?.value ?: emptyList()
    var songForOverflow by remember { mutableStateOf<Song?>(null) }
    
    val isLoading = false
    val preparedSongs by rememberOffMain(emptyList<Song>(), songs) {
        songs.distinctBy { "${it.id}_${it.uri}" }
    }
    
    val splitArtistNames: (String) -> List<String> = remember {
        { artistName ->
            val libAppSettings = AppSettings.getInstance(context)
            chromahub.rhythm.app.util.ArtistSeparator.splitArtistNames(
                artistName = artistName,
                delimiters = libAppSettings.artistSeparatorDelimiters.value,
                enabled = libAppSettings.artistSeparatorEnabled.value
            )
        }
    }
    
    val audioQualityCache = remember { mutableMapOf<String, AudioQualityDetector.AudioQuality>() }
    
    suspend fun getAudioQuality(song: Song): AudioQualityDetector.AudioQuality {
        audioQualityCache[song.id]?.let { return it }
        
        return withContext(Dispatchers.IO) {
            try {
                val formatInfo = AudioFormatDetector.detectFormat(context, song.uri, song)

                val songBitrate = song.bitrate ?: 0
                val songSampleRate = song.sampleRate ?: 0
                val songChannels = song.channels ?: 0
                
                val bitrateKbps = if (songBitrate > 0) {
                    songBitrate / 1000
                } else if (formatInfo.bitrateKbps > 0) {
                    formatInfo.bitrateKbps
                } else {
                    0
                }
                
                val sampleRateHz = if (songSampleRate > 0) {
                    songSampleRate
                } else if (formatInfo.sampleRateHz > 0) {
                    formatInfo.sampleRateHz
                } else {
                    0
                }
                
                val channelCount = if (songChannels > 0) {
                    songChannels
                } else if (formatInfo.channelCount > 0) {
                    formatInfo.channelCount
                } else {
                    2
                }
                
                val codec = formatInfo.codec.ifEmpty { song.codec ?: "Unknown" }
                val bitDepth = formatInfo.bitDepth
                
                val quality = AudioQualityDetector.detectQuality(
                    codec = codec,
                    sampleRateHz = sampleRateHz,
                    bitrateKbps = bitrateKbps,
                    bitDepth = bitDepth,
                    channelCount = channelCount
                )
                
                audioQualityCache[song.id] = quality
                quality
            } catch (e: Exception) {
                android.util.Log.w("SongsTab", "Error detecting audio quality for ${song.title}: ${e.message}")
                AudioQualityDetector.AudioQuality(
                    qualityType = AudioQualityDetector.QualityType.UNKNOWN,
                    isLossless = false,
                    isDolby = false,
                    isDTS = false,
                    isHiRes = false,
                    qualityLabel = "Unknown",
                    qualityDescription = "Quality could not be determined",
                    bitDepthEstimate = 0,
                    category = "Unknown"
                )
            }
        }
    }
    
    if (isLoading && preparedSongs.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ContentLoadingIndicator(
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = context.getString(R.string.library_loading_songs),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    if (preparedSongs.isEmpty()) {
        EmptyState(
            message = emptyMessage ?: context.getString(R.string.library_no_songs),
            subtitle = emptySubtitle ?: context.getString(R.string.library_start_collection),
            icon = RhythmIcons.Music.Song,
            onRefresh = if (showEmptyRefresh) onRefreshClick else null
        )
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            val canScroll by remember(listState) {
                derivedStateOf { listState.shouldShowScrollbar() }
            }
            val animatedEndPadding = 16.dp
            chromahub.rhythm.app.shared.presentation.components.common.KeepUnscrolledListAtTop(
                listState = listState,
                rows = preparedSongs
            )
            val dragToSelectState = chromahub.rhythm.app.shared.presentation.components.common.rememberDragToSelectState<Song>()
            var dragBaselineIds by remember { mutableStateOf(selectedSongIds) }
            LaunchedEffect(selectedSongIds, dragToSelectState.isPointerDown) {
                if (!dragToSelectState.isPointerDown) {
                    dragBaselineIds = selectedSongIds
                }
            }

            Column(modifier = Modifier.fillMaxSize()) {
                if (headerContent != null) {
                    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp)) {
                        headerContent()
                    }
                }
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .let { m ->
                        if (multiSelectionState != null) {
                            m.dragToSelect(
                                listState = listState,
                                state = dragToSelectState,
                                itemCount = preparedSongs.size,
                                itemAt = { idx -> preparedSongs.getOrNull(idx) },
                                onDragRange = { range, select ->
                                    multiSelectionState.applyDragRange(
                                        items = preparedSongs,
                                        range = range,
                                        select = select,
                                        baselineIds = dragBaselineIds
                                    )
                                }
                            )
                        } else m
                    },
                contentPadding = PaddingValues(
                    start = 6.dp,
                    end = animatedEndPadding,
                    top = 6.dp,
                    bottom = bottomPadding + 84.dp
                ),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                itemsIndexed(
                    items = preparedSongs,
                    key = { _, song -> "song_${filterKey}_${song.id}_${song.uri}" },
                    contentType = { _, _ -> "song" }
                ) { index, song ->
                    AnimateIn {
                        val isSelected = selectedSongIds.contains(song.id)
                        val selectionIndex = multiSelectionState?.getSelectionIndex(song.id)
                        val rowShape = groupedLibraryItemShape(index, preparedSongs.size)
                        
                        chromahub.rhythm.app.shared.presentation.components.common.SwipeToQueueBox(
                            onSwipe = if (!isSelectionMode && songSwipeEnabled) {
                                {
                                    when (songSwipeAction) {
                                        SongSwipeAction.ADD_TO_QUEUE -> onAddToQueue(song)
                                        SongSwipeAction.PLAY_NEXT -> onPlayNext(song)
                                        SongSwipeAction.TOGGLE_FAVORITE -> onToggleFavorite?.invoke(song)
                                        SongSwipeAction.ADD_TO_PLAYLIST -> onAddToPlaylist(song)
                                        SongSwipeAction.SHOW_SONG_INFO -> onShowSongInfo(song)
                                        SongSwipeAction.SHARE -> {
                                            val request = SongShareRequest(song = song)
                                            if (songShareHandler != null) {
                                                songShareHandler(request)
                                            } else {
                                                shareSongAudioFile(context, song)
                                            }
                                        }
                                    }
                                }
                            } else null,
                            icon = songSwipeAction.icon(),
                            shape = rowShape
                        ) { swipeModifier ->
                        Box(
                            modifier = swipeModifier.animateItem(
                                fadeInSpec = tween(durationMillis = 220),
                                placementSpec = spring(dampingRatio = 0.84f, stiffness = 480f),
                                fadeOutSpec = tween(durationMillis = 160),
                            )
                        ) {
                        LibrarySongItemWrapper(
                            song = song,
                            onClick = {
                                if (isSelectionMode) {
                                    onSongSelectionToggle(song)
                                } else {
                                    val songIndex = preparedSongs.indexOf(song)
                                    if (songIndex >= 0) {
                                        onPlayQueueFromIndex(preparedSongs, songIndex)
                                    } else {
                                        onSongClick(song)
                                    }
                                }
                            },
                            onMoreClick = { onAddToPlaylist(song) },
                            onAddToQueue = { onAddToQueue(song) },
                            onPlayNext = { onPlayNext(song) },
                            onToggleFavorite = onToggleFavorite?.let { fn -> { fn(song) } },
                            isFavorite = favoriteSongs.contains(song.id),
                            onGoToArtist = { 
                                val artist = if (groupByAlbumArtist) {
                                    val explicitAlbumArtist = song.albumArtist?.trim().orEmpty()
                                    val songArtistNames = if (explicitAlbumArtist.isNotBlank() && !explicitAlbumArtist.equals("<unknown>", ignoreCase = true)) {
                                        splitArtistNames(explicitAlbumArtist)
                                    } else {
                                        splitArtistNames(song.artist)
                                    }
                                    songArtistNames.firstNotNullOfOrNull { name ->
                                        artists.find { it.name.equals(name, ignoreCase = true) }
                                    } ?: songArtistNames.firstOrNull()?.trim()?.takeIf { it.isNotBlank() }?.let { name ->
                                        Artist(id = name, name = name)
                                    }
                                } else {
                                    val songArtistNames = splitArtistNames(song.artist)
                                    songArtistNames.firstNotNullOfOrNull { name ->
                                        artists.find { it.name.equals(name, ignoreCase = true) }
                                    } ?: songArtistNames.firstOrNull()?.trim()?.takeIf { it.isNotBlank() }?.let { name ->
                                        Artist(id = name, name = name)
                                    }
                                }
                                val resolvedArtist = artist ?: song.artist.trim().takeIf { it.isNotBlank() }?.let { Artist(id = it, name = it) }
                                resolvedArtist?.let { onGoToArtist(it) }
                            },
                            onGoToAlbum = {
                                val album = albums.findAlbumForSong(song)
                                    ?: song.album.trim().takeIf { it.isNotBlank() }?.let { albumTitle ->
                                        Album(
                                            id = song.albumId.ifBlank { "unknown_$albumTitle" },
                                            title = albumTitle,
                                            artist = song.albumArtist?.takeIf { it.isNotBlank() } ?: song.artist,
                                            artworkUri = song.artworkUri
                                        )
                                    }
                                album?.let { onGoToAlbum(it) }
                            },
                            onShowSongInfo = { onShowSongInfo(song) },
                            onAddToBlacklist = onAddToBlacklist?.let { fn -> { fn(song) } },
                            onDeleteSong = onDeleteSong?.let { fn -> { fn(song) } },
                            currentSong = currentSong,
                            isPlaying = isPlaying,
                            haptics = haptics,
                            itemShape = rowShape,
                            isSelected = isSelected,
                            isSelectionMode = isSelectionMode,
                            selectionIndex = selectionIndex,
                            onLongPress = {
                                val nextSelected = !isSelected
                                dragBaselineIds = if (nextSelected) selectedSongIds + song.id else selectedSongIds - song.id
                                onSongLongPress(song)
                                dragToSelectState.onItemLongPressed(index, song, nextSelected)
                            },
                            customMenuContent = songMenuContent?.let { menuBuilder ->
                                { dismissMenu -> menuBuilder(song, dismissMenu) }
                            },
                            isDownloaded = (isStreamingMode || (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingSong(song, streamingSongIds))) && streamingDownloadedSongIds.contains(song.id),
                            isDownloading = (isStreamingMode || (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingSong(song, streamingSongIds))) && streamingDownloadingSongIds.contains(song.id),
                            onToggleDownload = if (isStreamingMode || (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingSong(song, streamingSongIds))) ({ onStreamingToggleDownload?.invoke(song) }) else null,
                            onOverflowClick = { songForOverflow = song }
                        )
                        }
                        }
                    }
                }
            }
            }

            val songFastScrollLabelProvider = remember(preparedSongs, sortOrder) {
                { index: Int ->
                    songFastScrollLabel(
                        song = preparedSongs.getOrNull(index),
                        sortOrder = sortOrder
                    )
                }
            }

            ExpressiveScrollBar(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 4.dp, top = 16.dp, bottom = bottomPadding + 16.dp),
                listState = listState,
                visible = canScroll,
                dragLabelProvider = songFastScrollLabelProvider
            )
        }
    }

    songForOverflow?.let { targetSong ->
        val targetIsStreaming = isStreamingMode || (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingSong(targetSong, streamingSongIds))
        SongOverflowBottomSheet(
            song = targetSong,
            onDismiss = { songForOverflow = null },
            onPlay = {
                val songIndex = preparedSongs.indexOfFirst { it.id == targetSong.id }
                if (songIndex >= 0) {
                    onPlayQueueFromIndex(preparedSongs, songIndex)
                } else {
                    onSongClick(targetSong)
                }
            },
            onPlayNext = { onPlayNext(targetSong) },
            onAddToQueue = { onAddToQueue(targetSong) },
            isFavorite = favoriteSongs.contains(targetSong.id),
            onToggleFavorite = onToggleFavorite?.let { fn -> { fn(targetSong) } },
            onAddToPlaylist = { onAddToPlaylist(targetSong) },
            onGoToAlbum = {
                val album = albums.findAlbumForSong(targetSong)
                    ?: targetSong.album.trim().takeIf { it.isNotBlank() }?.let { albumTitle ->
                        Album(
                            id = targetSong.albumId.ifBlank { "unknown_$albumTitle" },
                            title = albumTitle,
                            artist = targetSong.albumArtist?.takeIf { it.isNotBlank() } ?: targetSong.artist,
                            artworkUri = targetSong.artworkUri
                        )
                    }
                album?.let { onGoToAlbum(it) }
            },
            onGoToArtist = {
                val artist = if (groupByAlbumArtist) {
                    val explicitAlbumArtist = targetSong.albumArtist?.trim().orEmpty()
                    val songArtistNames = if (explicitAlbumArtist.isNotBlank() && !explicitAlbumArtist.equals("<unknown>", ignoreCase = true)) {
                        splitArtistNames(explicitAlbumArtist)
                    } else {
                        splitArtistNames(targetSong.artist)
                    }
                    songArtistNames.firstNotNullOfOrNull { name ->
                        artists.find { it.name.equals(name, ignoreCase = true) }
                    } ?: songArtistNames.firstOrNull()?.trim()?.takeIf { it.isNotBlank() }?.let { name ->
                        Artist(id = name, name = name)
                    }
                } else {
                    val songArtistNames = splitArtistNames(targetSong.artist)
                    songArtistNames.firstNotNullOfOrNull { name ->
                        artists.find { it.name.equals(name, ignoreCase = true) }
                    } ?: songArtistNames.firstOrNull()?.trim()?.takeIf { it.isNotBlank() }?.let { name ->
                        Artist(id = name, name = name)
                    }
                }
                val resolvedArtist = artist ?: targetSong.artist.trim().takeIf { it.isNotBlank() }?.let { Artist(id = it, name = it) }
                resolvedArtist?.let { onGoToArtist(it) }
            },
            onShowSongInfo = { onShowSongInfo(targetSong) },
            onEditSong = if (!targetIsStreaming) onEditSong?.let { fn -> { fn(targetSong) } } else null,
            onAddToBlacklist = if (!targetIsStreaming) onAddToBlacklist?.let { fn -> { fn(targetSong) } } else null,
            onDeleteSong = if (!targetIsStreaming) onDeleteSong?.let { fn -> { fn(targetSong) } } else null,
            isDownloaded = targetIsStreaming && streamingDownloadedSongIds.contains(targetSong.id),
            isDownloading = targetIsStreaming && streamingDownloadingSongIds.contains(targetSong.id),
            onToggleDownload = if (targetIsStreaming) ({ onStreamingToggleDownload?.invoke(targetSong) }) else null,
            isStreaming = targetIsStreaming
        )
    }
}

@Composable
fun SingleCardPlaylistsContent(
    playlists: List<Playlist>,
    onPlaylistClick: (Playlist) -> Unit,
    listState: LazyListState = rememberLazyListState(),
    gridState: LazyGridState = rememberLazyGridState(),
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback,
    onCreatePlaylist: (() -> Unit)? = null,
    onImportPlaylist: (() -> Unit)? = null,
    onExportPlaylists: (() -> Unit)? = null,
    appSettings: AppSettings,
    onRefreshClick: (() -> Unit)? = null,
    bottomPadding: androidx.compose.ui.unit.Dp = 0.dp,
    downloadedSongIds: Set<String> = emptySet()
) {
    val context = LocalContext.current
    val playlistViewType by appSettings.playlistViewType.collectAsState()
    val playlistGridColumns by appSettings.playlistGridColumns.collectAsState()
    val playlistSortOrderString by appSettings.playlistSortOrder.collectAsState()
    val playlistSortOrder = try {
        LibraryPlaylistSortOrder.valueOf(playlistSortOrderString)
    } catch (e: Exception) {
        LibraryPlaylistSortOrder.NAME_ASC
    }
    
    val defaultPlaylistsEnabled by appSettings.defaultPlaylistsEnabled.collectAsState()
    val showLikedInPlaylists by appSettings.showLikedInPlaylists.collectAsState()
    val smartPlaylistRecentlyAdded by appSettings.smartPlaylistRecentlyAdded.collectAsState()
    val smartPlaylistMostPlayed by appSettings.smartPlaylistMostPlayed.collectAsState()
    val smartPlaylistOnRepeat by appSettings.smartPlaylistOnRepeat.collectAsState()
    val smartPlaylistForgottenFavorites by appSettings.smartPlaylistForgottenFavorites.collectAsState()
    val smartPlaylistRecentlyPlayed by appSettings.smartPlaylistRecentlyPlayed.collectAsState()
    
    var isLoading by remember { mutableStateOf(playlists.isEmpty()) }
    var preparedPlaylists by remember { mutableStateOf<List<Playlist>>(emptyList()) }
    
    LaunchedEffect(
        playlists,
        playlistSortOrder,
        defaultPlaylistsEnabled,
        showLikedInPlaylists,
        smartPlaylistRecentlyAdded,
        smartPlaylistMostPlayed,
        smartPlaylistOnRepeat,
        smartPlaylistForgottenFavorites,
        smartPlaylistRecentlyPlayed
    ) {
        preparedPlaylists = withContext(Dispatchers.Default) {
            val activeDefaultIds = mutableSetOf<String>()
            if (showLikedInPlaylists) activeDefaultIds.add("1")
            if (defaultPlaylistsEnabled) {
                if (smartPlaylistRecentlyAdded) activeDefaultIds.add("2")
                if (smartPlaylistMostPlayed) activeDefaultIds.add("3")
                if (smartPlaylistOnRepeat) activeDefaultIds.add("4")
                if (smartPlaylistForgottenFavorites) activeDefaultIds.add("5")
                if (smartPlaylistRecentlyPlayed) activeDefaultIds.add("6")
            }
            val baseList = playlists.distinctBy { it.id }.filter {
                it.id !in Playlist.DEFAULT_PLAYLIST_IDS || activeDefaultIds.contains(it.id)
            }
            when (playlistSortOrder) {
                LibraryPlaylistSortOrder.NAME_ASC -> baseList.sortedBy { it.name.lowercase() }
                LibraryPlaylistSortOrder.NAME_DESC -> baseList.sortedByDescending { it.name.lowercase() }
                LibraryPlaylistSortOrder.DATE_CREATED_ASC -> baseList.sortedBy { it.dateCreated }
                LibraryPlaylistSortOrder.DATE_CREATED_DESC -> baseList.sortedByDescending { it.dateCreated }
                LibraryPlaylistSortOrder.SONG_COUNT_ASC -> baseList.sortedBy { it.songs.size }
                LibraryPlaylistSortOrder.SONG_COUNT_DESC -> baseList.sortedByDescending { it.songs.size }
            }
        }
        isLoading = false
    }
    
    if (isLoading && preparedPlaylists.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ContentLoadingIndicator(
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = context.getString(R.string.library_loading_playlists),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    if (preparedPlaylists.isEmpty()) {
        EmptyState(
            message = context.getString(R.string.library_no_playlists_yet),
            subtitle = context.getString(R.string.library_no_playlists_yet_desc),
            icon = RhythmIcons.Music.Playlist,
            catMood = OxytocinCatMood.BOX,
            onRefresh = onRefreshClick
        )
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            val canScroll by remember(listState, gridState, playlistViewType) {
                derivedStateOf {
                    if (playlistViewType == PlaylistViewType.GRID) gridState.shouldShowScrollbar()
                    else listState.shouldShowScrollbar()
                }
            }
            val animatedEndPadding = 16.dp

            val playlistFastScrollLabelProvider = remember(preparedPlaylists, playlistSortOrder) {
                { index: Int ->
                    playlistFastScrollLabel(
                        playlist = preparedPlaylists.getOrNull(index),
                        sortOrder = playlistSortOrder
                    )
                }
            }

            if (playlistViewType == PlaylistViewType.GRID) {
                val columnsCount = LibraryGridScale.sanitizeColumns(playlistGridColumns)
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(columnsCount),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = animatedEndPadding,
                        top = 16.dp,
                        bottom = bottomPadding + 80.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(if (columnsCount >= 3) 6.dp else 4.dp),
                    verticalArrangement = Arrangement.spacedBy(if (columnsCount >= 3) 6.dp else 4.dp)
                ) {
                    itemsIndexed(
                        items = preparedPlaylists,
                        key = { _, item -> item.id },
                        contentType = { _, _ -> "playlist" }
                    ) { index, playlist ->
                        AnimateIn {
                            val shape = getLibraryResponsiveGridItemShape(index, preparedPlaylists.size, columnsCount)
                            PlaylistGridItem(
                                playlist = playlist,
                                onClick = { onPlaylistClick(playlist) },
                                haptics = haptics,
                                shape = shape,
                                downloadedSongIds = downloadedSongIds,
                                columnsCount = columnsCount
                            )
                        }
                    }
                }

                ExpressiveScrollBar(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 4.dp, top = 16.dp, bottom = bottomPadding + 16.dp),
                    gridState = gridState,
                    visible = canScroll,
                    dragLabelProvider = playlistFastScrollLabelProvider
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = animatedEndPadding,
                        top = 16.dp,
                        bottom = bottomPadding + 80.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {

                    itemsIndexed(
                        items = preparedPlaylists,
                        key = { _, playlist -> playlist.id },
                        contentType = { _, _ -> "playlist" }
                    ) { index, playlist ->
                        AnimateIn {
                            PlaylistItem(
                                playlist = playlist,
                                onClick = { onPlaylistClick(playlist) },
                                haptics = haptics,
                                itemShape = groupedLibraryItemShape(index, preparedPlaylists.size),
                                downloadedSongIds = downloadedSongIds
                            )
                        }
                    }
                }

                ExpressiveScrollBar(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 4.dp, top = 16.dp, bottom = bottomPadding + 16.dp),
                    listState = listState,
                    visible = canScroll,
                    dragLabelProvider = playlistFastScrollLabelProvider
                )
            }
        }
    }
}

@Composable
fun SingleCardAlbumsContent(
    albums: List<Album>,
    onAlbumClick: (Album) -> Unit,
    listState: LazyListState = rememberLazyListState(),
    gridState: LazyGridState = rememberLazyGridState(),
    onSongClick: (Song) -> Unit,
    onAlbumBottomSheetClick: (Album) -> Unit = {},
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback,
    appSettings: AppSettings,
    onPlayQueue: (List<Song>) -> Unit = { _ -> },
    onShuffleQueue: (List<Song>) -> Unit = { _ -> },
    onRefreshClick: (() -> Unit)? = null,
    bottomPadding: androidx.compose.ui.unit.Dp = 0.dp,
    sortOrder: MusicViewModel.SortOrder = MusicViewModel.SortOrder.TITLE_ASC
) {
    val context = LocalContext.current
    val albumViewType by appSettings.albumViewType.collectAsState()
    val albumGridColumns by appSettings.albumGridColumns.collectAsState()

    var isLoading by remember { mutableStateOf(albums.isEmpty()) }
    var preparedAlbums by remember { mutableStateOf(albums) }
    
    LaunchedEffect(albums) {
        preparedAlbums = withContext(Dispatchers.Default) {
            albums.distinctBy { it.id }
        }
        isLoading = false
    }
    
    if (isLoading && preparedAlbums.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ContentLoadingIndicator(
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = context.getString(R.string.library_loading_albums),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    if (preparedAlbums.isEmpty()) {
        EmptyState(
            message = context.getString(R.string.library_no_albums_yet),
            subtitle = context.getString(R.string.library_no_albums_yet_desc),
            icon = RhythmIcons.Music.Album,
            onRefresh = onRefreshClick
        )
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            val canScroll by remember(listState, gridState, albumViewType) {
                derivedStateOf {
                    if (albumViewType == AlbumViewType.GRID) gridState.shouldShowScrollbar()
                    else listState.shouldShowScrollbar()
                }
            }
            val animatedEndPadding = 16.dp

            val albumFastScrollLabelProvider = remember(preparedAlbums, sortOrder) {
                { index: Int ->
                    albumFastScrollLabel(
                        album = preparedAlbums.getOrNull(index),
                        sortOrder = sortOrder
                    )
                }
            }

            if (albumViewType == AlbumViewType.GRID) {
                val columnsCount = LibraryGridScale.sanitizeColumns(albumGridColumns)
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(columnsCount),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = animatedEndPadding,
                        top = 16.dp,
                        bottom = bottomPadding + 80.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(if (columnsCount >= 3) 6.dp else 4.dp),
                    verticalArrangement = Arrangement.spacedBy(if (columnsCount >= 3) 6.dp else 4.dp)
                ) {
                    itemsIndexed(
                        items = preparedAlbums,
                        key = { _, item -> item.id },
                        contentType = { _, _ -> "album" }
                    ) { index, album ->
                        AnimateIn {
                            val shape = getLibraryResponsiveGridItemShape(index, preparedAlbums.size, columnsCount)
                            AlbumGridItem(
                                album = album,
                                onClick = { onAlbumBottomSheetClick(album) },
                                onPlayClick = { onAlbumClick(album) },
                                haptics = haptics,
                                shape = shape,
                                columnsCount = columnsCount
                            )
                        }
                    }
                }

                ExpressiveScrollBar(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 4.dp, top = 16.dp, bottom = bottomPadding + 16.dp),
                    gridState = gridState,
                    visible = canScroll,
                    dragLabelProvider = albumFastScrollLabelProvider
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = animatedEndPadding,
                        top = 16.dp,
                        bottom = bottomPadding + 80.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {

                    itemsIndexed(
                        items = preparedAlbums,
                        key = { _, album -> album.id },
                        contentType = { _, _ -> "album" }
                    ) { index, album ->
                        AnimateIn {
                            LibraryAlbumItem(
                                album = album,
                                onClick = { onAlbumBottomSheetClick(album) },
                                onPlayClick = { onAlbumClick(album) },
                                haptics = haptics,
                                itemShape = groupedLibraryItemShape(index, preparedAlbums.size)
                            )
                        }
                    }
                }

                ExpressiveScrollBar(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 4.dp, top = 16.dp, bottom = bottomPadding + 16.dp),
                    listState = listState,
                    visible = canScroll,
                    dragLabelProvider = albumFastScrollLabelProvider
                )
            }
        }
    }
}


@Composable
@Deprecated("Use SingleCardPlaylistsContent instead")
fun PlaylistsTab(
    playlists: List<Playlist>,
    onPlaylistClick: (Playlist) -> Unit,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback
) {
    val context = LocalContext.current
    if (playlists.isEmpty()) {
        EmptyState(
            message = context.getString(R.string.library_no_playlists_yet),
            subtitle = context.getString(R.string.library_no_playlists_yet_desc),
            icon = RhythmIcons.Music.Playlist,
            catMood = OxytocinCatMood.BOX
        )
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.Transparent
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 12.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(44.dp),
                        shape = rememberExpressiveShapeFor(ExpressiveShapeTarget.PLAYER_CONTROLS),
                        color = MaterialTheme.colorScheme.primary,
                        shadowElevation = 0.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = RhythmIcons.PlaylistFilled,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column {
                        Text(
                            text = context.getString(R.string.library_your_playlists),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Text(
                            text = "${playlists.size} ${if (playlists.size == 1) "playlist" else "playlists"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Surface(
                        modifier = Modifier
                            .height(2.dp)
                            .width(60.dp),
                        shape = RoundedCornerShape(1.dp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.3f)
                    ) {}
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(
                        top = 8.dp,
                        bottom = 16.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    items(
                        items = playlists,
                        key = { it.id }
                    ) { playlist ->
                        AnimateIn {
                            PlaylistItem(
                                playlist = playlist,
                                onClick = { onPlaylistClick(playlist) },
                                haptics = haptics
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AlbumsTab(
    albums: List<Album>,
    onAlbumClick: (Album) -> Unit,
    onSongClick: (Song) -> Unit,
    onAlbumBottomSheetClick: (Album) -> Unit = {},
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback
) {
    val context = LocalContext.current
    val appSettings = remember { AppSettings.getInstance(context) }
    val albumViewType by appSettings.albumViewType.collectAsState()
    val albumGridColumns by appSettings.albumGridColumns.collectAsState()

    if (albums.isEmpty()) {
        EmptyState(
            message = context.getString(R.string.library_no_albums_yet),
            subtitle = context.getString(R.string.library_no_albums_yet_desc),
            icon = RhythmIcons.Music.Album
        )
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.Transparent
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(20.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(48.dp),
                        shape = rememberExpressiveShapeFor(ExpressiveShapeTarget.PLAYER_CONTROLS),
                        color = MaterialTheme.colorScheme.primary,
                        shadowElevation = 0.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = RhythmIcons.Music.Album,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column {
                        Text(
                            text = context.getString(R.string.library_your_albums),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "${albums.size} ${if (albums.size == 1) "album" else "albums"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    val legacyAlbumScale = LibraryGridScale.fromViewTypeAndColumns(
                        isGrid = albumViewType == AlbumViewType.GRID,
                        columns = albumGridColumns
                    )
                    FilledIconButton(
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                            val nextScale = legacyAlbumScale.next()
                            if (nextScale.isGrid) {
                                appSettings.setAlbumViewType(AlbumViewType.GRID)
                                appSettings.setAlbumGridColumns(nextScale.columns)
                            } else {
                                appSettings.setAlbumViewType(AlbumViewType.LIST)
                            }
                        },
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = MaterialSymbolIcon(LibraryGridScale.symbolName(legacyAlbumScale), filled = true),
                            contentDescription = stringResource(R.string.cd_toggle_view_type),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Surface(
                        modifier = Modifier
                            .height(2.dp)
                            .width(60.dp),
                        shape = RoundedCornerShape(1.dp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.3f)
                    ) {}
                }
            }

            val uniqueAlbums = remember(albums) { albums.distinctBy { it.id } }
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (albumViewType == AlbumViewType.GRID) {
                    AlbumsGrid(
                        albums = uniqueAlbums,
                        onAlbumClick = { album ->
                            onAlbumBottomSheetClick(album)
                        },
                        onAlbumPlay = onAlbumClick,
                        onSongClick = onSongClick,
                        haptics = haptics,
                        columnsCount = albumGridColumns
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            top = 8.dp,
                            bottom = 16.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        items(
                            items = uniqueAlbums,
                            key = { it.id }
                        ) { album ->
                            AnimateIn {
                                LibraryAlbumItem(
                                    album = album,
                                    onClick = { onAlbumBottomSheetClick(album) },
                                    onPlayClick = {
                                        onAlbumClick(album)
                                    },
                                    haptics = haptics
                                )
                            }
                        }
                    }
                }
            }
        }
    }
                    }


@Composable
fun LibrarySongItem(
    song: Song,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    onAddToQueue: () -> Unit,
    onPlayNext: () -> Unit = {},
    onToggleFavorite: (() -> Unit)? = null,
    isFavorite: Boolean = false,
    onGoToArtist: () -> Unit = {},
    onGoToAlbum: () -> Unit = {},
    onShowSongInfo: () -> Unit,
    onAddToBlacklist: (() -> Unit)? = null,
    onDeleteSong: (() -> Unit)? = null,
    currentSong: Song? = null,
    isPlaying: Boolean = false,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback,
    isSelected: Boolean = false,
    isSelectionMode: Boolean = false,
    selectionIndex: Int? = null,
    onLongPress: () -> Unit = {},
    customMenuContent: (@Composable (dismissMenu: () -> Unit) -> Unit)? = null,
    isDownloaded: Boolean = false,
    isDownloading: Boolean = false,
    onToggleDownload: (() -> Unit)? = null,
    onOverflowClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var showDropdown by remember { mutableStateOf(false) }
    val isCurrentSong = currentSong?.id == song.id
    val palette = InfinityTokens.palette()
    val titleColor by animateColorAsState(
        targetValue = if (isCurrentSong) palette.accent else palette.foreground,
        animationSpec = InfinityMotion.fastTween(),
        label = "titleColor"
    )
    val supportingColor = palette.mutedForeground
    val overflowInteraction = remember { MutableInteractionSource() }
    val subtitleText = remember(song.artist, song.album) {
        if (song.album.isNotBlank() && !song.album.equals(song.title, ignoreCase = true)) {
            "${song.artist} · ${song.album}"
        } else {
            song.artist
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Smooth sliding circular selection badge in multi-select mode
        AnimatedVisibility(
            visible = isSelectionMode,
            enter = expandHorizontally(InfinityMotion.tactileSpring()) + fadeIn(InfinityMotion.fastTween()),
            exit = shrinkHorizontally(InfinityMotion.fastTween()) + fadeOut(InfinityMotion.fastTween()),
        ) {
            Box(
                modifier = Modifier
                    .padding(end = 12.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) palette.accent else Color.Transparent, CircleShape)
                    .border(
                        width = if (isSelected) 0.dp else 1.5.dp,
                        color = if (isSelected) Color.Transparent else palette.mutedForeground.copy(alpha = 0.5f),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    if (selectionIndex != null && selectionIndex >= 0) {
                        Text(
                            text = "${selectionIndex + 1}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (palette.isDark) Color(0xFF101218) else Color.White
                        )
                    } else {
                        Icon(
                            imageVector = MaterialSymbolIcon("check", filled = true),
                            contentDescription = stringResource(R.string.streaming_selected),
                            tint = if (palette.isDark) Color(0xFF101218) else Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }

        // Clean borderless 48dp rounded-10dp cover art (no outline ring)
        Box(
            modifier = Modifier
                .padding(end = 13.dp)
                .size(48.dp)
                .clip(RoundedCornerShape(10.dp))
        ) {
            M3ImageUtils.TrackImage(
                imageUrl = song.artworkUri,
                trackName = song.title,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxSize(),
                applyExpressiveShape = false
            )

            if (isCurrentSong && isPlaying && !isSelected) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color.Black.copy(alpha = 0.42f)),
                    contentAlignment = Alignment.Center
                ) {
                    PlayingEqIcon(
                        modifier = Modifier.size(width = 14.dp, height = 12.dp),
                        color = Color.White,
                        isPlaying = isPlaying,
                        bars = 3
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 6.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = song.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    letterSpacing = (-0.15).sp
                ),
                fontWeight = if (isCurrentSong) FontWeight.SemiBold else FontWeight.Medium,
                color = titleColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isDownloaded) {
                    Icon(
                        imageVector = MaterialSymbolIcon("download_for_offline", filled = true),
                        contentDescription = stringResource(R.string.streaming_downloaded),
                        tint = palette.accent,
                        modifier = Modifier.size(13.dp)
                    )
                } else if (isDownloading) {
                    val infiniteTransition = rememberInfiniteTransition(label = "downloadIconTransition")
                    val rotation by infiniteTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = 360f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 1500, easing = LinearEasing),
                            repeatMode = RepeatMode.Restart
                        ),
                        label = "downloadIconRotation"
                    )
                    Icon(
                        imageVector = MaterialSymbolIcon("sync"),
                        contentDescription = stringResource(R.string.streaming_downloading),
                        tint = palette.accent,
                        modifier = Modifier
                            .size(13.dp)
                            .graphicsLayer { rotationZ = rotation }
                    )
                }
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Normal
                    ),
                    color = supportingColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (!isSelectionMode) {
            Box {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .infinityPress(interactionSource = overflowInteraction, pressedScale = 0.86f)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = overflowInteraction,
                            indication = null,
                        ) {
                            HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                            if (onOverflowClick != null) {
                                onOverflowClick()
                            } else {
                                showDropdown = true
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = RhythmIcons.More,
                        contentDescription = stringResource(R.string.content_desc_more_options),
                        tint = palette.mutedForeground.copy(alpha = 0.56f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (onOverflowClick == null) {
                    DropdownMenu(
                        expanded = showDropdown,
                        onDismissRequest = {
                            HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                            showDropdown = false
                        },
                        containerColor = palette.fallbackSheet,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .widthIn(min = 220.dp)
                            .padding(4.dp),
                        shape = RoundedCornerShape(22.dp)
                    ) {
                        if (customMenuContent != null) {
                            customMenuContent {
                                HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                showDropdown = false
                            }
                        } else {
                            RhythmSongMenuContent(
                                song = song,
                                onPlayNext = {
                                    HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                    showDropdown = false
                                    onPlayNext()
                                },
                                onAddToQueue = {
                                    HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                    showDropdown = false
                                    onAddToQueue()
                                },
                                isFavorite = isFavorite,
                                onToggleFavorite = onToggleFavorite?.let { action ->
                                    {
                                        HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                        showDropdown = false
                                        action()
                                    }
                                },
                                isDownloaded = isDownloaded,
                                isDownloading = isDownloading,
                                onToggleDownload = onToggleDownload?.let { action ->
                                    {
                                        HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                        showDropdown = false
                                        action()
                                    }
                                },
                                onAddToPlaylist = {
                                    HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                    showDropdown = false
                                    onMoreClick()
                                },
                                onShowSongInfo = {
                                    HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                    showDropdown = false
                                    onShowSongInfo()
                                },
                                onAddToBlacklist = onAddToBlacklist?.let { action ->
                                    {
                                        HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                        showDropdown = false
                                        action()
                                    }
                                },
                                onDeleteSong = onDeleteSong?.let { action ->
                                    {
                                        HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                        showDropdown = false
                                        action()
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LibrarySongItemWrapper(
    song: Song,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    onAddToQueue: () -> Unit,
    onPlayNext: () -> Unit = {},
    onToggleFavorite: (() -> Unit)? = null,
    isFavorite: Boolean = false,
    onGoToArtist: () -> Unit = {},
    onGoToAlbum: () -> Unit = {},
    onShowSongInfo: () -> Unit,
    onAddToBlacklist: (() -> Unit)? = null,
    onDeleteSong: (() -> Unit)? = null,
    currentSong: Song? = null,
    isPlaying: Boolean = false,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback,
    itemShape: RoundedCornerShape = RoundedCornerShape(20.dp),
    horizontalPadding: androidx.compose.ui.unit.Dp = 0.dp,
    isSelected: Boolean = false,
    isSelectionMode: Boolean = false,
    selectionIndex: Int? = null,
    onLongPress: () -> Unit = {},
    customMenuContent: (@Composable (dismissMenu: () -> Unit) -> Unit)? = null,
    isDownloaded: Boolean = false,
    isDownloading: Boolean = false,
    onToggleDownload: (() -> Unit)? = null,
    onOverflowClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val isCurrentSong = currentSong?.id == song.id
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val palette = InfinityTokens.palette()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.982f else 1f,
        animationSpec = InfinityMotion.pressSpring(),
        label = "song_row_press_scale"
    )
    val pressWash = if (palette.isDark) Color.White.copy(alpha = 0.045f) else Color(0xFF101218).copy(alpha = 0.04f)
    val containerColor by animateColorAsState(
        targetValue = when {
            isSelected -> palette.accent.copy(alpha = 0.16f)
            isPressed -> pressWash
            isCurrentSong -> palette.accent.copy(alpha = if (palette.isDark) 0.09f else 0.07f)
            else -> Color.Transparent
        },
        animationSpec = InfinityMotion.fastTween(),
        label = "containerColor"
    )
    
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = 1.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                    onClick()
                },
                onLongClick = {
                    HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                    onLongPress()
                }
            ),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (isDownloading) {
                val infiniteTransition = rememberInfiniteTransition(label = "downloadFlowTransition")
                val flowOffset by infiniteTransition.animateFloat(
                    initialValue = -0.5f,
                    targetValue = 1.5f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 2000, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "downloadFlowOffset"
                )
                val primaryColor = MaterialTheme.colorScheme.primary
                val primaryContainerColor = MaterialTheme.colorScheme.primaryContainer

                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .drawWithCache {
                            val brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    primaryContainerColor.copy(alpha = 0.35f),
                                    primaryColor.copy(alpha = 0.25f),
                                    primaryContainerColor.copy(alpha = 0.35f),
                                    Color.Transparent
                                ),
                                startX = size.width * (flowOffset - 0.4f),
                                endX = size.width * (flowOffset + 0.4f)
                            )
                            onDrawBehind {
                                drawRect(brush)
                            }
                        }
                )
            }

            LibrarySongItem(
                song = song,
                onClick = {},
                onMoreClick = onMoreClick,
                onAddToQueue = onAddToQueue,
                onPlayNext = onPlayNext,
                onToggleFavorite = onToggleFavorite,
                isFavorite = isFavorite,
                onGoToArtist = onGoToArtist,
                onGoToAlbum = onGoToAlbum,
                onShowSongInfo = onShowSongInfo,
                onAddToBlacklist = onAddToBlacklist,
                onDeleteSong = onDeleteSong,
                currentSong = currentSong,
                isPlaying = isPlaying,
                haptics = haptics,
                isSelected = isSelected,
                isSelectionMode = isSelectionMode,
                selectionIndex = selectionIndex,
                onLongPress = onLongPress,
                customMenuContent = customMenuContent,
                isDownloaded = isDownloaded,
                isDownloading = isDownloading,
                onToggleDownload = onToggleDownload,
                onOverflowClick = onOverflowClick
            )

            if (isDownloading) {
                chromahub.rhythm.app.shared.presentation.components.common.InfinityLinearProgressBar(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 12.dp),
                    color = MaterialTheme.colorScheme.onBackground,
                    trackColor = Color.Transparent,
                    height = 3.dp
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistItem(
    playlist: Playlist,
    onClick: () -> Unit,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback,
    itemShape: RoundedCornerShape = RoundedCornerShape(20.dp),
    horizontalPadding: androidx.compose.ui.unit.Dp = 0.dp,
    downloadedSongIds: Set<String> = emptySet()
) {
    val context = LocalContext.current
    val offline = remember(playlist.songs, downloadedSongIds) {
        OfflineSummary.of(playlist.songs, downloadedSongIds, { it.id }, { it.codec })
    }
    
    val albumArts = remember(playlist.id, playlist.songs.size) {
        playlist.songs
            .distinctBy { it.albumId }
            .take(4)
    }
    
    val palette = InfinityTokens.palette()
    val chipBg = if (palette.isDark) Color.White.copy(alpha = 0.07f) else Color(0xFF101218).copy(alpha = 0.055f)
    Surface(
        onClick = {
            HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
            onClick()
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = 2.dp),
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(chipBg),
                contentAlignment = Alignment.Center
            ) {
                if (playlist.artworkUri != null) {
                    M3ImageUtils.PlaylistImage(
                        imageUrl = playlist.artworkUri,
                        playlistName = playlist.name,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (albumArts.isNotEmpty()) {
                    PlaylistArtCollage(
                        songs = albumArts,
                        playlistName = playlist.name
                    )
                } else {
                    Icon(
                        imageVector = RhythmIcons.PlaylistFilled,
                        contentDescription = null,
                        tint = palette.mutedForeground,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(18.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = palette.foreground
                )

                Spacer(modifier = Modifier.height(5.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = chipBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = RhythmIcons.MusicNote,
                                contentDescription = null,
                                tint = palette.mutedForeground,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "${playlist.songs.size}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.mutedForeground
                            )
                        }
                    }
                    OfflineStatusChip(offline)

                    if (playlist.songs.isNotEmpty()) {
                        val totalDurationMs = playlist.songs.sumOf { it.duration }
                        val totalMinutes = (totalDurationMs / (1000 * 60)).toInt()
                        val durationText = if (totalMinutes >= 60) {
                            val hours = totalMinutes / 60
                            val minutes = totalMinutes % 60
                            "${hours}h ${minutes}m"
                        } else {
                            "${totalMinutes}m"
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = chipBg
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = RhythmIcons.AccessTime,
                                    contentDescription = null,
                                    tint = palette.mutedForeground,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = durationText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.mutedForeground
                                )
                            }
                        }
                    }
                }
            }

            Icon(
                imageVector = MaterialSymbolIcon("chevron_right"),
                contentDescription = stringResource(R.string.cd_open_playlist),
                tint = palette.mutedForeground.copy(alpha = 0.72f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

internal fun groupedLibraryItemShape(index: Int, totalCount: Int): RoundedCornerShape {
    return when {
        totalCount <= 1 -> RoundedCornerShape(24.dp)
        index == 0 -> RoundedCornerShape(
            topStart = 24.dp,
            topEnd = 24.dp,
            bottomStart = 6.dp,
            bottomEnd = 6.dp
        )
        index == totalCount - 1 -> RoundedCornerShape(
            topStart = 6.dp,
            topEnd = 6.dp,
            bottomStart = 24.dp,
            bottomEnd = 24.dp
        )
        else -> RoundedCornerShape(6.dp)
    }
}

@Composable
fun PlaylistArtCollage(
    songs: List<Song>,
    playlistName: String
) {
    when (songs.size) {
        1 -> {
            M3ImageUtils.AlbumArt(
                imageUrl = songs[0].artworkUri,
                albumName = songs[0].album,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(0.dp),
                applyExpressiveShape = false
            )
        }
        2 -> {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                Box(modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()) {
                    M3ImageUtils.AlbumArt(
                        imageUrl = songs[0].artworkUri,
                        albumName = songs[0].album,
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(0.dp),
                        applyExpressiveShape = false
                    )
                }
                Box(modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()) {
                    M3ImageUtils.AlbumArt(
                        imageUrl = songs[1].artworkUri,
                        albumName = songs[1].album,
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(0.dp),
                        applyExpressiveShape = false
                    )
                }
            }
        }
        3 -> {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                Box(modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()) {
                    M3ImageUtils.AlbumArt(
                        imageUrl = songs[0].artworkUri,
                        albumName = songs[0].album,
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(0.dp),
                        applyExpressiveShape = false
                    )
                }
                Column(modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    Box(modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()) {
                        M3ImageUtils.AlbumArt(
                            imageUrl = songs[1].artworkUri,
                            albumName = songs[1].album,
                            modifier = Modifier.fillMaxSize(),
                            shape = RoundedCornerShape(0.dp),
                            applyExpressiveShape = false
                        )
                    }
                    Box(modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()) {
                        M3ImageUtils.AlbumArt(
                            imageUrl = songs[2].artworkUri,
                            albumName = songs[2].album,
                            modifier = Modifier.fillMaxSize(),
                            shape = RoundedCornerShape(0.dp),
                            applyExpressiveShape = false
                        )
                    }
                }
            }
        }
        else -> {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                Row(modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                    Box(modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()) {
                        M3ImageUtils.AlbumArt(
                            imageUrl = songs[0].artworkUri,
                            albumName = songs[0].album,
                            modifier = Modifier.fillMaxSize(),
                            shape = RoundedCornerShape(0.dp),
                            applyExpressiveShape = false
                        )
                    }
                    Box(modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()) {
                        M3ImageUtils.AlbumArt(
                            imageUrl = songs[1].artworkUri,
                            albumName = songs[1].album,
                            modifier = Modifier.fillMaxSize(),
                            shape = RoundedCornerShape(0.dp),
                            applyExpressiveShape = false
                        )
                    }
                }
                Row(modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                    Box(modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()) {
                        M3ImageUtils.AlbumArt(
                            imageUrl = songs[2].artworkUri,
                            albumName = songs[2].album,
                            modifier = Modifier.fillMaxSize(),
                            shape = RoundedCornerShape(0.dp),
                            applyExpressiveShape = false
                        )
                    }
                    Box(modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()) {
                        M3ImageUtils.AlbumArt(
                            imageUrl = songs[3].artworkUri,
                            albumName = songs[3].album,
                            modifier = Modifier.fillMaxSize(),
                            shape = RoundedCornerShape(0.dp),
                            applyExpressiveShape = false
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryAlbumItem(
    album: Album,
    onClick: () -> Unit,
    onPlayClick: () -> Unit = {},
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback,
    itemShape: RoundedCornerShape = RoundedCornerShape(20.dp),
    horizontalPadding: androidx.compose.ui.unit.Dp = 0.dp
) {
    val context = LocalContext.current
    val artworkShape = RoundedCornerShape(14.dp)

    val palette = InfinityTokens.palette()
    val chipBg = if (palette.isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF101218).copy(alpha = 0.06f)
    Surface(
        onClick = {
            HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
            onClick()
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = 1.dp),
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(artworkShape)
                    .background(chipBg),
                contentAlignment = Alignment.Center
            ) {
                if (album.artworkUri != null) {
                    M3ImageUtils.AlbumArt(
                        imageUrl = album.artworkUri,
                        albumName = album.title,
                        modifier = Modifier.fillMaxSize(),
                        shape = artworkShape,
                        applyExpressiveShape = false
                    )
                } else {
                    Icon(
                        imageVector = RhythmIcons.Album,
                        contentDescription = null,
                        tint = palette.mutedForeground,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Text(
                    text = album.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = palette.foreground
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = buildString {
                        append(album.artist)
                        append(" · ${album.numberOfSongs} ${if (album.numberOfSongs == 1) "track" else "tracks"}")
                        if (album.year > 0) append(" · ${album.year}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedForeground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(chipBg, CircleShape)
                    .clickable {
                        HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                        onPlayClick()
                    },
                contentAlignment = Alignment.Center
            ) {
                OxytocinIcons.Play(
                    tint = palette.foreground,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun EmptyState(
    message: String,
    icon: MaterialSymbolIcon,
    subtitle: String? = null,
    actionLabel: String? = null,
    catMood: OxytocinCatMood = OxytocinCatMood.SLEEP,
    onRefresh: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val appSettings = remember(context) { AppSettings.getInstance(context) }
    val catsEnabled by appSettings.cuteCatsEnabled.collectAsState()
    val palette = InfinityTokens.palette()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 40.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = palette.fillCard
            )
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 32.dp)
            ) {
                if (catsEnabled) {
                    OxytocinCatEmptyBadge(message = message, mood = catMood)
                } else {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = palette.foreground.copy(alpha = 0.08f),
                        modifier = Modifier.size(68.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = palette.foreground.copy(alpha = 0.85f),
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = message,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = palette.foreground,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = subtitle ?: context.getString(R.string.library_start_collection),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * 1.3
                )

                if (onRefresh != null) {
                    Spacer(modifier = Modifier.height(20.dp))
                    ExpressiveFilledButton(
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                            onRefresh()
                        },
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = RhythmIcons.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(actionLabel ?: context.getString(R.string.cd_refresh))
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimateIn(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier) {
        content()
    }
}

private fun getLibraryResponsiveGridItemShape(index: Int, totalItems: Int, columnsCount: Int): RoundedCornerShape {
    if (totalItems <= 1) return RoundedCornerShape(24.dp)
    val totalRows = (totalItems + columnsCount - 1) / columnsCount
    val r = index / columnsCount
    val c = index % columnsCount
    val isTopRow = r == 0
    val isBottomRow = r == totalRows - 1
    val isLeftColumn = c == 0
    val isRightColumn = c == columnsCount - 1 || index == totalItems - 1
    val topStart = if (isTopRow && isLeftColumn) 24.dp else 8.dp
    val topEnd = if (isTopRow && isRightColumn) 24.dp else 8.dp
    val bottomStart = if (isBottomRow && isLeftColumn) 24.dp else 8.dp
    val bottomEnd = if (isBottomRow && isRightColumn) 24.dp else 8.dp
    return RoundedCornerShape(topStart = topStart, topEnd = topEnd, bottomStart = bottomStart, bottomEnd = bottomEnd)
}

@Composable
fun AlbumsGrid(
    albums: List<Album>,
    onAlbumClick: (Album) -> Unit,
    onAlbumPlay: (Album) -> Unit,
    onSongClick: (Song) -> Unit,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback,
    columnsCount: Int = LibraryGridScale.DEFAULT_COLUMNS
) {
    val uniqueAlbums = remember(albums) { albums.distinctBy { it.id } }
    val resolvedColumns = LibraryGridScale.sanitizeColumns(columnsCount)
    LazyVerticalGrid(
        columns = GridCells.Fixed(resolvedColumns),
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(
            top = 8.dp,
            bottom = 16.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(if (resolvedColumns >= 3) 6.dp else 4.dp),
        verticalArrangement = Arrangement.spacedBy(if (resolvedColumns >= 3) 6.dp else 4.dp)
    ) {
        itemsIndexed(
            items = uniqueAlbums,
            key = { _, item -> item.id }
        ) { index, album ->
            AnimateIn {
                val shape = getLibraryResponsiveGridItemShape(index, uniqueAlbums.size, resolvedColumns)
                AlbumGridItem(
                    album = album,
                    onClick = { onAlbumClick(album) },
                    onPlayClick = { onAlbumPlay(album) },
                    haptics = haptics,
                    shape = shape,
                    columnsCount = resolvedColumns
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistGridItem(
    playlist: Playlist,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback,
    shape: Shape = RoundedCornerShape(20.dp),
    downloadedSongIds: Set<String> = emptySet(),
    columnsCount: Int = LibraryGridScale.DEFAULT_COLUMNS
) {
    val context = LocalContext.current
    val palette = InfinityTokens.palette()
    val offline = remember(playlist.songs, downloadedSongIds) {
        OfflineSummary.of(playlist.songs, downloadedSongIds, { it.id }, { it.codec })
    }
    val chipBg = if (palette.isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF101218).copy(alpha = 0.06f)
    val artCorner = RoundedCornerShape(if (columnsCount >= 3) 14.dp else 18.dp)
    val src = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .infinityPress(src, pressedScale = 0.96f)
            .clickable(interactionSource = src, indication = null) {
                HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                onClick()
            }
            .padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(artCorner)
                .background(chipBg),
            contentAlignment = Alignment.Center
        ) {
            if (playlist.songs.isNotEmpty()) {
                PlaylistArtCollage(
                    songs = playlist.songs,
                    playlistName = playlist.name
                )
            } else {
                Icon(
                    imageVector = RhythmIcons.PlaylistFilled,
                    contentDescription = null,
                    tint = palette.mutedForeground,
                    modifier = Modifier.size(if (columnsCount >= 3) 34.dp else 46.dp)
                )
            }
        }
        Column(
            modifier = Modifier.padding(horizontal = 2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = playlist.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = palette.foreground,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "${playlist.songs.size} ${if (playlist.songs.size == 1) "track" else "tracks"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.mutedForeground,
                    maxLines = 1,
                )
                OfflineStatusChip(offline, compact = true)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumGridItem(
    album: Album,
    onClick: () -> Unit,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback,
    modifier: Modifier = Modifier,
    onPlayClick: () -> Unit = {},
    shape: Shape = RoundedCornerShape(20.dp),
    columnsCount: Int = LibraryGridScale.DEFAULT_COLUMNS
) {
    val context = LocalContext.current
    val palette = InfinityTokens.palette()
    val chipBg = if (palette.isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF101218).copy(alpha = 0.06f)
    val artCorner = RoundedCornerShape(if (columnsCount >= 3) 14.dp else 18.dp)
    val src = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .infinityPress(src, pressedScale = 0.96f)
            .clickable(interactionSource = src, indication = null) {
                HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                onClick()
            }
            .padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(artCorner)
                .background(chipBg),
            contentAlignment = Alignment.Center
        ) {
            if (album.artworkUri != null) {
                M3ImageUtils.AlbumArt(
                    imageUrl = album.artworkUri,
                    albumName = album.title,
                    modifier = Modifier.fillMaxSize(),
                    shape = artCorner,
                    applyExpressiveShape = false
                )
            } else {
                Icon(
                    imageVector = RhythmIcons.Album,
                    contentDescription = null,
                    tint = palette.mutedForeground,
                    modifier = Modifier.size(if (columnsCount >= 3) 34.dp else 46.dp)
                )
            }
        }
        Column(
            modifier = Modifier.padding(horizontal = 2.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = album.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = palette.foreground,
            )
            Text(
                text = if (album.year > 0) "${album.artist} · ${album.year}" else album.artist,
                style = MaterialTheme.typography.bodySmall,
                color = palette.mutedForeground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun SingleCardArtistsContent(
    artists: List<Artist>,
    onArtistClick: (Artist) -> Unit,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback,
    onPlayQueue: (List<Song>) -> Unit = { _ -> },
    onShuffleQueue: (List<Song>) -> Unit = { _ -> },
    onRefreshClick: (() -> Unit)? = null,
    listState: LazyListState = rememberLazyListState(),
    gridState: LazyGridState = rememberLazyGridState(),
    bottomPadding: androidx.compose.ui.unit.Dp = 0.dp,
    initialSortOption: ArtistSortOption = ArtistSortOption.NAME_ASC,
    onSortOptionChange: (ArtistSortOption) -> Unit = {}
) {
    val context = LocalContext.current
    val viewModel = rememberMusicViewModel()
    val appSettings = remember { AppSettings.getInstance(context) }
    
    val artistViewType by appSettings.artistViewType.collectAsState()
    val artistGridColumns by appSettings.artistGridColumns.collectAsState()
    
    var selectedCategory by remember { mutableStateOf("All") }
    var currentSortOption by remember(initialSortOption) { mutableStateOf(initialSortOption) }
    var showSortOptions by remember { mutableStateOf(false) }
    
    var isLoading by remember { mutableStateOf(artists.isEmpty()) }
    var sortedArtists by remember { mutableStateOf(artists) }
    
    val categories = remember(artists) {
        listOf("All")
    }
    
    LaunchedEffect(currentSortOption) {
        onSortOptionChange(currentSortOption)
    }
    
    LaunchedEffect(artists, currentSortOption) {
        sortedArtists = withContext(Dispatchers.Default) {
            val baseList = artists.distinctBy { it.id }
            when (currentSortOption) {
                ArtistSortOption.NAME_ASC -> baseList.sortedBy { it.name.lowercase() }
                ArtistSortOption.NAME_DESC -> baseList.sortedByDescending { it.name.lowercase() }
                ArtistSortOption.TRACK_COUNT_DESC -> baseList.sortedByDescending { it.numberOfTracks }
                ArtistSortOption.ALBUM_COUNT_DESC -> baseList.sortedByDescending { it.numberOfAlbums }
            }
        }
        isLoading = false
    }
    
    val isGridView = artistViewType == ArtistViewType.GRID
    
    if (isLoading && sortedArtists.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ContentLoadingIndicator(
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = context.getString(R.string.library_loading_artists),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }
    
    if (sortedArtists.isEmpty()) {
        EmptyState(
            message = context.getString(R.string.library_no_artists_yet),
            subtitle = context.getString(R.string.library_no_artists_yet_desc),
            icon = RhythmIcons.Artist,
            onRefresh = onRefreshClick
        )
        return
    }
    
    Box(modifier = Modifier.fillMaxSize()) {
        val canScroll by remember(listState, gridState, isGridView) {
            derivedStateOf {
                if (isGridView) gridState.shouldShowScrollbar()
                else listState.shouldShowScrollbar()
            }
        }
        val animatedEndPadding by animateDpAsState(
            targetValue = if (canScroll) 36.dp else 16.dp,
            animationSpec = tween(durationMillis = 200)
        )

        val artistFastScrollLabelProvider = remember(sortedArtists, currentSortOption) {
            { index: Int ->
                artistFastScrollLabel(
                    artist = sortedArtists.getOrNull(index),
                    sortOrder = currentSortOption
                )
            }
        }

        if (isGridView) {
            val columnsCount = LibraryGridScale.sanitizeColumns(artistGridColumns)
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(columnsCount),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 6.dp,
                    end = animatedEndPadding,
                    top = 8.dp,
                    bottom = bottomPadding + 84.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(if (columnsCount >= 3) 6.dp else 4.dp),
                verticalArrangement = Arrangement.spacedBy(if (columnsCount >= 3) 6.dp else 4.dp)
            ) {
                if (sortedArtists.isNotEmpty()) {
                    itemsIndexed(
                        items = sortedArtists,
                        key = { _, item -> "gridartist_${item.id}" },
                        contentType = { _, _ -> "artist" }
                    ) { index, artist ->
                        AnimateIn {
                            val shape = getLibraryResponsiveGridItemShape(index, sortedArtists.size, columnsCount)
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = shape,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                ArtistGridCard(
                                    artist = artist,
                                    onClick = {
                                        HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                                        onArtistClick(artist)
                                    },
                                    onPlayClick = {
                                        HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                                        viewModel.playArtist(artist)
                                    },
                                    shape = shape,
                                    columnsCount = columnsCount
                                )
                            }
                        }
                    }
                }
            }

            ExpressiveScrollBar(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 4.dp, top = 16.dp, bottom = bottomPadding + 16.dp),
                gridState = gridState,
                visible = canScroll,
                dragLabelProvider = artistFastScrollLabelProvider
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 6.dp,
                    end = animatedEndPadding,
                    top = 8.dp,
                    bottom = bottomPadding + 84.dp
                ),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                
                if (sortedArtists.isNotEmpty()) {
                    itemsIndexed(
                        items = sortedArtists,
                        key = { _, artist -> "listartist_${artist.id}" },
                        contentType = { _, _ -> "artist" }
                    ) { index, artist ->
                        AnimateIn {
                            ArtistListCard(
                                artist = artist,
                                onClick = {
                                    HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                                    onArtistClick(artist)
                                },
                                onPlayClick = {
                                    HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                                    viewModel.playArtist(artist)
                                },
                                itemShape = groupedLibraryItemShape(index, sortedArtists.size)
                            )
                        }
                    }
                }
            }

            ExpressiveScrollBar(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 4.dp, top = 16.dp, bottom = bottomPadding + 16.dp),
                listState = listState,
                visible = canScroll,
                dragLabelProvider = artistFastScrollLabelProvider
            )
        }
    }

    if (showSortOptions) {
        RhythmAdaptiveModalSheet(
        adaptiveType = SheetAdaptiveType.AUTO_DIALOG,
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
            onDismissRequest = { showSortOptions = false },
            sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)),
            dragHandle = { 
                BottomSheetDefaults.DragHandle(
                    color = MaterialTheme.colorScheme.primary
                )
            },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = context.getString(R.string.library_sort_artists),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                ArtistSortOption.entries.forEach { sortOption ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                HapticUtils.performHapticFeedback(
                                    context,
                                    haptics,
                                    HapticType.HEAVY
                                )
                                currentSortOption = sortOption
                                showSortOptions = false
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = sortOption.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (currentSortOption == sortOption) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        if (currentSortOption == sortOption) {
                            Icon(
                                imageVector = RhythmIcons.Check,
                                contentDescription = stringResource(R.string.streaming_selected),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
@Composable
private fun ArtistSectionHeader(
    artistCount: Int,
    artists: List<Artist> = emptyList(),
    applyOuterHorizontalPadding: Boolean = true,
    onPlayAll: () -> Unit = {},
    onShuffleAll: () -> Unit = {},
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback? = null
) {
    val context = LocalContext.current

    ExpressiveSectionHeader(

/**
 * Shared expressive header used across library sections for a title, count badge, and trailing actions.
 */
        title = context.getString(R.string.library_your_artists),

/**
 * Artist-specific wrapper around the shared section header with shuffle actions when artists are available.
 */
        countText = "$artistCount ${if (artistCount == 1) "artist" else "artists"}",
        icon = RhythmIcons.Artist,
        countIcon = RhythmIcons.ArtistFilled,
        modifier = if (!applyOuterHorizontalPadding) Modifier.padding(horizontal = 0.dp) else Modifier
    ) {
        if (artists.isNotEmpty() && haptics != null) {
            ExpressiveFilledIconButton(
                onClick = {
                    HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                    onShuffleAll()
                },
                modifier = Modifier.size(56.dp),
                shape = ExpressiveShapes.SquircleMedium,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                )
            ) {
                Icon(
                    imageVector = RhythmIcons.Shuffle,
                    contentDescription = stringResource(R.string.libraryscreen_shuffle_artists),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

enum class ArtistSortOption(val label: String) {
    NAME_ASC("Name (A-Z)"),
    NAME_DESC("Name (Z-A)"),
    TRACK_COUNT_DESC("Songs (High to Low)"),
    ALBUM_COUNT_DESC("Albums (High to Low)")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ArtistGridCard(
    artist: Artist,
    onClick: () -> Unit,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    columnsCount: Int = LibraryGridScale.DEFAULT_COLUMNS
) {
    val palette = InfinityTokens.palette()
    val resolvedArtUri = remember(artist.artworkUri, artist.songs) {
        artist.artworkUri ?: artist.songs.firstOrNull { it.artworkUri != null }?.artworkUri
    }
    val displayArtistName = artist.name.ifBlank { "Unknown Artist" }
    val src = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .infinityPress(src, pressedScale = 0.96f)
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(CircleShape)
                .background(palette.foreground.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            M3ImageUtils.ArtistImage(
                imageUrl = resolvedArtUri,
                artistName = displayArtistName,
                modifier = Modifier.fillMaxSize(),
                shape = CircleShape,
                applyExpressiveShape = false
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = displayArtistName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = palette.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Text(
                text = if (artist.numberOfAlbums > 0) "${artist.numberOfTracks} tracks · ${artist.numberOfAlbums} ${if (artist.numberOfAlbums == 1) "album" else "albums"}"
                else "${artist.numberOfTracks} tracks",
                style = MaterialTheme.typography.labelSmall,
                color = palette.mutedForeground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ArtistListCard(
    artist: Artist,
    onClick: () -> Unit,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier,
    itemShape: RoundedCornerShape = RoundedCornerShape(20.dp),
    horizontalPadding: androidx.compose.ui.unit.Dp = 0.dp
) {
    val palette = InfinityTokens.palette()
    val resolvedArtUri = remember(artist.artworkUri, artist.songs) {
        artist.artworkUri ?: artist.songs.firstOrNull { it.artworkUri != null }?.artworkUri
    }
    val displayArtistName = artist.name.ifBlank { "Unknown Artist" }
    val chipBg = if (palette.isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF101218).copy(alpha = 0.06f)
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = 1.dp),
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            M3ImageUtils.ArtistImage(
                imageUrl = resolvedArtUri,
                artistName = displayArtistName,
                shape = CircleShape,
                applyExpressiveShape = false,
                modifier = Modifier.size(54.dp)
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Text(
                    text = displayArtistName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = if (artist.numberOfAlbums > 0) "${artist.numberOfTracks} tracks · ${artist.numberOfAlbums} ${if (artist.numberOfAlbums == 1) "album" else "albums"}"
                    else "${artist.numberOfTracks} tracks",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedForeground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(chipBg, CircleShape)
                    .clickable { onPlayClick() },
                contentAlignment = Alignment.Center
            ) {
                OxytocinIcons.Play(
                    tint = palette.foreground,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}


@Composable
fun PlaylistFabMenuContent(
    onCreatePlaylist: () -> Unit,
    onImportPlaylist: (() -> Unit)?,
    onExportPlaylists: (() -> Unit)?,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .widthIn(max = 200.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.End
    ) {
        if (onExportPlaylists != null) {
            FloatingActionButton(
                onClick = {
                    HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                    scope.launch {
                        onExportPlaylists()
                    }
                },
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = MaterialSymbolIcon("file_upload"),
                    contentDescription = stringResource(R.string.cd_export_playlists),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (onImportPlaylist != null) {
            FloatingActionButton(
                onClick = {
                    HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                    scope.launch {
                        onImportPlaylist()
                    }
                },
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = RhythmIcons.Actions.Download,
                    contentDescription = stringResource(R.string.cd_import_playlist),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        FloatingActionButton(
            onClick = {
                HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                scope.launch {
                    onCreatePlaylist()
                }
            },
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = RhythmIcons.Add,
                contentDescription = stringResource(R.string.cd_create_playlist),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun PlaylistFabMenu(
    visible: Boolean,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onCreatePlaylist: () -> Unit,
    onImportPlaylist: (() -> Unit)?,
    onExportPlaylists: (() -> Unit)?,
    modifier: Modifier = Modifier,
    bottomPadding: androidx.compose.ui.unit.Dp = 0.dp,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback
) {
    val context = LocalContext.current
    val menuItems = remember(onCreatePlaylist, onImportPlaylist, onExportPlaylists) {
        listOfNotNull(
            Triple("New playlist", RhythmIcons.Add, onCreatePlaylist),
            onImportPlaylist?.let {
                Triple("Import playlist", RhythmIcons.Actions.Download, it)
            },
            onExportPlaylists?.let {
                Triple("Export playlists", MaterialSymbolIcon("file_upload"), it)
            }
        )
    }

    FloatingActionButtonMenu(
        modifier = modifier.padding(bottom = bottomPadding + 8.dp),
        expanded = expanded,
        button = {
            ToggleFloatingActionButton(
                modifier = Modifier
                    .semantics {
                        traversalIndex = -1f
                        stateDescription = if (expanded) "Expanded" else "Collapsed"
                    }
                    .animateFloatingActionButton(
                        visible = visible || expanded,
                        alignment = Alignment.BottomEnd
                    ),
                checked = expanded,
                onCheckedChange = onExpandedChange
            ) {
                val imageVector by remember {
                    derivedStateOf {
                        if (checkedProgress > 0.5f) {
                            RhythmIcons.Close
                        } else {
                            RhythmIcons.Add
                        }
                    }
                }
                Icon(
                    imageVector = imageVector,
                    contentDescription = if (expanded) "Close playlist menu" else "Open playlist menu",
                    modifier = Modifier
                        .size(24.dp)
                        .animateIcon({ checkedProgress })
                )
            }
        }
    ) {
        menuItems.forEachIndexed { index, item ->
            FloatingActionButtonMenuItem(
                modifier = Modifier.semantics {
                    isTraversalGroup = true
                    if (index == menuItems.lastIndex) {
                        customActions = listOf(
                            CustomAccessibilityAction(
                                label = "Close menu",
                                action = {
                                    onExpandedChange(false)
                                    true
                                }
                            )
                        )
                    }
                },
                onClick = {
                    HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                    item.third.invoke()
                    onExpandedChange(false)
                },
                icon = {
                    Icon(
                        imageVector = item.second,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                },
                text = { Text(text = item.first) }
            )
        }
    }
}


@Composable
fun FabMenuItem(
    label: String,
    icon: MaterialSymbolIcon,
    contentDescription: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback,
    modifier: Modifier = Modifier,
    animationDelay: Int = 0
) {
    val context = LocalContext.current
    var isPressed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val pressedScale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessHigh),
        label = "pressedScale_$label"
    )

    val entranceScale by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "entranceScale_$label"
    )

    val entranceAlpha by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(
            durationMillis = 300,
            delayMillis = animationDelay
        ),
        label = "entranceAlpha_$label"
    )

    Card(
        onClick = {
            HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
            isPressed = true
            onClick()
            scope.launch {
                kotlinx.coroutines.delay(100)
                isPressed = false
            }
        },
        shape = RoundedCornerShape(50.dp),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 0.dp,
            pressedElevation = 8.dp
        ),
        modifier = modifier
            .graphicsLayer {
                scaleX = entranceScale * pressedScale
                scaleY = entranceScale * pressedScale
                alpha = entranceAlpha
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        awaitRelease()
                        isPressed = false
                    }
                )
            }
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(24.dp)
            )

            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun BottomFloatingButtonGroup(
    modifier: Modifier = Modifier,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    var isPlayAllLoading by remember { mutableStateOf(false) }
    var isShuffleLoading by remember { mutableStateOf(false) }
    
    Card(
        modifier = modifier
            .padding(horizontal = 20.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = {
                    if (!isPlayAllLoading && !isShuffleLoading) {
                        isPlayAllLoading = true
                        HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                        scope.launch {
                            try {
                                onPlayAll()
                            } finally {
                                kotlinx.coroutines.delay(500)
                                isPlayAllLoading = false
                            }
                        }
                    }
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(vertical = 14.dp),
                enabled = !isPlayAllLoading && !isShuffleLoading
            ) {
                if (isPlayAllLoading) {
                    ActionProgressLoader(
                        size = 20.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(
                        imageVector = RhythmIcons.Play,
                        contentDescription = stringResource(R.string.action_play_all),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = context.getString(R.string.library_play_all),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            
            ExpressiveFilledIconButton(
                onClick = {
                    if (!isPlayAllLoading && !isShuffleLoading) {
                        isShuffleLoading = true
                        HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                        scope.launch {
                            try {
                                onShuffle()
                            } finally {
                                kotlinx.coroutines.delay(500)
                                isShuffleLoading = false
                            }
                        }
                    }
                },
                modifier = Modifier.size(52.dp),
                shape = ExpressiveShapes.SquircleMedium,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                ),
                enabled = !isPlayAllLoading && !isShuffleLoading
            ) {
                if (isShuffleLoading) {
                    ActionProgressLoader(
                        size = 24.dp,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                } else {
                    Icon(
                        imageVector = RhythmIcons.Shuffle,
                        contentDescription = stringResource(R.string.cd_shuffle),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveSectionHeader(
    title: String,
    countText: String,
    icon: chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon,
    modifier: Modifier = Modifier,
    countIcon: chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon? = null,
    horizontalPadding: androidx.compose.ui.unit.Dp = 12.dp,
    actionContent: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(56.dp),
            shape = rememberExpressiveShapeFor(
                ExpressiveShapeTarget.PLAYER_CONTROLS,
                fallbackShape = ExpressiveShapes.SquircleLarge
            ),
            color = MaterialTheme.colorScheme.primaryContainer,
            tonalElevation = ExpressiveElevation.Level2
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.5).sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (countIcon != null) {
                        Icon(
                            imageVector = countIcon,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Text(
                        text = countText,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = actionContent
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveSelectionHeader(
    selectedCount: Int,
    totalCount: Int,
    onClearSelection: () -> Unit,
    modifier: Modifier = Modifier,
    actionContent: @Composable RowScope.() -> Unit = {}
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top= 12.dp, bottom = 8.dp),
        shape = ExpressiveShapes.Large,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                ExpressiveFilledIconButton(
                    onClick = onClearSelection,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        contentColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Icon(imageVector = RhythmIcons.Close, contentDescription = stringResource(R.string.libraryscreen_clear_selection))
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pluralStringResource(R.plurals.library_selected_count_format, selectedCount, selectedCount),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold)
                    )
                    Text(
                        text = pluralStringResource(R.plurals.library_from_tracks_format, totalCount, totalCount),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                    )
                }
            }

            Box(modifier = Modifier.padding(top = 16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = actionContent
                )
            }
        }
    }
}

private class ScrollDirectionTracker(var previousIndex: Int = 0, var previousOffset: Int = 0)

@Composable
private fun LazyListState.isScrollingUp(): Boolean {
    val tracker = remember(this) { ScrollDirectionTracker(firstVisibleItemIndex, firstVisibleItemScrollOffset) }
    return remember {
        derivedStateOf {
            val currentIndex = firstVisibleItemIndex
            val currentOffset = firstVisibleItemScrollOffset
            val result = if (currentIndex != tracker.previousIndex) {
                currentIndex < tracker.previousIndex
            } else {
                currentOffset < tracker.previousOffset
            }
            tracker.previousIndex = currentIndex
            tracker.previousOffset = currentOffset
            result
        }
    }.value
}

@Composable
private fun LazyGridState.isScrollingUp(): Boolean {
    val tracker = remember(this) { ScrollDirectionTracker(firstVisibleItemIndex, firstVisibleItemScrollOffset) }
    return remember {
        derivedStateOf {
            val currentIndex = firstVisibleItemIndex
            val currentOffset = firstVisibleItemScrollOffset
            val result = if (currentIndex != tracker.previousIndex) {
                currentIndex < tracker.previousIndex
            } else {
                currentOffset < tracker.previousOffset
            }
            tracker.previousIndex = currentIndex
            tracker.previousOffset = currentOffset
            result
        }
    }.value
}

private enum class BottomBarButtonType { NONE, LEFT, CENTER, RIGHT }

@Composable
private fun LibraryBottomBar(
    isVisible: Boolean,
    activeTab: String,
    songs: List<Song>,
    isSelectionMode: Boolean,
    selectedSongsCount: Int,
    explorerPath: String?,
    onSelectToggle: () -> Unit,
    onCancelSelection: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onPlaySelected: () -> Unit,
    onMoreActions: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val palette = InfinityTokens.palette()

    AnimatedVisibility(
        visible = isVisible,
        enter = slideInVertically(
            initialOffsetY = { it },
            animationSpec = InfinityMotion.tactileSpring()
        ) + fadeIn(InfinityMotion.fastTween()),
        exit = slideOutVertically(
            targetOffsetY = { it },
            animationSpec = InfinityMotion.fastTween()
        ) + fadeOut(InfinityMotion.fastTween()),
        modifier = modifier
    ) {
        val isTablet = windowScreenWidthDp() >= 600
        val baseBottomPadding = LocalMiniPlayerPadding.current.calculateBottomPadding()
        val bottomPadding = if (isTablet) 14.dp else (baseBottomPadding + 6.dp).coerceAtLeast(8.dp)
        val iconCircleBg = if (palette.isDark) Color.White.copy(alpha = 0.10f) else Color(0xFF101218).copy(alpha = 0.08f)
        val primaryPillBg = if (palette.isDark) Color.White else palette.foreground
        val primaryPillFg = if (palette.isDark) Color(0xFF101218) else Color.White

        InfinitySurface(
            variant = InfinitySurfaceVariant.BAR,
            shape = CircleShape,
            borderWidth = 0.dp,
            modifier = if (isTablet) {
                Modifier
                    .width(420.dp)
                    .padding(bottom = bottomPadding)
            } else {
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = bottomPadding)
            }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val showLeftButton = isSelectionMode || activeTab == "SONGS" || (activeTab == "EXPLORER" && explorerPath != null)
                if (showLeftButton) {
                    val leftSrc = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .infinityPress(leftSrc, pressedScale = 0.88f)
                            .clip(CircleShape)
                            .background(iconCircleBg, CircleShape)
                            .clickable(interactionSource = leftSrc, indication = null) {
                                HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                when {
                                    isSelectionMode -> onCancelSelection()
                                    activeTab == "EXPLORER" -> onBack()
                                    else -> onSelectToggle()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                isSelectionMode -> RhythmIcons.Close
                                activeTab == "EXPLORER" -> RhythmIcons.Back
                                else -> MaterialSymbolIcon("check_circle")
                            },
                            contentDescription = when {
                                isSelectionMode -> context.getString(R.string.library_bottom_bar_cancel_selection)
                                activeTab == "EXPLORER" -> context.getString(R.string.library_bottom_bar_back)
                                else -> context.getString(R.string.library_bottom_bar_select_songs)
                            },
                            tint = palette.foreground,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                if (isSelectionMode) {
                    Text(
                        text = "$selectedSongsCount",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = palette.foreground,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                val centerSrc = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .infinityPress(centerSrc, pressedScale = 0.95f)
                        .clip(CircleShape)
                        .background(primaryPillBg, CircleShape)
                        .clickable(interactionSource = centerSrc, indication = null) {
                            HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                            if (isSelectionMode) onPlaySelected() else onPlayAll()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = RhythmIcons.Play,
                            contentDescription = null,
                            tint = primaryPillFg,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isSelectionMode) {
                                context.getString(R.string.library_play_selected, selectedSongsCount)
                            } else {
                                context.getString(R.string.library_play_all)
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = primaryPillFg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                val rightSrc = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .then(if (isSelectionMode) Modifier.width(40.dp) else Modifier.padding(horizontal = 0.dp))
                        .infinityPress(rightSrc, pressedScale = 0.90f)
                        .clip(CircleShape)
                        .background(iconCircleBg, CircleShape)
                        .clickable(interactionSource = rightSrc, indication = null) {
                            HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                            if (isSelectionMode) onMoreActions() else onShuffle()
                        }
                        .padding(horizontal = if (isSelectionMode) 0.dp else 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelectionMode) {
                        Icon(
                            imageVector = RhythmIcons.More,
                            contentDescription = context.getString(R.string.library_bottom_bar_more_actions),
                            tint = palette.foreground,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = RhythmIcons.Shuffle,
                                contentDescription = null,
                                tint = palette.foreground,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = stringResource(R.string.action_shuffle),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.foreground,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

private val libraryArtDiffCache = LruCache<String, Boolean>(64)
private val libraryTopLumCache = LruCache<String, Float>(64)

private suspend fun sampleTopBandLuminance(
    context: android.content.Context,
    uri: Uri,
): Float {
    val key = uri.toString()
    libraryTopLumCache.get(key)?.let { return it }
    val lum = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        runCatching {
            val bmp = decodeSmallArtSample(context, uri) ?: return@runCatching 0.25f
            val width = bmp.width
            val topRows = (bmp.height * 0.4f).toInt().coerceAtLeast(1)
            val px = IntArray(width * topRows)
            bmp.getPixels(px, 0, width, 0, 0, width, topRows)
            bmp.recycle()
            var sum = 0f
            for (c in px) {
                val r = ((c shr 16) and 0xFF) / 255f
                val g = ((c shr 8) and 0xFF) / 255f
                val b = (c and 0xFF) / 255f
                sum += 0.2126f * r + 0.7152f * g + 0.0722f * b
            }
            (sum / px.size.coerceAtLeast(1)).coerceIn(0f, 1f)
        }.getOrDefault(0.25f)
    }
    libraryTopLumCache.put(key, lum)
    return lum
}

private suspend fun areArtUrisVisuallyDifferent(
    context: android.content.Context,
    uriA: Uri?,
    uriB: Uri?,
): Boolean {
    if (uriA == null || uriB == null) return false
    if (uriA == uriB) return false
    val key = "$uriA|$uriB"
    libraryArtDiffCache.get(key)?.let { return it }
    val diff = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        runCatching {
            val bmpA = decodeSmallArtSample(context, uriA) ?: return@runCatching false
            val bmpB = decodeSmallArtSample(context, uriB) ?: return@runCatching false
            val pxA = IntArray(16 * 16)
            val pxB = IntArray(16 * 16)
            bmpA.getPixels(pxA, 0, 16, 0, 0, 16, 16)
            bmpB.getPixels(pxB, 0, 16, 0, 0, 16, 16)
            bmpA.recycle()
            bmpB.recycle()
            var totalDiff = 0L
            for (i in pxA.indices) {
                totalDiff += kotlin.math.abs(((pxA[i] shr 16) and 0xFF) - ((pxB[i] shr 16) and 0xFF))
                totalDiff += kotlin.math.abs(((pxA[i] shr 8) and 0xFF) - ((pxB[i] shr 8) and 0xFF))
                totalDiff += kotlin.math.abs((pxA[i] and 0xFF) - (pxB[i] and 0xFF))
            }
            val meanDelta = totalDiff.toFloat() / (pxA.size * 3f)
            meanDelta > 18f
        }.getOrDefault(false)
    }
    libraryArtDiffCache.put(key, diff)
    return diff
}

private fun decodeSmallArtSample(context: android.content.Context, uri: Uri): Bitmap? {
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, opts)
    } ?: return null
    var sample = 1
    while (opts.outWidth / sample > 64 || opts.outHeight / sample > 64) sample *= 2
    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
    val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOpts)
    } ?: return null
    val scaled = Bitmap.createScaledBitmap(raw, 16, 16, false)
    if (scaled !== raw) raw.recycle()
    return scaled
}

private fun formatSongDuration(durationMs: Long): String {
    if (durationMs <= 0L) return ""
    val totalSec = durationMs / 1000L
    val hours = totalSec / 3600L
    val minutes = (totalSec % 3600L) / 60L
    val seconds = totalSec % 60L
    return if (hours > 0L) {
        String.format(java.util.Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(java.util.Locale.ROOT, "%d:%02d", minutes, seconds)
    }
}

fun isLosslessAudio(song: Song): Boolean {
    val codec = song.codec?.uppercase() ?: ""

    if (codec.isNotEmpty()) {
        if (isDolbyAtmos(song)) {
            return codec.contains("TRUEHD") || codec.contains("MLP")
        }

        val isLossyCodec = codec.contains("MP3") || codec.contains("AAC") ||
                          codec.contains("OGG") || codec.contains("OPUS") ||
                          codec.contains("VORBIS") || codec.contains("AC-3") ||
                          codec.contains("AC3") || codec.contains("E-AC-3") ||
                          codec.contains("EAC3") || codec.contains("AC-4") ||
                          codec.contains("AC4") || codec.contains("MP2") ||
                          codec.contains("AMR") ||
                          (codec.contains("WMA") && !codec.contains("LOSSLESS"))

        if (isLossyCodec) return false

        val isLosslessCodec = codec in listOf("ALAC", "FLAC", "PCM", "WAV", "APE", "DSD", "TRUEHD", "MLP", "DTS-HD MA", "AIFF", "MIDI", "WV", "TAK", "TTA") ||
                             codec.contains("LOSSLESS", ignoreCase = true) ||
                             codec.contains("APPLE LOSSLESS", ignoreCase = true)

        if (isLosslessCodec) return true
    }

    val uri = song.uri.toString()
    val isLosslessExtension = uri.endsWith(".flac", ignoreCase = true) ||
                              uri.endsWith(".wav", ignoreCase = true) ||
                              uri.endsWith(".alac", ignoreCase = true) ||
                              uri.endsWith(".ape", ignoreCase = true) ||
                              uri.endsWith(".aiff", ignoreCase = true) ||
                              uri.endsWith(".aif", ignoreCase = true) ||
                              uri.endsWith(".dsd", ignoreCase = true) ||
                              uri.endsWith(".wv", ignoreCase = true) ||
                              uri.endsWith(".tta", ignoreCase = true) ||
                              uri.endsWith(".tak", ignoreCase = true) ||
                              uri.endsWith(".mid", ignoreCase = true) ||
                              uri.endsWith(".midi", ignoreCase = true) ||
                              uri.endsWith(".dsf", ignoreCase = true) ||
                              uri.endsWith(".dff", ignoreCase = true)

    if (isLosslessExtension) return true

    return false
}

fun isHiResLossless(song: Song): Boolean {
    if (!isLosslessAudio(song)) {
        return false
    }

    val sampleRate = song.sampleRate ?: 0
    val bitrate = song.bitrate ?: 0
    val channels = song.channels ?: 2

    if (sampleRate < 48000) {
        return false
    }

    if (sampleRate >= 88200) {
        return true
    }

    if (bitrate > 0 && sampleRate > 0 && channels > 0) {
        val bitrateKbps = bitrate / 1000
        val calculatedBitDepth = (bitrateKbps * 1000) / (sampleRate * channels)
        if (calculatedBitDepth >= 18) {
            return true
        }
    }

    if (bitrate >= 2000000 && sampleRate >= 48000) {
        return true
    }

    return false
}

fun isRegularLossless(song: Song): Boolean {
    val lossless = isLosslessAudio(song)
    if (!lossless) return false
    
    val hiRes = isHiResLossless(song)
    if (hiRes) {
        return false
    }
    
    return true
}

fun isDolbyOrSurround(song: Song): Boolean {
    val codec = song.codec?.uppercase() ?: ""
    return (song.channels ?: 2) > 2 ||
           codec.contains("AC-3") ||
           codec.contains("AC3") ||
           codec.contains("E-AC-3") ||
           codec.contains("EAC3") ||
           codec.contains("EC-3") ||
           codec.contains("EC3") ||
           codec.contains("AC-4") ||
           codec.contains("AC4") ||
           codec.contains("DOLBY") ||
           codec.contains("TRUEHD") ||
           codec.contains("ATMOS") ||
           codec.contains("JOC") ||
           codec.contains("DTS") ||
           codec.contains("MPEG-H") ||
           codec.contains("MHM")
}

fun isDSD(song: Song): Boolean {
    val codec = song.codec?.uppercase() ?: ""
    if (codec.contains("DSD")) return true
    val uri = song.uri.toString()
    return uri.endsWith(".dsd", ignoreCase = true) ||
           uri.endsWith(".dsf", ignoreCase = true) ||
           uri.endsWith(".dff", ignoreCase = true)
}

fun isDTS(song: Song): Boolean {
    val codec = song.codec?.uppercase() ?: ""
    return codec.contains("DTS") &&
           !codec.contains("AC-3") &&
           !codec.contains("DOLBY") &&
           !codec.contains("TRUEHD") &&
           !codec.contains("ATMOS")
}

fun isDolbyAtmos(song: Song): Boolean {
    val codec = song.codec?.uppercase() ?: ""
    return codec.contains("ATMOS") ||
           codec.contains("EAC3-JOC") ||
           codec.contains("EAC3_JOC") ||
           codec.contains("E-AC-3-JOC") ||
           codec.contains("EC-3-JOC") ||
           codec.contains("EC3-JOC") ||
           codec.contains("JOC") ||
           (codec.contains("AC-4") && codec.contains("IMS")) ||
           (codec.contains("AC4") && codec.contains("IMS"))
}

fun isDolbyDigital(song: Song): Boolean {
    val codec = song.codec?.uppercase() ?: ""
    if (isDolbyAtmos(song) || isDolbyDigitalPlus(song)) return false
    return (codec.contains("AC-3") || codec.contains("AC3") || codec.contains("DOLBY DIGITAL")) &&
           !codec.contains("TRUEHD")
}

fun isDolbyDigitalPlus(song: Song): Boolean {
    val codec = song.codec?.uppercase() ?: ""
    if (isDolbyAtmos(song)) return false
    return (codec.contains("E-AC-3") || codec.contains("EAC3") || codec.contains("EC-3") || codec.contains("EC3") || codec.contains("DOLBY DIGITAL PLUS")) &&
           !codec.contains("TRUEHD")
}

fun isLossyAudio(song: Song): Boolean {
    val codec = song.codec?.uppercase() ?: ""
    if (codec.isEmpty()) return false
    if (isDolbyOrSurround(song)) return false
    val lossyCodecs = listOf("MP3", "AAC", "OGG", "OPUS", "VORBIS", "WMA", "MP2", "AMR", "LC3")
    val isLossyCodec = lossyCodecs.any { codec.contains(it) } &&
                       !codec.contains("LOSSLESS")
    return isLossyCodec
}

fun isCDQuality(song: Song): Boolean {
    if (!isLosslessAudio(song)) return false
    if (isDolbyOrSurround(song)) return false
    if (isDSD(song)) return false
    val sampleRate = song.sampleRate ?: 0
    val channels = song.channels ?: 2
    if (sampleRate == 0) {
        val codec = song.codec?.uppercase() ?: ""
        return codec in listOf("ALAC", "FLAC", "PCM", "WAV", "AIFF")
    }
    if (sampleRate > 48000) return false
    if (channels > 2) return false
    val bitrate = song.bitrate ?: 0
    if (bitrate > 0) {
        val bitrateKbps = bitrate / 1000
        val estimatedBitDepth = if (sampleRate > 0 && channels > 0)
            (bitrateKbps * 1000) / (sampleRate * channels) else 0
        if (estimatedBitDepth >= 20) return false
    }
    return true
}

fun isStudioMaster(song: Song): Boolean {
    if (!isLosslessAudio(song)) return false
    if (isDolbyOrSurround(song)) return false
    if (isDSD(song)) return false
    val sampleRate = song.sampleRate ?: 0
    val bitrate = song.bitrate ?: 0
    val channels = song.channels ?: 2
    if (sampleRate >= 192000 && channels > 0) return true
    if (bitrate > 0 && sampleRate > 0 && channels > 0) {
        val bitrateKbps = bitrate / 1000
        val estimatedBitDepth = (bitrateKbps * 1000) / (sampleRate * channels)
        if (estimatedBitDepth >= 22 && sampleRate >= 96000) return true
    }
    return false
}

fun calculateSongCategories(
    preparedSongs: List<Song>,
    hasDownloadedSongs: Boolean = false
): List<String> {
    val allCategories = mutableListOf("All")

    if (hasDownloadedSongs) {
        allCategories.add("Downloaded")
    }

    if (preparedSongs.any { isStudioMaster(it) }) {
        allCategories.add("Studio Master")
    }

    if (preparedSongs.any { isHiResLossless(it) && !isDolbyOrSurround(it) && !isDSD(it) && !isStudioMaster(it) }) {
        allCategories.add("Hi-Res Lossless")
    }

    if (preparedSongs.any { isCDQuality(it) }) {
        allCategories.add("CD Quality")
    }

    if (preparedSongs.any { isRegularLossless(it) && !isDolbyOrSurround(it) && !isDSD(it) && !isCDQuality(it) && !isStudioMaster(it) }) {
        allCategories.add("Lossless")
    }

    if (preparedSongs.any { isDSD(it) }) {
        allCategories.add("DSD")
    }

    if (preparedSongs.any { isDolbyAtmos(it) }) {
        allCategories.add("Dolby Atmos")
    }

    if (preparedSongs.any { isDolbyDigitalPlus(it) }) {
        allCategories.add("Dolby Digital Plus")
    }

    if (preparedSongs.any { isDolbyDigital(it) }) {
        allCategories.add("Dolby Digital")
    }

    if (preparedSongs.any { isDTS(it) }) {
        allCategories.add("DTS")
    }

    if (preparedSongs.any { isDolbyOrSurround(it) }) {
        allCategories.add("Dolby / Surround")
    }

    if (preparedSongs.any { (it.channels ?: 2) == 1 }) {
        allCategories.add("Mono")
    }

    if (preparedSongs.any { isLossyAudio(it) }) {
        allCategories.add("Lossy")
    }

    if (preparedSongs.any { song ->
        val bitrate = song.bitrate ?: 0
        bitrate >= 320000 && !isLosslessAudio(song) && !isDolbyOrSurround(song)
    }) {
        allCategories.add("High Quality")
    }

    if (preparedSongs.any { song ->
        val bitrate = song.bitrate ?: 0
        bitrate in 128000..319999 && !isLosslessAudio(song) && !isDolbyOrSurround(song)
    }) {
        allCategories.add("Standard")
    }

    if (preparedSongs.any { it.duration < 3 * 60 * 1000 }) {
        allCategories.add("Short (< 3 min)")
    }

    if (preparedSongs.any { it.duration in (3 * 60 * 1000)..(5 * 60 * 1000) }) {
        allCategories.add("Medium (3-5 min)")
    }

    if (preparedSongs.any { it.duration > 5 * 60 * 1000 }) {
        allCategories.add("Long (> 5 min)")
    }

    return allCategories
}

fun filterSongsByCategory(
    preparedSongs: List<Song>,
    selectedCategory: String,
    downloadedSongIds: Set<String> = emptySet()
): List<Song> {
    return when (selectedCategory) {
        "All" -> preparedSongs
        "Downloaded" -> preparedSongs.filter { it.id in downloadedSongIds }

        "Short (< 3 min)" -> preparedSongs.filter { it.duration < 3 * 60 * 1000 }
        "Medium (3-5 min)" -> preparedSongs.filter { it.duration in (3 * 60 * 1000)..(5 * 60 * 1000) }
        "Long (> 5 min)" -> preparedSongs.filter { it.duration > 5 * 60 * 1000 }

        "Studio Master" -> preparedSongs.filter { isStudioMaster(it) }
        "Hi-Res Lossless" -> preparedSongs.filter { isHiResLossless(it) && !isDolbyOrSurround(it) && !isDSD(it) && !isStudioMaster(it) }
        "CD Quality" -> preparedSongs.filter { isCDQuality(it) }
        "Lossless" -> preparedSongs.filter { isRegularLossless(it) && !isDolbyOrSurround(it) && !isDSD(it) && !isCDQuality(it) && !isStudioMaster(it) }
        "Lossy" -> preparedSongs.filter { isLossyAudio(it) }
        "DSD" -> preparedSongs.filter { isDSD(it) }
        "Dolby Atmos" -> preparedSongs.filter { isDolbyAtmos(it) }
        "Dolby Digital Plus" -> preparedSongs.filter { isDolbyDigitalPlus(it) }
        "Dolby Digital" -> preparedSongs.filter { isDolbyDigital(it) }
        "DTS" -> preparedSongs.filter { isDTS(it) }
        "Dolby / Surround" -> preparedSongs.filter { isDolbyOrSurround(it) }
        "Stereo" -> preparedSongs.filter { (it.channels ?: 2) == 2 && !isDolbyOrSurround(it) }
        "Mono" -> preparedSongs.filter { (it.channels ?: 2) == 1 }

        "High Quality" -> preparedSongs.filter { song ->
            val bitrate = song.bitrate ?: 0
            bitrate >= 320000 && !isLosslessAudio(song) && !isDolbyOrSurround(song)
        }

        "Standard" -> preparedSongs.filter { song ->
            val bitrate = song.bitrate ?: 0
            bitrate in 128000..319999 && !isLosslessAudio(song) && !isDolbyOrSurround(song)
        }

        else -> preparedSongs
    }
}

@Composable
fun YearGroupedSongsContent(
    songs: List<Song>,
    albums: List<Album> = emptyList(),
    listState: LazyListState = rememberLazyListState(),
    onSongClick: (Song) -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onPlayNext: (Song) -> Unit = {},
    onToggleFavorite: (Song) -> Unit = {},
    favoriteSongs: Set<String> = emptySet(),
    onGoToArtist: (Artist) -> Unit = {},
    onGoToAlbum: (Album) -> Unit = {},
    onShowSongInfo: (Song) -> Unit,
    onEditSong: ((Song) -> Unit)? = null,
    onAddToBlacklist: (Song) -> Unit,
    onDeleteSong: (Song) -> Unit = {},
    onPlayQueue: (List<Song>) -> Unit = { _ -> },
    onPlayQueueFromIndex: (List<Song>, Int) -> Unit = { _, _ -> },
    onShuffleQueue: (List<Song>) -> Unit = { _ -> },
    currentSong: Song? = null,
    isPlaying: Boolean = false,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback,
    isSelectionMode: Boolean = false,
    selectedSongIds: Set<String> = emptySet(),
    multiSelectionState: chromahub.rhythm.app.features.local.presentation.viewmodel.MultiSelectionStateHolder? = null,
    onSongLongPress: (Song) -> Unit = {},
    onSongSelectionToggle: (Song) -> Unit = {},
    onShowMultiSelectionSheet: () -> Unit = {},
    onRefreshClick: (() -> Unit)? = null,
    bottomPadding: androidx.compose.ui.unit.Dp = 0.dp,
    sortOrder: MusicViewModel.SortOrder = MusicViewModel.SortOrder.TITLE_ASC,
    isStreamingMode: Boolean = false,
    streamingDownloadedSongIds: Set<String> = emptySet(),
    streamingDownloadingSongIds: Set<String> = emptySet(),
    onStreamingToggleDownload: ((Song) -> Unit)? = null,
    unifiedLibraryEnabled: Boolean = false,
    streamingSongIds: Set<String> = emptySet()
) {
    val context = LocalContext.current
    var songForOverflow by remember { mutableStateOf<Song?>(null) }

    val songsByYear by rememberOffMain(emptyList<Pair<String, List<Song>>>(), songs, sortOrder) {
        val groups = songs.groupBy { song ->
            if (song.year > 0) song.year else null
        }
        val sortedYears = groups.keys.sortedByDescending { it ?: Int.MAX_VALUE }
        sortedYears.map { year ->
            val yearSongs = groups[year] ?: emptyList()
            val sortedSongs = when (sortOrder) {
                MusicViewModel.SortOrder.TITLE_ASC -> yearSongs.sortedWith(NaturalSortComparator.comparator<Song> { it.title })
                MusicViewModel.SortOrder.TITLE_DESC -> yearSongs.sortedWith(NaturalSortComparator.comparator<Song> { it.title }.reversed())
                MusicViewModel.SortOrder.ARTIST_ASC,
                MusicViewModel.SortOrder.ARTIST_YEAR_ASC -> yearSongs.sortedWith(NaturalSortComparator.comparator<Song> { it.artist })
                MusicViewModel.SortOrder.ARTIST_DESC,
                MusicViewModel.SortOrder.ARTIST_YEAR_DESC -> yearSongs.sortedWith(NaturalSortComparator.comparator<Song> { it.artist }.reversed())
                MusicViewModel.SortOrder.DATE_ADDED_DESC -> yearSongs.sortedByDescending { it.dateAdded }
                MusicViewModel.SortOrder.DATE_ADDED_ASC -> yearSongs.sortedBy { it.dateAdded }
                MusicViewModel.SortOrder.DATE_MODIFIED_DESC -> yearSongs.sortedByDescending { it.dateModified }
                MusicViewModel.SortOrder.DATE_MODIFIED_ASC -> yearSongs.sortedBy { it.dateModified }
                else -> yearSongs
            }
            val label = year?.toString() ?: context.getString(R.string.library_unknown_year)
            label to sortedSongs
        }
    }

    if (songsByYear.isEmpty()) {
        EmptyState(
            message = context.getString(R.string.library_no_dated_songs),
            subtitle = context.getString(R.string.library_no_dated_songs_desc),
            icon = RhythmIcons.CalendarMonth,
            onRefresh = onRefreshClick
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val canScroll by remember(listState) {
            derivedStateOf { listState.shouldShowScrollbar() }
        }
        val animatedEndPadding by animateDpAsState(
            targetValue = if (canScroll) 36.dp else 16.dp,
            animationSpec = tween(durationMillis = 200)
        )
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = animatedEndPadding,
                top = 16.dp,
                bottom = bottomPadding + 80.dp
            ),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            songsByYear.forEach { (yearLabel, yearSongs) ->
                item(key = "header_$yearLabel", contentType = "yearHeader") {
                    AnimateIn {
                        Text(
                            text = "$yearLabel (${yearSongs.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                        )
                    }
                }
                itemsIndexed(
                    items = yearSongs,
                    key = { _, song -> "datesong_${song.id}" },
                    contentType = { _, _ -> "song" }
                ) { index, song ->
                    AnimateIn {
                        val isSelected = selectedSongIds.contains(song.id)
                        val selectionIndex = multiSelectionState?.getSelectionIndex(song.id)

                        LibrarySongItemWrapper(
                            song = song,
                            onClick = {
                                if (isSelectionMode) {
                                    onSongSelectionToggle(song)
                                } else {
                                    val songIndex = yearSongs.indexOf(song)
                                    if (songIndex >= 0) {
                                        onPlayQueueFromIndex(yearSongs, songIndex)
                                    } else {
                                        onSongClick(song)
                                    }
                                }
                            },
                            onMoreClick = { onAddToPlaylist(song) },
                            onAddToQueue = { onAddToQueue(song) },
                            onPlayNext = { onPlayNext(song) },
                            onToggleFavorite = { onToggleFavorite(song) },
                            isFavorite = favoriteSongs.contains(song.id),
                            onGoToArtist = { onGoToArtist(Artist(id = song.artist.trim(), name = song.artist.trim())) },
                            onGoToAlbum = {
                                val album = albums.findAlbumForSong(song)
                                    ?: song.album.trim().takeIf { it.isNotBlank() }?.let { albumTitle ->
                                        Album(
                                            id = song.albumId.ifBlank { "unknown_$albumTitle" },
                                            title = albumTitle,
                                            artist = song.albumArtist?.takeIf { it.isNotBlank() } ?: song.artist,
                                            artworkUri = song.artworkUri
                                        )
                                    }
                                album?.let { onGoToAlbum(it) }
                            },
                            onShowSongInfo = { onShowSongInfo(song) },
                            onAddToBlacklist = { onAddToBlacklist(song) },
                            onDeleteSong = { onDeleteSong(song) },
                            currentSong = currentSong,
                            isPlaying = isPlaying,
                            haptics = haptics,
                            itemShape = groupedLibraryItemShape(index, yearSongs.size),
                            isSelected = isSelected,
                            isSelectionMode = isSelectionMode,
                            selectionIndex = selectionIndex,
                            onLongPress = { onSongLongPress(song) },
                            isDownloaded = (isStreamingMode || (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingSong(song, streamingSongIds))) && streamingDownloadedSongIds.contains(song.id),
                            isDownloading = (isStreamingMode || (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingSong(song, streamingSongIds))) && streamingDownloadingSongIds.contains(song.id),
                            onToggleDownload = if (isStreamingMode || (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingSong(song, streamingSongIds))) ({ onStreamingToggleDownload?.invoke(song) }) else null,
                            onOverflowClick = { songForOverflow = song }
                        )
                    }
                }
            }
        }

        val dateFastScrollLabelProvider = remember(songsByYear) {
            { index: Int -> songsByYear.getOrNull(index)?.first ?: "" }
        }

        ExpressiveScrollBar(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 4.dp, top = 16.dp, bottom = bottomPadding + 16.dp),
            listState = listState,
            visible = canScroll,
            dragLabelProvider = dateFastScrollLabelProvider
        )
    }

    songForOverflow?.let { targetSong ->
        val targetIsStreaming = isStreamingMode || (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingSong(targetSong, streamingSongIds))
        SongOverflowBottomSheet(
            song = targetSong,
            onDismiss = { songForOverflow = null },
            onPlay = { onSongClick(targetSong) },
            onPlayNext = { onPlayNext(targetSong) },
            onAddToQueue = { onAddToQueue(targetSong) },
            isFavorite = favoriteSongs.contains(targetSong.id),
            onToggleFavorite = { onToggleFavorite(targetSong) },
            onAddToPlaylist = { onAddToPlaylist(targetSong) },
            onGoToAlbum = {
                val album = albums.findAlbumForSong(targetSong)
                    ?: targetSong.album.trim().takeIf { it.isNotBlank() }?.let { albumTitle ->
                        Album(
                            id = targetSong.albumId.ifBlank { "unknown_$albumTitle" },
                            title = albumTitle,
                            artist = targetSong.albumArtist?.takeIf { it.isNotBlank() } ?: targetSong.artist,
                            artworkUri = targetSong.artworkUri
                        )
                    }
                album?.let { onGoToAlbum(it) }
            },
            onGoToArtist = {
                onGoToArtist(Artist(id = targetSong.artist.trim(), name = targetSong.artist.trim()))
            },
            onShowSongInfo = { onShowSongInfo(targetSong) },
            onEditSong = if (!targetIsStreaming) onEditSong?.let { fn -> { fn(targetSong) } } else null,
            onAddToBlacklist = if (!targetIsStreaming) { { onAddToBlacklist(targetSong) } } else null,
            onDeleteSong = if (!targetIsStreaming) { { onDeleteSong(targetSong) } } else null,
            isDownloaded = targetIsStreaming && streamingDownloadedSongIds.contains(targetSong.id),
            isDownloading = targetIsStreaming && streamingDownloadingSongIds.contains(targetSong.id),
            onToggleDownload = if (targetIsStreaming) ({ onStreamingToggleDownload?.invoke(targetSong) }) else null,
            isStreaming = targetIsStreaming
        )
    }
}

@Composable
fun LibraryScanProgressBanner(
    musicViewModel: MusicViewModel,
    modifier: Modifier = Modifier
) {
    val scanProgress by musicViewModel.scanProgress.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val infiniteTransition = rememberInfiniteTransition(label = "scanIconRotation")
            val rotation by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(2000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "rotation"
            )
            
            Icon(
                imageVector = RhythmIcons.Refresh,
                contentDescription = stringResource(R.string.settings_scanning),
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer { rotationZ = rotation }
            )
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when (scanProgress.stage) {
                        is ScanPhase.Songs -> context.getString(R.string.library_scan_songs)
                        is ScanPhase.Incremental -> context.getString(R.string.library_scan_media)
                        is ScanPhase.SavingDb -> context.getString(R.string.library_scan_media)
                        else -> context.getString(R.string.library_scan_media)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                if (scanProgress.total > 0) {
                    Text(
                        text = "${scanProgress.current} / ${scanProgress.total}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
            }
            
            M3CircularLoader(
                modifier = Modifier.size(20.dp),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                strokeWidth = 2f
            )
        }
    }
}




