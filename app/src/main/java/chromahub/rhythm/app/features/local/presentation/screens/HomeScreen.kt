/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3WindowSizeClassApi::class)

package chromahub.rhythm.app.features.local.presentation.screens

import chromahub.rhythm.app.shared.presentation.infinity.InfinityAmbientHeaderGlow
import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonTone
import chromahub.rhythm.app.shared.presentation.infinity.InfinityHapticKind
import chromahub.rhythm.app.shared.presentation.infinity.InfinityPillButton
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurface
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurfaceVariant
import chromahub.rhythm.app.shared.presentation.infinity.InfinityTokens
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinBlurAnimatedText
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinIcons
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinProgressiveScrollBlurEdge
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinPullToRefreshIndicator
import chromahub.rhythm.app.shared.presentation.infinity.performInfinityHaptic
import chromahub.rhythm.app.shared.presentation.infinity.rememberLivingAmbientPalette
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.ui.LocalMiniPlayerPadding
import chromahub.rhythm.app.features.streaming.presentation.components.StreamingServiceStateCard
import chromahub.rhythm.app.features.streaming.data.repository.StreamingServiceSession
import chromahub.rhythm.app.features.streaming.domain.model.StreamingSong
import chromahub.rhythm.app.features.streaming.domain.model.StreamingAlbum
import chromahub.rhythm.app.features.streaming.domain.model.StreamingArtist
import chromahub.rhythm.app.features.streaming.domain.model.StreamingPlaylist
import chromahub.rhythm.app.features.streaming.domain.model.StreamingServiceId
import chromahub.rhythm.app.features.streaming.presentation.model.StreamingServiceOptions
import chromahub.rhythm.app.features.streaming.presentation.viewmodel.StreamingMusicViewModel
import chromahub.rhythm.app.shared.presentation.components.Material3SettingsGroup
import chromahub.rhythm.app.shared.presentation.components.Material3SettingsItem
import chromahub.rhythm.app.features.streaming.presentation.screens.toLibrarySong
import chromahub.rhythm.app.features.streaming.presentation.screens.toLibraryAlbum
import chromahub.rhythm.app.features.streaming.presentation.screens.toLibraryArtist
import chromahub.rhythm.app.util.ArtistSeparator
import chromahub.rhythm.app.util.rememberOffMain
import chromahub.rhythm.app.shared.presentation.viewmodel.rememberMusicViewModel

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.ui.platform.LocalDensity
import java.util.Locale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import chromahub.rhythm.app.core.domain.library.UnifiedLibraryMerger
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.draw.shadow
import androidx.compose.material3.carousel.CarouselDefaults
import androidx.compose.material3.carousel.HorizontalCenteredHeroCarousel
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.HorizontalUncontainedCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import chromahub.rhythm.app.shared.presentation.infinity.infinityPress
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import chromahub.rhythm.app.shared.presentation.components.common.RhythmGuardCard
import chromahub.rhythm.app.shared.data.repository.PlaybackStatsRepository
import chromahub.rhythm.app.shared.data.repository.ReRhythm
import chromahub.rhythm.app.shared.data.repository.ReRhythmMath
import chromahub.rhythm.app.shared.data.repository.StatsTimeRange
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import chromahub.rhythm.app.shared.presentation.components.common.CollapsibleHeaderScreen
import chromahub.rhythm.app.shared.presentation.components.common.HeaderAction
import chromahub.rhythm.app.shared.data.model.AppSettings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import chromahub.rhythm.app.util.PerformIfEnabled
import chromahub.rhythm.app.util.HapticUtils
import chromahub.rhythm.app.util.HapticType
import chromahub.rhythm.app.R
import chromahub.rhythm.app.shared.data.model.Album
import chromahub.rhythm.app.shared.data.model.Artist
import chromahub.rhythm.app.shared.data.model.Song
import chromahub.rhythm.app.shared.presentation.components.player.MiniPlayer
import chromahub.rhythm.app.features.local.presentation.components.settings.HomeSectionOrderBottomSheet
import chromahub.rhythm.app.shared.presentation.components.common.M3PlaceholderType
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveFilledButton
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveFilledTonalButton
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveOutlinedButton
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveFilledIconButton
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveFilledTonalIconButton
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveLargeIconButton
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveCard
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveElevatedCard
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveShapes
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveShapeTarget
import chromahub.rhythm.app.shared.presentation.components.common.rememberExpressiveShapeFor
import chromahub.rhythm.app.shared.presentation.theme.ExpressiveMaterialShape
import chromahub.rhythm.app.shared.presentation.theme.rememberExpressiveShape
import chromahub.rhythm.app.shared.presentation.components.common.RhythmGroupedButton
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonWeighted
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonSize
import chromahub.rhythm.app.shared.presentation.components.common.ActionProgressLoader
import chromahub.rhythm.app.shared.presentation.components.common.NetworkOperationLoader
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveAnimatedCounter
import chromahub.rhythm.app.shared.presentation.components.common.horizontalEdgeBlend

import chromahub.rhythm.app.shared.presentation.components.bottomsheets.AddToPlaylistBottomSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.SongInfoBottomSheet
import chromahub.rhythm.app.shared.presentation.components.AudioQualityBadges
import chromahub.rhythm.app.shared.presentation.components.AudioQualityIcon
import chromahub.rhythm.app.util.ImageUtils
import chromahub.rhythm.app.util.M3ImageUtils
import chromahub.rhythm.app.shared.presentation.viewmodel.AppVersion
import chromahub.rhythm.app.shared.presentation.components.dialogs.CreatePlaylistDialog
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue
import java.time.LocalDate
import java.util.Calendar
import kotlin.random.Random
import androidx.core.text.HtmlCompat
import androidx.compose.ui.res.stringResource
import chromahub.rhythm.app.util.windowScreenWidthDp
import chromahub.rhythm.app.util.windowScreenHeightDp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    musicViewModel: chromahub.rhythm.app.viewmodel.MusicViewModel,
    songs: List<Song>,
    albums: List<Album>,
    artists: List<Artist>,
    recentlyPlayed: List<Song>,
    currentSong: Song?,
    isPlaying: Boolean,
    onSongClick: (Song) -> Unit,
    onAlbumClick: (Album) -> Unit,
    onArtistClick: (Artist) -> Unit,
    onPlayPause: () -> Unit,
    onPlayerClick: () -> Unit,
    onViewAllSongs: () -> Unit,
    onViewAllAlbums: () -> Unit,
    onViewAllArtists: () -> Unit,
    onSkipNext: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onEditSectionsClick: () -> Unit = {},
    onNavigateToLibrary: () -> Unit = {},
    onAddToQueue: (Song) -> Unit = {},
    onAddSongToPlaylist: (Song, String) -> Unit = { _, _ -> },
    onNavigateToPlaylist: (String) -> Unit = {},
    onCreatePlaylist: (String) -> Unit = { _ -> },
    onNavigateToStats: () -> Unit = {},
    onNavigateToRhythmGuard: () -> Unit = {},
    onNavigateToReRhythm: () -> Unit = {},
    onNavigateToArtist: (Artist) -> Unit = {},
    isStreamingMode: Boolean = false,
    unifiedLibraryEnabled: Boolean = false,
    streamingSongIds: Set<String> = emptySet(),
    streamingViewModel: chromahub.rhythm.app.features.streaming.presentation.viewmodel.StreamingMusicViewModel? = null,
    streamingSongs: List<Song> = emptyList(),
    streamingAlbums: List<Album> = emptyList(),
    streamingArtists: List<Artist> = emptyList(),
    streamingPlaylists: List<chromahub.rhythm.app.shared.data.model.Playlist> = emptyList(),
    streamingRecentlyPlayed: List<Song> = emptyList(),
    streamingServiceName: String = "",
    streamingServiceConnected: Boolean = false,
    streamingIsLoading: Boolean = false,
    streamingError: String? = null,
    onConfigureService: (String) -> Unit = {},
    onSwitchToLocalMode: () -> Unit = {},
    onStreamingNavigateToArtist: (chromahub.rhythm.app.features.streaming.domain.model.StreamingArtist) -> Unit = {},
    onStreamingNavigateToAlbum: (chromahub.rhythm.app.features.streaming.domain.model.StreamingAlbum) -> Unit = {},
    onStreamingNavigateToPlaylist: (chromahub.rhythm.app.features.streaming.domain.model.StreamingPlaylist) -> Unit = {},
    onStreamingPlayQueue: (List<chromahub.rhythm.app.features.streaming.domain.model.StreamingSong>, Int, Boolean) -> Unit = { _, _, _ -> },
    onStreamingShuffleQueue: (List<chromahub.rhythm.app.features.streaming.domain.model.StreamingSong>) -> Unit = {}
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val coroutineScope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val isTablet = windowScreenWidthDp() >= 600
    val isLandscapeTablet = isTablet && windowScreenWidthDp() > windowScreenHeightDp()
    val appSettings = remember { AppSettings.getInstance(context) }

    // Home header customization
    val headerDisplayMode by appSettings.homeHeaderDisplayMode.collectAsState()
    val showAppIcon by appSettings.homeShowAppIcon.collectAsState()
    val iconVisibilityMode by appSettings.homeAppIconVisibility.collectAsState()
    val floatingNavigationBar by appSettings.floatingNavigationBar.collectAsState()

    // State for AddToPlaylist bottom sheet
    var showAddToPlaylistSheet by remember { mutableStateOf(false) }
    var selectedSongForPlaylist by remember { mutableStateOf<Song?>(null) }
    val addToPlaylistSheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }

    // Song info bottom sheet state
    var showSongInfoSheet by remember { mutableStateOf(false) }

    // Home section order bottom sheet state
    var showHomeSectionOrderSheet by remember { mutableStateOf(false) }

    val isLibraryRefreshing by musicViewModel.isLibraryRefreshing.collectAsState()
    var streamingIsRefreshing by remember { mutableStateOf(false) }
    LaunchedEffect(streamingIsLoading) {
        if (!streamingIsLoading) streamingIsRefreshing = false
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    var currentDate by remember { mutableStateOf(LocalDate.now()) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                currentDate = LocalDate.now()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val homeStatsRepo = remember(context) { PlaybackStatsRepository.getInstance(context) }
    val homeReRhythmSongs = if (isStreamingMode) streamingSongs else songs
    var activeHomeReRhythm by remember { mutableStateOf<ReRhythm?>(null) }
    LaunchedEffect(currentDate, homeReRhythmSongs, isStreamingMode) {
        activeHomeReRhythm = if (ReRhythmMath.isReRhythmSeason(currentDate)) {
            runCatching {
                homeStatsRepo.loadReRhythm(currentDate.year, homeReRhythmSongs)
            }.getOrNull()
        } else {
            null
        }
    }

    // Pending write request for metadata editing (Android 11+)
    val pendingWriteRequest by musicViewModel.pendingWriteRequest.collectAsState()

    var pendingMetadataEditCompleteCallback by remember { mutableStateOf<((Boolean) -> Unit)?>(null) }

    // Write permission launcher for Android 11+ metadata editing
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

    // Select featured content from all albums (enhanced selection)
    val featuredContent = albums

    // Rank artists by real listening affinity (recently played recency + frequency + library depth), never alphabetically
    val availableArtists = remember(artists, recentlyPlayed, songs) {
        val affinity = mutableMapOf<String, Int>()
        recentlyPlayed.forEachIndexed { idx, song ->
            val key = song.artist.trim().lowercase(Locale.ROOT)
            if (key.isNotEmpty()) {
                val recencyBonus = (recentlyPlayed.size - idx).coerceAtLeast(1)
                affinity[key] = (affinity[key] ?: 0) + 10 + recencyBonus * 2
            }
        }
        val trackCounts = mutableMapOf<String, Int>()
        songs.forEach { song ->
            val key = song.artist.trim().lowercase(Locale.ROOT)
            if (key.isNotEmpty()) {
                trackCounts[key] = (trackCounts[key] ?: 0) + 1
            }
        }
        artists.sortedWith(
            compareByDescending<Artist> { artist ->
                val key = artist.name.trim().lowercase(Locale.ROOT)
                affinity[key] ?: 0
            }.thenByDescending { artist ->
                val key = artist.name.trim().lowercase(Locale.ROOT)
                maxOf(trackCounts[key] ?: 0, artist.numberOfTracks)
            }.thenBy { it.name.lowercase(Locale.ROOT) }
        )
    }

    val quickPicks = songs.take(8)
    val topArtists = availableArtists

    // Enhanced filtering for new releases
    val currentYear = Calendar.getInstance().get(Calendar.YEAR)
    val currentYearReleases = remember(albums, currentYear) {
        albums.filter { it.year == currentYear }
            .ifEmpty {
                albums.sortedByDescending { it.year }.take(6)
            }
    }

    // Enhanced recently added songs
    val recentlyAddedSongs by rememberOffMain(emptyList<Song>(), songs) {
        val oneMonthAgo = Calendar.getInstance().apply { add(Calendar.MONTH, -1) }.timeInMillis
        songs.filter { it.dateAdded >= oneMonthAgo }
            .sortedByDescending { it.dateAdded }
    }

    // Enhanced recently added albums
    val recentlyAddedAlbums by rememberOffMain(emptyList<Album>(), albums, songs) {
        val oneMonthAgo = Calendar.getInstance().apply { add(Calendar.MONTH, -1) }.timeInMillis
        val recentSongIds = songs.filter { it.dateAdded >= oneMonthAgo }.map { it.id }.toSet()
        albums.filter { album ->
            album.songs.any { song -> song.id in recentSongIds }
        }.sortedByDescending { album ->
            album.songs.mapNotNull { song ->
                if (song.id in recentSongIds) song.dateAdded else null
            }.maxOfOrNull { it } ?: 0L
        }
    }



    val homeDownloadedSongs = streamingViewModel?.downloadedSongs?.collectAsState()?.value ?: emptyList()
    val homeDownloadingSongIds = streamingViewModel?.downloadingSongIds?.collectAsState()?.value ?: emptySet()
    val homeDownloadedSongIds = remember(homeDownloadedSongs) { homeDownloadedSongs.map { it.id }.toSet() }

    // Song info bottom sheet
    if (showSongInfoSheet) {
        selectedSongForPlaylist?.let { songForInfo ->
        val songIsStreaming = isStreamingMode || (unifiedLibraryEnabled && UnifiedLibraryMerger.isStreamingSong(songForInfo, streamingSongIds))
        SongInfoBottomSheet(
            song = songForInfo,
            onDismiss = { showSongInfoSheet = false },
            appSettings = AppSettings.getInstance(context),
            isStreamingMode = songIsStreaming,
            isDownloaded = homeDownloadedSongIds.contains(songForInfo.id),
            isDownloading = homeDownloadingSongIds.contains(songForInfo.id),
            onToggleDownload = if (songIsStreaming && streamingViewModel != null) ({
                if (homeDownloadedSongIds.contains(songForInfo.id)) {
                    streamingViewModel.removeDownload(songForInfo.id)
                } else {
                    val orig = streamingViewModel.allSongs.value.firstOrNull { it.id == songForInfo.id }
                        ?: streamingViewModel.recommendations.value.firstOrNull { it.id == songForInfo.id }
                    if (orig != null) {
                        streamingViewModel.downloadSong(orig)
                    } else {
                        streamingViewModel.downloadSongById(songForInfo.id)
                    }
                }
            }) else null,
            onEditSong = { title, artist, album, genre, year, trackNumber, artworkUri, removeArtwork, albumArtist, composer, discNumber, onComplete ->
                pendingMetadataEditCompleteCallback = onComplete
                musicViewModel.saveMetadataChanges(
                    song = songForInfo,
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
    }

    if (showAddToPlaylistSheet) {
        selectedSongForPlaylist?.let { targetSong ->
        val playlists by musicViewModel.playlists.collectAsState()

        AddToPlaylistBottomSheet(
            song = targetSong,
            playlists = playlists,
            onDismissRequest = { showAddToPlaylistSheet = false },
            onAddToPlaylist = { playlist ->
                onAddSongToPlaylist(targetSong, playlist.id)
                coroutineScope.launch {
                    addToPlaylistSheetState.hide()
                }.invokeOnCompletion {
                    if (!addToPlaylistSheetState.isVisible) {
                        showAddToPlaylistSheet = false
                    }
                }
            },
            onCreateNewPlaylist = {
                coroutineScope.launch {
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
    }

    if (showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            onDismiss = { 
                showCreatePlaylistDialog = false
                selectedSongForPlaylist = null
            },
            onConfirm = { name ->
                musicViewModel.createPlaylist(name)
                showCreatePlaylistDialog = false
                selectedSongForPlaylist = null
            },
            song = selectedSongForPlaylist,
            onConfirmWithSong = { name ->
                selectedSongForPlaylist?.let { song ->
                    musicViewModel.createPlaylist(name, listOf(song)) { message ->
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    }
                } ?: run {
                    musicViewModel.createPlaylist(name)
                }
                showCreatePlaylistDialog = false
                selectedSongForPlaylist = null
            }
        )
    }

    if (showHomeSectionOrderSheet) {
        if (isStreamingMode) {
            chromahub.rhythm.app.features.streaming.presentation.components.settings.StreamingHomeSectionOrderBottomSheet(
                onDismiss = { showHomeSectionOrderSheet = false },
                appSettings = AppSettings.getInstance(context)
            )
        } else {
            HomeSectionOrderBottomSheet(
                onDismiss = { showHomeSectionOrderSheet = false },
                appSettings = AppSettings.getInstance(context)
            )
        }
    }

    if (!isStreamingMode) {
        val homePalette = InfinityTokens.palette()
        val homeAmbient = rememberLivingAmbientPalette(currentSong?.artworkUri)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(homePalette.background)
        ) {
            InfinityAmbientHeaderGlow(
                modifier = Modifier.fillMaxWidth(),
                leftColor = if (currentSong?.artworkUri != null) homeAmbient.seamLeft else null,
                rightColor = if (currentSong?.artworkUri != null) homeAmbient.accent else null,
                depth = 260.dp,
                peakAlpha = 0.26f,
            )
            // Open, calm Home — full-bleed hero bleeds behind the status bar
            ModernScrollableContent(
                modifier = Modifier.fillMaxSize(),
                featuredContent = featuredContent,
                albums = albums,
                topArtists = topArtists,
                newReleases = currentYearReleases,
                recentlyAddedSongs = recentlyAddedSongs,
                recentlyAddedAlbums = recentlyAddedAlbums,
                recentlyPlayed = recentlyPlayed,
                songs = songs,
                onSongClick = onSongClick,
                onAlbumClick = onAlbumClick,
                onArtistClick = { artist: Artist ->
                    onNavigateToArtist(artist)
                },
                onViewAllSongs = onViewAllSongs,
                onViewAllAlbums = onViewAllAlbums,
                onViewAllArtists = onViewAllArtists,
                onSearchClick = onSearchClick,
                onSettingsClick = onSettingsClick,
                onEditSectionsClick = { showHomeSectionOrderSheet = true },
                onNavigateToLibrary = onNavigateToLibrary,
                onNavigateToPlaylist = onNavigateToPlaylist,
                onNavigateToStats = onNavigateToStats,
                onNavigateToRhythmGuard = onNavigateToRhythmGuard,
                musicViewModel = musicViewModel,
                coroutineScope = coroutineScope,
                isRefreshing = isLibraryRefreshing,
                onRefresh = {
                    musicViewModel.refreshLibrary(showMediaScanLoader = false)
                }
            )
        }
        return
    }

    CollapsibleHeaderScreen(
        title = if (isStreamingMode) context.getString(R.string.streaming_integration_title) else "",
        headerDisplayMode = headerDisplayMode,
        alwaysCollapsed = false,
        showAppIcon = false,
        iconVisibilityMode = iconVisibilityMode,
        headerContentSpacing = 0.dp,
        headerContent = null,
        headerActions = buildList {
            val showReorder = !isLandscapeTablet
            val showSettings = !isTablet && floatingNavigationBar

            if (showReorder) {
                add(
                    HeaderAction(
                        icon = RhythmIcons.Edit,
                        contentDescription = context.getString(R.string.cd_reorder_home_sections),
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                            showHomeSectionOrderSheet = true
                        }
                    )
                )
            }
            if (showSettings) {
                add(
                    HeaderAction(
                        icon = RhythmIcons.Settings,
                        contentDescription = context.getString(R.string.home_settings_cd),
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                            onSettingsClick()
                        }
                    )
                )
            }
        },
    ) { modifier ->
        if (isStreamingMode) {
            StreamingHomeBody(
                modifier = modifier
                    .fillMaxSize()
                    .padding(bottom = if (currentSong != null) 0.dp else 0.dp),
                streamingViewModel = streamingViewModel,
                songs = streamingSongs,
                albums = streamingAlbums,
                artists = streamingArtists,
                playlists = streamingPlaylists,
                recentlyPlayed = if (streamingRecentlyPlayed.isNotEmpty()) streamingRecentlyPlayed else recentlyPlayed,
                serviceName = streamingServiceName,
                serviceConnected = streamingServiceConnected,
                isLoading = streamingIsLoading,
                errorMessage = streamingError,
                onConfigureService = onConfigureService,
                onSwitchToLocalMode = onSwitchToLocalMode,
                onNavigateToArtist = onStreamingNavigateToArtist,
                onNavigateToAlbum = onStreamingNavigateToAlbum,
                onNavigateToPlaylist = onStreamingNavigateToPlaylist,
                onPlayQueue = onStreamingPlayQueue,
                onShuffleQueue = onStreamingShuffleQueue,
                onViewAllArtists = onViewAllArtists,
                onNavigateToLibrary = onNavigateToLibrary,
                onSongClick = onSongClick,
                onNavigateToStats = onNavigateToStats,
                onNavigateToRhythmGuard = onNavigateToRhythmGuard,
                musicViewModel = musicViewModel,
                coroutineScope = coroutineScope,
                isRefreshing = streamingIsRefreshing,
                onRefresh = {
                    streamingIsRefreshing = true
                    streamingViewModel?.refreshHome()
                }
            )
        } else {
            ModernScrollableContent(
                modifier = modifier
                    .fillMaxSize()
                    .padding(bottom = if (currentSong != null) 0.dp else 0.dp),
                featuredContent = featuredContent,
                albums = albums,
                topArtists = topArtists,
                newReleases = currentYearReleases,
                recentlyAddedSongs = recentlyAddedSongs,
                recentlyAddedAlbums = recentlyAddedAlbums,
                recentlyPlayed = recentlyPlayed,
                songs = songs,
                onSongClick = onSongClick,
                onAlbumClick = onAlbumClick,
                onArtistClick = { artist: Artist ->
                    onNavigateToArtist(artist)
                },
                onViewAllSongs = onViewAllSongs,
                onViewAllAlbums = onViewAllAlbums,
                onViewAllArtists = onViewAllArtists,
                onSearchClick = onSearchClick,
                onSettingsClick = onSettingsClick,
                onNavigateToLibrary = onNavigateToLibrary,
                onNavigateToPlaylist = onNavigateToPlaylist,
                onNavigateToStats = onNavigateToStats,
                onNavigateToRhythmGuard = onNavigateToRhythmGuard,
                musicViewModel = musicViewModel,
                coroutineScope = coroutineScope,
                isRefreshing = isLibraryRefreshing,
                onRefresh = {
                    musicViewModel.refreshLibrary(showMediaScanLoader = false)
                }
            )
        }
    }
}

/**
 * Go-mode (streaming) home body.
 *
 * Renders streaming content through the exact same local Modern* card language:
 * streaming models are converted to local model types by the caller, and play
 * actions are routed back to the streaming view model (which hands off to the
 * shared local player via the playback handler).
 */
@Composable
private fun StreamingHomeBody(
    modifier: Modifier = Modifier,
    streamingViewModel: chromahub.rhythm.app.features.streaming.presentation.viewmodel.StreamingMusicViewModel?,
    songs: List<Song>,
    albums: List<Album>,
    artists: List<Artist>,
    playlists: List<chromahub.rhythm.app.shared.data.model.Playlist>,
    recentlyPlayed: List<Song>,
    serviceName: String,
    serviceConnected: Boolean,
    isLoading: Boolean,
    errorMessage: String?,
    onConfigureService: (String) -> Unit,
    onSwitchToLocalMode: () -> Unit = {},
    onNavigateToArtist: (chromahub.rhythm.app.features.streaming.domain.model.StreamingArtist) -> Unit,
    onNavigateToAlbum: (chromahub.rhythm.app.features.streaming.domain.model.StreamingAlbum) -> Unit,
    onNavigateToPlaylist: (chromahub.rhythm.app.features.streaming.domain.model.StreamingPlaylist) -> Unit,
    onPlayQueue: (List<chromahub.rhythm.app.features.streaming.domain.model.StreamingSong>, Int, Boolean) -> Unit,
    onShuffleQueue: (List<chromahub.rhythm.app.features.streaming.domain.model.StreamingSong>) -> Unit,
    onViewAllArtists: () -> Unit,
    onNavigateToLibrary: () -> Unit,
    onSongClick: (Song) -> Unit,
    onNavigateToStats: () -> Unit = {},
    onNavigateToRhythmGuard: () -> Unit = {},
    musicViewModel: chromahub.rhythm.app.viewmodel.MusicViewModel,
    coroutineScope: CoroutineScope,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {}
) {
    val context = LocalContext.current
    val windowSizeClass = calculateWindowSizeClass(context as android.app.Activity)
    val widthSizeClass = windowSizeClass.widthSizeClass
    val heightSizeClass = windowSizeClass.heightSizeClass
    val scrollState = rememberScrollState()

    val appSettings = AppSettings.getInstance(context)
    val showDiscoverCarousel by appSettings.homeShowDiscoverCarousel.collectAsState()
    val discoverItemCount by appSettings.homeDiscoverItemCount.collectAsState()
    val discoverShowAlbumName by appSettings.homeDiscoverShowAlbumName.collectAsState()
    val discoverShowArtistName by appSettings.homeDiscoverShowArtistName.collectAsState()
    val discoverShowYear by appSettings.homeDiscoverShowYear.collectAsState()
    val discoverShowPlayButton by appSettings.homeDiscoverShowPlayButton.collectAsState()
    val discoverShowGradient by appSettings.homeDiscoverShowGradient.collectAsState()
    val showRhythmGuardSection by appSettings.streamingHomeShowRhythmGuard.collectAsState()
    val showRhythmStatsSection by appSettings.streamingHomeShowRhythmStats.collectAsState()

    val rhythmGuardMode by appSettings.rhythmGuardMode.collectAsState()
    val rhythmGuardAge by appSettings.rhythmGuardAge.collectAsState()
    val rhythmGuardAlertThresholdMinutes by appSettings.rhythmGuardAlertThresholdMinutes.collectAsState()
    val rhythmGuardTimeoutUntilMs by appSettings.rhythmGuardTimeoutUntilMs.collectAsState()
    val dailyListeningStats by appSettings.dailyListeningStats.collectAsState()
    val persistedSongsPlayed by appSettings.songsPlayed.collectAsState()
    val listeningTimeMs by appSettings.listeningTime.collectAsState()

    val rhythmGuardPolicy = remember(rhythmGuardAge) { appSettings.getRhythmGuardPolicy(rhythmGuardAge) }
    val rhythmGuardRecommendedMinutes = when (rhythmGuardMode) {
        AppSettings.RHYTHM_GUARD_MODE_MANUAL -> rhythmGuardAlertThresholdMinutes
            .takeIf { it > 0 }
            ?: rhythmGuardPolicy.recommendedDailyMinutes
        else -> rhythmGuardPolicy.recommendedDailyMinutes
    }
    val playbackStatsRepository = remember(context) { PlaybackStatsRepository.getInstance(context) }
    var todayListeningMinutes by remember { mutableIntStateOf(0) }

    val currentProgress by musicViewModel.progress.collectAsState()
    val currentDurationMs by musicViewModel.duration.collectAsState()
    val currentIsPlaying by musicViewModel.isPlaying.collectAsState()

    LaunchedEffect(dailyListeningStats, persistedSongsPlayed, listeningTimeMs, currentProgress, currentDurationMs, currentIsPlaying) {
        val todaySummary = runCatching {
            playbackStatsRepository.loadSummary(StatsTimeRange.TODAY)
        }.getOrNull()
        val dbDurationMs = todaySummary?.totalDurationMs ?: 0L
        val activeSessionDurationMs = if (currentIsPlaying && currentDurationMs > 0) {
            (currentProgress * currentDurationMs).toLong()
        } else {
            0L
        }
        val totalMs = dbDurationMs + activeSessionDurationMs
        todayListeningMinutes = (totalMs / 60000L).toInt().coerceAtLeast(0)
    }

    val horizontalPadding = when (widthSizeClass) {
        WindowWidthSizeClass.Compact -> 20.dp
        WindowWidthSizeClass.Medium -> 48.dp
        WindowWidthSizeClass.Expanded -> 64.dp
        else -> 20.dp
    }
    val sectionSpacing = when (widthSizeClass) {
        WindowWidthSizeClass.Compact -> when (heightSizeClass) {
            WindowHeightSizeClass.Compact -> 32.dp
            else -> 40.dp
        }
        WindowWidthSizeClass.Medium -> when (heightSizeClass) {
            WindowHeightSizeClass.Compact -> 48.dp
            else -> 56.dp
        }
        WindowWidthSizeClass.Expanded -> when (heightSizeClass) {
            WindowHeightSizeClass.Compact -> 52.dp
            else -> 64.dp
        }
        else -> 40.dp
    }

    val vm = streamingViewModel
    val rawAllSongs = vm?.allSongs?.collectAsState()?.value ?: emptyList()
    val rawRecommendations = vm?.recommendations?.collectAsState()?.value ?: emptyList()
    val rawNewReleases = vm?.newReleases?.collectAsState()?.value ?: emptyList()
    val rawArtists = vm?.followedArtists?.collectAsState()?.value ?: emptyList()
    val rawPlaylists = vm?.savedPlaylists?.collectAsState()?.value ?: emptyList()
    val rawDownloadedSongs = vm?.downloadedSongs?.collectAsState()?.value ?: emptyList()
    val rawDownloadedAlbums = vm?.downloadedAlbums?.collectAsState()?.value ?: emptyList()
    val rawDownloadedArtists = vm?.downloadedArtists?.collectAsState()?.value ?: emptyList()
    val syncProgress = vm?.syncProgress?.collectAsState()?.value ?: chromahub.rhythm.app.features.streaming.presentation.viewmodel.StreamingSyncProgress()
    val isSyncing = syncProgress.isSyncing

    val streamingSongById by rememberOffMain(emptyMap<String, StreamingSong>(), rawAllSongs, rawRecommendations, rawNewReleases, rawDownloadedSongs) {
        (rawAllSongs + rawRecommendations + rawNewReleases.flatMap { it.tracks } + rawDownloadedSongs)
            .distinctBy { it.id }
            .associateBy { it.id }
    }
    val streamingAlbumById = remember(rawNewReleases, rawDownloadedAlbums) {
        (rawNewReleases + rawDownloadedAlbums).distinctBy { it.id }.associateBy { it.id }
    }
    val streamingArtistById = remember(rawArtists, rawDownloadedArtists) {
        (rawArtists + rawDownloadedArtists).distinctBy { it.id }.associateBy { it.id }
    }
    val streamingPlaylistById = remember(rawPlaylists) { rawPlaylists.associateBy { it.id } }

    val offlineMode by appSettings.offlineMode.collectAsState()
    val isVmOnline = vm?.isOnline?.collectAsState()?.value ?: true
    val isEffectivelyOffline = !serviceConnected || offlineMode || !isVmOnline

    val effectiveSongs = remember(isSyncing, isEffectivelyOffline, rawDownloadedSongs, songs) {
        if (isSyncing || isEffectivelyOffline) {
            rawDownloadedSongs.map { it.toLibrarySong() }
        } else {
            songs
        }
    }
    val effectiveAlbums = remember(isSyncing, isEffectivelyOffline, rawDownloadedAlbums, albums) {
        if (isSyncing || isEffectivelyOffline) {
            rawDownloadedAlbums.map { it.toLibraryAlbum(emptyList()) }
        } else {
            albums
        }
    }
    val effectiveArtists = remember(isSyncing, isEffectivelyOffline, rawDownloadedArtists, effectiveSongs, effectiveAlbums, artists) {
        if (isSyncing || isEffectivelyOffline) {
            rawDownloadedArtists.map {
                it.toLibraryArtist(
                    librarySongs = effectiveSongs,
                    libraryAlbums = effectiveAlbums,
                    separatorEnabled = false,
                    separatorDelimiters = ""
                )
            }
        } else {
            artists
        }
    }
    val effectiveRecentlyPlayed = remember(isSyncing, isEffectivelyOffline, rawDownloadedSongs, recentlyPlayed) {
        if (isSyncing || isEffectivelyOffline) {
            val downloadedIds = rawDownloadedSongs.map { it.id }.toSet()
            recentlyPlayed.filter { it.id in downloadedIds }
        } else {
            recentlyPlayed
        }
    }
    val hasStreamingContent = effectiveSongs.isNotEmpty() ||
        effectiveAlbums.isNotEmpty() ||
        effectiveArtists.isNotEmpty() ||
        effectiveRecentlyPlayed.isNotEmpty()

    val hasLoadedHomeContent = vm?.hasLoadedHomeContent?.collectAsState()?.value ?: false
    val hasLoadedLibrary = vm?.hasLoadedLibrary?.collectAsState()?.value ?: false
    LaunchedEffect(vm, hasLoadedHomeContent) {
        if (vm != null && !hasLoadedHomeContent) {
            vm.loadHomeContent()
        }
    }
    LaunchedEffect(vm, hasLoadedLibrary) {
        if (vm != null && !hasLoadedLibrary) {
            vm.loadLibrary()
        }
    }

    val playQueueFromMapped: (List<Song>, Int, Boolean) -> Unit = { mappedSongs, startIndex, shuffle ->
        val originals = mappedSongs.mapNotNull { streamingSongById[it.id] }
        if (originals.isNotEmpty()) onPlayQueue(originals, startIndex, shuffle)
    }

    val serviceSessions = vm?.serviceSessions?.collectAsState()?.value ?: emptyMap()
    val isAuthenticated = vm?.isAuthenticated?.collectAsState()?.value ?: false
    val hasOfflineContent = rawDownloadedSongs.isNotEmpty() || rawDownloadedAlbums.isNotEmpty()
    val hasConfiguredSession = serviceSessions.values.any { it.serverUrl.isNotBlank() }

    if (!hasConfiguredSession && !hasOfflineContent) {
        StreamingHomeWelcomeContent(
            modifier = modifier.fillMaxSize(),
            serviceSessions = serviceSessions,
            isAuthenticated = isAuthenticated,
            onConfigureService = onConfigureService,
            onSwitchToLocalMode = onSwitchToLocalMode
        )
        return
    }

    val pullToRefreshState = rememberPullToRefreshState()
    val isListAtTop by remember { derivedStateOf { scrollState.value == 0 } }
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        state = pullToRefreshState,
        enabled = isListAtTop,
        modifier = modifier.fillMaxSize(),
        indicator = {
            OxytocinPullToRefreshIndicator(
                state = pullToRefreshState,
                isRefreshing = isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    ) {
        if (!hasStreamingContent) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState),
                contentAlignment = Alignment.Center
            ) {
                when {
                    isEffectivelyOffline || !serviceConnected || errorMessage != null -> {
                        EmptyState(
                            message = context.getString(R.string.streaming_home_selected_service_unavailable),
                            icon = RhythmIcons.Connectivity.WifiOff,
                            subtitle = errorMessage?.takeIf { it.isNotBlank() }
                                ?: context.getString(
                                    R.string.streaming_home_connect_selected_service,
                                    serviceName.ifBlank { context.getString(R.string.streaming_not_selected) }
                                ),
                            actionLabel = context.getString(R.string.streaming_service_setup_reconnect),
                            onRefresh = { onConfigureService(serviceName) }
                        )
                    }
                    isSyncing || isLoading -> {
                        EmptyState(
                            message = context.getString(R.string.streaming_library_syncing),
                            icon = MaterialSymbolIcon("sync"),
                            subtitle = context.getString(R.string.streaming_home_no_content_hint),
                            actionLabel = null,
                            onRefresh = null
                        )
                    }
                    else -> {
                        ModernEmptyState(
                            icon = MaterialSymbolIcon("cloud_sync", filled = true),
                            title = context.getString(R.string.streaming_home_no_content_title),
                            subtitle = context.getString(R.string.streaming_home_no_content_hint)
                        )
                    }
                }
            }
        } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(sectionSpacing)
        ) {
        if (showDiscoverCarousel && effectiveAlbums.isNotEmpty()) {
            ModernFeaturedSection(
                albums = effectiveAlbums.take(discoverItemCount),
                onAlbumClick = { album ->
                    streamingAlbumById[album.id]?.let(onNavigateToAlbum)
                },
                showAlbumName = discoverShowAlbumName,
                showArtistName = discoverShowArtistName,
                showYear = discoverShowYear,
                showPlayButton = discoverShowPlayButton,
                showGradient = discoverShowGradient,
                widthSizeClass = widthSizeClass,
                heightSizeClass = heightSizeClass,
                onPlayAlbum = { album ->
                    playQueueFromMapped(album.songs, 0, false)
                }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding),
            verticalArrangement = Arrangement.spacedBy(sectionSpacing)
        ) {
        if (!isEffectivelyOffline && errorMessage != null && !syncProgress.isSyncing && !isLoading) {
            StreamingServiceStateCard(
                title = errorMessage,
                subtitle = context.getString(R.string.streaming_home_widget_empty_hint),
                actionText = context.getString(R.string.streaming_service_setup_reconnect),
                onAction = {
                    vm?.clearError()
                    onConfigureService(serviceName)
                }
            )
        }

        val isTablet = widthSizeClass != WindowWidthSizeClass.Compact || windowScreenWidthDp() >= 600
        val isLandscapeTablet = isTablet && windowScreenWidthDp() > windowScreenHeightDp()
        val sectionOrder by appSettings.streamingHomeSectionOrder.collectAsState()
        val showRecentlyPlayed by appSettings.streamingHomeShowRecentlyPlayed.collectAsState()
        val showArtists by appSettings.streamingHomeShowArtists.collectAsState()
        val showNewReleases by appSettings.streamingHomeShowNewReleases.collectAsState()
        val showRecommended by appSettings.streamingHomeShowRecommended.collectAsState()

        @Composable
        fun RenderStreamingSection(sectionId: String) {
            when (sectionId) {
                "RECENTLY_PLAYED" -> {
                    if (effectiveRecentlyPlayed.isNotEmpty()) {
                        ModernRecentlyPlayedSection(
                            recentlyPlayed = effectiveRecentlyPlayed,
                            onSongClick = onSongClick,
                            musicViewModel = musicViewModel,
                            coroutineScope = coroutineScope,
                            widthSizeClass = widthSizeClass,
                            heightSizeClass = heightSizeClass
                        )
                    }
                }
                "NEW_RELEASES" -> {
                    if (effectiveAlbums.isNotEmpty()) {
                        Column {
                            ModernSectionTitle(
                                title = if (isSyncing || isEffectivelyOffline) stringResource(R.string.streaming_downloaded_albums) else context.getString(R.string.home_new_releases),
                                subtitle = null,
                                onPlayAll = {
                                    playQueueFromMapped(effectiveAlbums.flatMap { it.songs }, 0, false)
                                }
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            val streamingAlbumsListState = rememberLazyListState()
                            LazyRow(
                                state = streamingAlbumsListState,
                                modifier = Modifier.horizontalEdgeBlend(
                                    lazyListState = streamingAlbumsListState,
                                    fadeWidth = 16.dp
                                ),
                                contentPadding = PaddingValues(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                items(
                                    items = effectiveAlbums,
                                    key = { "streaming_album_${it.id}" }
                                ) { album ->
                                    ModernAlbumCard(
                                        album = album,
                                        onClick = { clickedAlbum ->
                                            streamingAlbumById[clickedAlbum.id]?.let { raw ->
                                                onNavigateToAlbum(raw)
                                            }
                                        },
                                        widthSizeClass = widthSizeClass,
                                        heightSizeClass = heightSizeClass,
                                        onPlayClick = { clickedAlbum ->
                                            playQueueFromMapped(clickedAlbum.songs, 0, false)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                "ARTISTS" -> {
                    if (effectiveArtists.isNotEmpty()) {
                        Column {
                            ModernSectionTitle(
                                title = context.getString(R.string.home_top_artists),
                                subtitle = null,
                                viewAllAction = onViewAllArtists
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            val streamingArtistsListState = rememberLazyListState()
                            LazyRow(
                                state = streamingArtistsListState,
                                modifier = Modifier.horizontalEdgeBlend(
                                    lazyListState = streamingArtistsListState,
                                    fadeWidth = 16.dp
                                ),
                                contentPadding = PaddingValues(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                items(
                                    items = effectiveArtists,
                                    key = { "streaming_artist_${it.id}" }
                                ) { artist ->
                                    ModernArtistCard(
                                        artist = artist,
                                        songs = artist.songs,
                                        onClick = {
                                            streamingArtistById[artist.id]?.let { raw ->
                                                onNavigateToArtist(raw)
                                            }
                                        },
                                        widthSizeClass = widthSizeClass,
                                        heightSizeClass = heightSizeClass,
                                        onPlayClick = { clickedArtist ->
                                            playQueueFromMapped(clickedArtist.songs, 0, false)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                "RECOMMENDED", "DISCOVER" -> {
                    if (!isSyncing && effectiveSongs.isNotEmpty()) {
                        ModernRecommendedSection(
                            recommendedSongs = effectiveSongs,
                            artists = effectiveArtists,
                            onSongClick = { song ->
                                val index = effectiveSongs.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                                playQueueFromMapped(effectiveSongs, index, false)
                            },
                            onPlayClick = { songsToPlay ->
                                playQueueFromMapped(songsToPlay, 0, false)
                            }
                        )
                    }
                }
                "RHYTHM_GUARD" -> {
                    if (hasStreamingContent && showRhythmGuardSection && rhythmGuardMode != AppSettings.RHYTHM_GUARD_MODE_OFF) {
                        val rhythmGuardTimeoutRemainingMs = (rhythmGuardTimeoutUntilMs - System.currentTimeMillis()).coerceAtLeast(0L)
                        val isRhythmGuardTimeoutActive = rhythmGuardTimeoutRemainingMs > 0L

                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            ModernSectionTitle(
                                title = stringResource(id = R.string.settings_rhythm_guard),
                                subtitle = stringResource(id = R.string.settings_rhythm_guard_list_desc)
                            )
                            RhythmGuardCard(
                                rhythmGuardMode = rhythmGuardMode,
                                rhythmGuardRecommendedMinutes = rhythmGuardRecommendedMinutes,
                                todayListeningMinutes = todayListeningMinutes,
                                isGuardTimeoutActive = isRhythmGuardTimeoutActive,
                                guardTimeoutRemainingMs = rhythmGuardTimeoutRemainingMs,
                                onCardClick = onNavigateToRhythmGuard
                            )
                        }
                    }
                }
                "STATS", "RHYTHM_STATS" -> {
                    if (!isSyncing && hasStreamingContent && showRhythmStatsSection) {
                        ModernListeningStatsSection(onClick = onNavigateToStats)
                    }
                }
            }
        }

        fun isStreamingSectionVisible(sectionId: String): Boolean = when (sectionId) {
            "RECENTLY_PLAYED" -> showRecentlyPlayed && effectiveRecentlyPlayed.isNotEmpty()
            "NEW_RELEASES" -> showNewReleases && effectiveAlbums.isNotEmpty()
            "ARTISTS" -> showArtists && effectiveArtists.isNotEmpty()
            "RECOMMENDED", "DISCOVER" -> showRecommended && !isSyncing && effectiveSongs.isNotEmpty()
            "RHYTHM_GUARD" -> hasStreamingContent && showRhythmGuardSection && rhythmGuardMode != AppSettings.RHYTHM_GUARD_MODE_OFF
            "STATS", "RHYTHM_STATS" -> !isSyncing && hasStreamingContent && showRhythmStatsSection
            else -> false
        }

        if (isLandscapeTablet) {
            val visibleSections = sectionOrder.filter { it != "DISCOVER" && isStreamingSectionVisible(it) }
            val leftSections = visibleSections.filterIndexed { index, _ -> index % 2 == 0 }
            val rightSections = visibleSections.filterIndexed { index, _ -> index % 2 == 1 }

            if (visibleSections.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(sectionSpacing)
                    ) {
                        for (sectionId in leftSections) {
                            RenderStreamingSection(sectionId)
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(sectionSpacing)
                    ) {
                        for (sectionId in rightSections) {
                            RenderStreamingSection(sectionId)
                        }
                    }
                }
            }
        } else {
            for (sectionId in sectionOrder) {
                if (sectionId != "DISCOVER" && isStreamingSectionVisible(sectionId)) {
                    RenderStreamingSection(sectionId)
                }
            }
        }

        Spacer(
            modifier = Modifier.height(24.dp + LocalMiniPlayerPadding.current.calculateBottomPadding())
        )
        }
    }
    }
    }
}

@Composable
private fun StreamingHomeWelcomeContent(
    modifier: Modifier = Modifier,
    serviceSessions: Map<String, StreamingServiceSession>,
    isAuthenticated: Boolean,
    onConfigureService: (String) -> Unit,
    onSwitchToLocalMode: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val appSettings = remember { AppSettings.getInstance(context) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_launcher_foreground),
                        contentDescription = "Oxytocin",
                        modifier = Modifier.size(100.dp)
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Oxytocin",
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontSize = 42.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.width(6.dp))

                        Text(
                            text = stringResource(R.string.splashscreen_go),
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontSize = 42.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Text(
                    text = if (isAuthenticated) {
                        stringResource(R.string.streaming_status_ready_to_connect)
                    } else {
                        stringResource(R.string.streaming_status_not_connected)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Button(
                    onClick = {
                        HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                        onSwitchToLocalMode()
                    }
                ) {
                    Text(text = stringResource(R.string.streaminghomescreen_leave_go_mode))
                }
            }
        }

        item {
            val settingsItems = remember(serviceSessions) {
                StreamingServiceOptions.defaults.map { service ->
                    val isConnected = serviceSessions[service.id]?.isConnected == true

                    Material3SettingsItem(
                        leadingContent = {
                            val providerIconRes = when (service.id) {
                                StreamingServiceId.SUBSONIC -> R.drawable.ic_subsonic
                                StreamingServiceId.JELLYFIN -> R.drawable.ic_jellyfin
                                else -> null
                            }
                            if (providerIconRes != null) {
                                Image(
                                    painter = painterResource(id = providerIconRes),
                                    contentDescription = null,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        },
                        title = {
                            Text(
                                text = stringResource(id = service.nameRes),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        description = {
                            Text(
                                text = stringResource(id = service.descriptionRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingContent = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        appSettings.setStreamingService(service.id)
                                        onConfigureService(service.id)
                                    }
                                ) {
                                    Text(
                                        text = if (isConnected) {
                                            stringResource(id = R.string.streaming_manage)
                                        } else {
                                            stringResource(id = R.string.streaming_connect)
                                        }
                                    )
                                }
                            }
                        },
                        onClick = {
                            appSettings.setStreamingService(service.id)
                            onConfigureService(service.id)
                        }
                    )
                }
            }

            Material3SettingsGroup(items = settingsItems)
        }

        item {
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}


@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ModernScrollableContent(
    modifier: Modifier = Modifier,
    featuredContent: List<Album>,
    albums: List<Album>,
    topArtists: List<Artist>,
    newReleases: List<Album>,
    recentlyAddedSongs: List<Song>,
    recentlyAddedAlbums: List<Album>,
    recentlyPlayed: List<Song>,
    songs: List<Song>,
    onSongClick: (Song) -> Unit,
    onAlbumClick: (Album) -> Unit,
    onArtistClick: (Artist) -> Unit,
    onViewAllSongs: () -> Unit,
    onViewAllAlbums: () -> Unit,
    onViewAllArtists: () -> Unit,
    onSearchClick: () -> Unit,
    onSettingsClick: () -> Unit = {},
    onEditSectionsClick: () -> Unit = {},
    onNavigateToLibrary: () -> Unit = {},
    onNavigateToPlaylist: (String) -> Unit = {},
    onNavigateToStats: () -> Unit = {},
    onNavigateToRhythmGuard: () -> Unit = {},
    musicViewModel: chromahub.rhythm.app.viewmodel.MusicViewModel,
    coroutineScope: CoroutineScope,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {}
) {
    val context = LocalContext.current
    val windowSizeClass = calculateWindowSizeClass(context as android.app.Activity)
    val widthSizeClass = windowSizeClass.widthSizeClass
    val heightSizeClass = windowSizeClass.heightSizeClass
    val scrollState = rememberScrollState()
    val allSongs by musicViewModel.filteredSongs.collectAsState()

    // Home Screen Customization Settings
    val appSettings = AppSettings.getInstance(context)
    val sectionOrder by appSettings.homeSectionOrder.collectAsState()
    val showRecentlyPlayed by appSettings.homeShowRecentlyPlayed.collectAsState()
    val showDiscoverCarousel by appSettings.homeShowDiscoverCarousel.collectAsState()
    val showArtists by appSettings.homeShowArtists.collectAsState()
    val showNewReleases by appSettings.homeShowNewReleases.collectAsState()
    val showRecentlyAdded by appSettings.homeShowRecentlyAdded.collectAsState()
    val showRecommended by appSettings.homeShowRecommended.collectAsState()
    val showListeningStats by appSettings.homeShowListeningStats.collectAsState()
    val discoverItemCount by appSettings.homeDiscoverItemCount.collectAsState()
    val recentlyPlayedCount by appSettings.homeRecentlyPlayedCount.collectAsState()
    val artistsCount by appSettings.homeArtistsCount.collectAsState()
    val newReleasesCount by appSettings.homeNewReleasesCount.collectAsState()
    val recentlyAddedCount by appSettings.homeRecentlyAddedCount.collectAsState()
    val recommendedCount by appSettings.homeRecommendedCount.collectAsState()

    // Rhythm Guard States (pulled up from LazyColumn block)
    val rhythmGuardMode by appSettings.rhythmGuardMode.collectAsState()
    val showRhythmGuardWidget by appSettings.homeShowRhythmGuard.collectAsState()
    val rhythmGuardAge by appSettings.rhythmGuardAge.collectAsState()
    val rhythmGuardAlertThresholdMinutes by appSettings.rhythmGuardAlertThresholdMinutes.collectAsState()
    val rhythmGuardTimeoutUntilMs by appSettings.rhythmGuardTimeoutUntilMs.collectAsState()
    val dailyListeningStats by appSettings.dailyListeningStats.collectAsState()
    val persistedSongsPlayed by appSettings.songsPlayed.collectAsState()
    val listeningTimeMs by appSettings.listeningTime.collectAsState()

    val rhythmGuardPolicy = remember(rhythmGuardAge) { appSettings.getRhythmGuardPolicy(rhythmGuardAge) }
    val rhythmGuardRecommendedMinutes = when (rhythmGuardMode) {
        AppSettings.RHYTHM_GUARD_MODE_MANUAL -> rhythmGuardAlertThresholdMinutes
            .takeIf { it > 0 }
            ?: rhythmGuardPolicy.recommendedDailyMinutes
        else -> rhythmGuardPolicy.recommendedDailyMinutes
    }
    val playbackStatsRepository = remember(context) { PlaybackStatsRepository.getInstance(context) }
    var todayListeningMinutes by remember { mutableIntStateOf(0) }

    val currentProgress by musicViewModel.progress.collectAsState()
    val currentDurationMs by musicViewModel.duration.collectAsState()
    val currentIsPlaying by musicViewModel.isPlaying.collectAsState()

    LaunchedEffect(dailyListeningStats, persistedSongsPlayed, listeningTimeMs, currentProgress, currentDurationMs, currentIsPlaying) {
        val todaySummary = runCatching {
            playbackStatsRepository.loadSummary(StatsTimeRange.TODAY)
        }.getOrNull()
        val dbDurationMs = todaySummary?.totalDurationMs ?: 0L
        val activeSessionDurationMs = if (currentIsPlaying && currentDurationMs > 0) {
            (currentProgress * currentDurationMs).toLong()
        } else {
            0L
        }
        val totalMs = dbDurationMs + activeSessionDurationMs
        todayListeningMinutes = (totalMs / 60000L).toInt().coerceAtLeast(0)
    }

    // Discover widget card content visibility settings
    val discoverShowAlbumName by appSettings.homeDiscoverShowAlbumName.collectAsState()
    val discoverShowArtistName by appSettings.homeDiscoverShowArtistName.collectAsState()
    val discoverShowYear by appSettings.homeDiscoverShowYear.collectAsState()
    val discoverShowPlayButton by appSettings.homeDiscoverShowPlayButton.collectAsState()
    val discoverShowGradient by appSettings.homeDiscoverShowGradient.collectAsState()

    // Enhanced artist computation
    val availableArtists = remember(topArtists) {
        val collaborationSeparators = listOf(
            ", ", ",", " & ", " and ", "&", " feat. ", " featuring ", " ft. ",
            " with ", " x ", " X ", " + ", " vs ", " VS ", " / ", ";", " · "
        )

        val collaborationRegex = collaborationSeparators
            .map { Regex.escape(it) }
            .joinToString("|")
            .toRegex(RegexOption.IGNORE_CASE)

        topArtists.filter { artist ->
            !artist.name.contains(collaborationRegex)
        }
    }

    // Featured albums with stable ID preservation across library & background metadata updates
    var currentFeaturedAlbums by remember { mutableStateOf<List<Album>>(emptyList()) }

    // Synchronize currentFeaturedAlbums when library/albums change without reshuffling
    LaunchedEffect(albums, discoverItemCount) {
        if (albums.isEmpty()) {
            currentFeaturedAlbums = emptyList()
            return@LaunchedEffect
        }
        val eligibleAlbums = albums.filter { it.artworkUri != null }.ifEmpty { albums }
        val targetCount = discoverItemCount.coerceAtLeast(1)
        if (currentFeaturedAlbums.isEmpty()) {
            currentFeaturedAlbums = eligibleAlbums.shuffled().take(targetCount)
        } else {
            val albumsById = eligibleAlbums.associateBy { it.id }
            val updated = currentFeaturedAlbums.mapNotNull { albumsById[it.id] }
            if (updated.size < targetCount && eligibleAlbums.size > updated.size) {
                val existingIds = updated.map { it.id }.toSet()
                val remaining = eligibleAlbums.filter { it.id !in existingIds }.shuffled()
                currentFeaturedAlbums = (updated + remaining).take(targetCount)
            } else if (updated.size > targetCount) {
                currentFeaturedAlbums = updated.take(targetCount)
            } else if (updated.isNotEmpty()) {
                currentFeaturedAlbums = updated
            } else {
                currentFeaturedAlbums = eligibleAlbums.shuffled().take(targetCount)
            }
        }
    }

    val latestAlbums by rememberUpdatedState(albums)
    val latestDiscoverItemCount by rememberUpdatedState(discoverItemCount)
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(45000)
                val currentList = latestAlbums.filter { it.artworkUri != null }.ifEmpty { latestAlbums }
                val targetCount = latestDiscoverItemCount.coerceAtLeast(1)
                if (currentList.isNotEmpty()) {
                    currentFeaturedAlbums = if (currentList.size > targetCount) {
                        currentList.shuffled().take(targetCount)
                    } else {
                        currentList.shuffled()
                    }
                }
            }
        }
    }

    val lazyListState = rememberLazyListState()
    val isTablet = widthSizeClass != WindowWidthSizeClass.Compact || windowScreenWidthDp() >= 600
    val isLandscapeTablet = isTablet && windowScreenWidthDp() > windowScreenHeightDp()

    val horizontalPadding = when (widthSizeClass) {
        WindowWidthSizeClass.Compact -> 20.dp
        WindowWidthSizeClass.Medium -> 48.dp
        WindowWidthSizeClass.Expanded -> 64.dp
        else -> 20.dp
    }
    val sectionSpacing = when (widthSizeClass) {
        WindowWidthSizeClass.Compact -> when (heightSizeClass) {
            WindowHeightSizeClass.Compact -> 32.dp
            else -> 40.dp
        }
        WindowWidthSizeClass.Medium -> when (heightSizeClass) {
            WindowHeightSizeClass.Compact -> 48.dp
            else -> 56.dp
        }
        WindowWidthSizeClass.Expanded -> when (heightSizeClass) {
            WindowHeightSizeClass.Compact -> 52.dp
            else -> 64.dp
        }
        else -> 40.dp
    }

    Surface(
        modifier = modifier,
        color = Color.Transparent
    ) {
        val pullToRefreshState = rememberPullToRefreshState()
        val isListAtTop by remember { derivedStateOf { lazyListState.firstVisibleItemIndex == 0 && lazyListState.firstVisibleItemScrollOffset == 0 } }
        // Strict cross-shelf deduplication so the same songs/albums never repeat across Home
        val heroAlbumIds = remember(currentFeaturedAlbums) { currentFeaturedAlbums.map { it.id }.toSet() }
        val heroSongIds = remember(currentFeaturedAlbums) { currentFeaturedAlbums.flatMap { it.songs }.map { it.id }.toSet() }
        val recentlyPlayedRemainder = remember(recentlyPlayed, heroSongIds, recentlyPlayedCount) {
            recentlyPlayed
                .distinctBy { it.id }
                .filter { it.id !in heroSongIds }
                .take(recentlyPlayedCount)
        }
        val usedSongIds = remember(heroSongIds, recentlyPlayedRemainder) {
            heroSongIds + recentlyPlayedRemainder.map { it.id }.toSet()
        }
        val tasteArtistWeights = remember(recentlyPlayed) {
            val weights = mutableMapOf<String, Int>()
            recentlyPlayed.forEachIndexed { idx, s ->
                val key = s.artist.trim().lowercase(Locale.ROOT)
                if (key.isNotEmpty()) {
                    weights[key] = (weights[key] ?: 0) + (recentlyPlayed.size - idx).coerceAtLeast(1) + 4
                }
            }
            weights
        }
        val topArtistsRanked = remember(availableArtists, tasteArtistWeights, artistsCount) {
            if (tasteArtistWeights.isEmpty()) {
                availableArtists.take(artistsCount)
            } else {
                availableArtists.sortedWith(
                    compareByDescending<Artist> {
                        tasteArtistWeights[it.name.trim().lowercase(Locale.ROOT)] ?: 0
                    }.thenByDescending { it.numberOfTracks }
                ).take(artistsCount)
            }
        }
        val pickedForYouSongs = remember(allSongs, tasteArtistWeights, usedSongIds, recommendedCount) {
            allSongs
                .asSequence()
                .distinctBy { it.id }
                .filter { it.id !in usedSongIds }
                .sortedWith(
                    compareByDescending<Song> { s ->
                        val artBonus = if (s.artworkUri != null) 8 else 0
                        val tasteBonus = tasteArtistWeights[s.artist.trim().lowercase(Locale.ROOT)] ?: 0
                        val yearBonus = if (s.year >= 2022) 2 else 0
                        tasteBonus * 3 + artBonus + yearBonus
                    }.thenByDescending { it.dateAdded }
                )
                .take(recommendedCount.coerceIn(6, 12))
                .toList()
        }
        val dedupedNewReleases = remember(newReleases, heroAlbumIds, newReleasesCount) {
            newReleases.filter { it.id !in heroAlbumIds }.take(newReleasesCount)
        }
        val dedupedRecentlyAddedAlbums = remember(recentlyAddedAlbums, heroAlbumIds, dedupedNewReleases, recentlyAddedCount) {
            val shownNewReleaseIds = dedupedNewReleases.map { it.id }.toSet()
            recentlyAddedAlbums
                .filter { it.id !in heroAlbumIds && it.id !in shownNewReleaseIds }
                .take(recentlyAddedCount)
        }

        val homeProgBlurEnabled by appSettings.progressiveScrollBlur.collectAsState()
        val homeProgHazeState = rememberHazeState()
        Box(modifier = Modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            state = pullToRefreshState,
            enabled = isListAtTop,
            modifier = Modifier.fillMaxSize(),
            indicator = {
                OxytocinPullToRefreshIndicator(
                    state = pullToRefreshState,
                    isRefreshing = isRefreshing,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        ) {
        LazyColumn(
            state = lazyListState,
            modifier = Modifier
                .fillMaxSize()
                .then(if (homeProgBlurEnabled) Modifier.hazeSource(state = homeProgHazeState) else Modifier),
            verticalArrangement = Arrangement.spacedBy(26.dp),
            contentPadding = PaddingValues(
                top = 0.dp,
                bottom = 48.dp + LocalMiniPlayerPadding.current.calculateBottomPadding(),
            )
        ) {

        @Composable
        fun RenderLocalSection(sectionId: String) {
            when (sectionId) {
                "RECENTLY_PLAYED" -> {
                    if (showRecentlyPlayed && recentlyPlayedRemainder.isNotEmpty()) {
                        ModernRecentlyPlayedSection(
                            recentlyPlayed = recentlyPlayedRemainder,
                            onSongClick = onSongClick,
                            musicViewModel = musicViewModel,
                            coroutineScope = coroutineScope,
                            widthSizeClass = widthSizeClass,
                            heightSizeClass = heightSizeClass
                        )
                    }
                }
                "ARTISTS" -> {
                    if (showArtists) {
                        if (topArtistsRanked.isNotEmpty()) {
                            ModernArtistsSection(
                                artists = topArtistsRanked,
                                songs = allSongs,
                                onArtistClick = onArtistClick,
                                onViewAllArtists = onViewAllArtists,
                                widthSizeClass = widthSizeClass,
                                heightSizeClass = heightSizeClass
                            )
                        } else {
                            Column {
                                ModernSectionTitle(
                                    title = context.getString(R.string.home_artists),
                                    subtitle = null,
                                    viewAllAction = onViewAllArtists
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                ModernEmptyState(
                                    icon = RhythmIcons.ArtistFilled,
                                    title = context.getString(R.string.home_no_artists),
                                    subtitle = context.getString(R.string.home_no_artists_desc),
                                    iconSize = 32.dp
                                )
                            }
                        }
                    }
                }
                "NEW_RELEASES" -> {
                    if (showNewReleases && dedupedNewReleases.isNotEmpty()) {
                        Column {
                            ModernSectionTitle(
                                title = context.getString(R.string.home_new_releases),
                                subtitle = null,
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            val newReleasesListState = rememberLazyListState()
                            LazyRow(
                                state = newReleasesListState,
                                modifier = Modifier.horizontalEdgeBlend(
                                    lazyListState = newReleasesListState,
                                    fadeWidth = 16.dp
                                ),
                                contentPadding = PaddingValues(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(
                                    items = dedupedNewReleases,
                                    key = { "newrelease_${it.id}" },
                                    contentType = { "album" }
                                ) { album ->
                                    ModernAlbumCard(
                                        album = album,
                                        onClick = { onAlbumClick(album) },
                                        widthSizeClass = widthSizeClass,
                                        heightSizeClass = heightSizeClass
                                    )
                                }
                            }
                        }
                    }
                }
                "RECENTLY_ADDED" -> {
                    if (showRecentlyAdded && dedupedRecentlyAddedAlbums.isNotEmpty()) {
                        Column {
                            ModernSectionTitle(
                                title = context.getString(R.string.home_recently_added),
                                subtitle = null,
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            val recentlyAddedListState = rememberLazyListState()
                            LazyRow(
                                state = recentlyAddedListState,
                                modifier = Modifier.horizontalEdgeBlend(
                                    lazyListState = recentlyAddedListState,
                                    fadeWidth = 16.dp
                                ),
                                contentPadding = PaddingValues(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(
                                    items = dedupedRecentlyAddedAlbums,
                                    key = { "recentalbum_${it.id}" },
                                    contentType = { "album" }
                                ) { album ->
                                    ModernAlbumCard(
                                        album = album,
                                        onClick = { onAlbumClick(album) },
                                        widthSizeClass = widthSizeClass,
                                        heightSizeClass = heightSizeClass
                                    )
                                }
                            }
                        }
                    }
                }
                "RECOMMENDED" -> {
                    if (pickedForYouSongs.isNotEmpty()) {
                        OxytocinPickedForYouShelf(
                            songs = pickedForYouSongs,
                            onSongClick = onSongClick,
                        )
                    }
                }
                "RHYTHM_GUARD" -> {
                    if (showRhythmGuardWidget && rhythmGuardMode != AppSettings.RHYTHM_GUARD_MODE_OFF) {
                        val rhythmGuardTimeoutRemainingMs = (rhythmGuardTimeoutUntilMs - System.currentTimeMillis()).coerceAtLeast(0L)
                        val isRhythmGuardTimeoutActive = rhythmGuardTimeoutRemainingMs > 0L

                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            ModernSectionTitle(
                                title = stringResource(id = R.string.settings_rhythm_guard),
                                subtitle = stringResource(id = R.string.settings_rhythm_guard_list_desc)
                            )
                            RhythmGuardCard(
                                rhythmGuardMode = rhythmGuardMode,
                                rhythmGuardRecommendedMinutes = rhythmGuardRecommendedMinutes,
                                todayListeningMinutes = todayListeningMinutes,
                                isGuardTimeoutActive = isRhythmGuardTimeoutActive,
                                guardTimeoutRemainingMs = rhythmGuardTimeoutRemainingMs,
                                onCardClick = onNavigateToRhythmGuard
                            )
                        }
                    }
                }
                "STATS" -> {
                    if (showListeningStats) {
                        ModernListeningStatsSection(onClick = onNavigateToStats)
                    }
                }
            }
        }

        fun isLocalSectionVisible(sectionId: String): Boolean = when (sectionId) {
            "RECENTLY_PLAYED" -> showRecentlyPlayed && recentlyPlayedRemainder.isNotEmpty()
            "ARTISTS" -> showArtists && availableArtists.isNotEmpty()
            "NEW_RELEASES" -> showNewReleases && dedupedNewReleases.isNotEmpty()
            "RECENTLY_ADDED" -> showRecentlyAdded && dedupedRecentlyAddedAlbums.isNotEmpty()
            "RECOMMENDED" -> pickedForYouSongs.isNotEmpty()
            "RHYTHM_GUARD" -> showRhythmGuardWidget && rhythmGuardMode != AppSettings.RHYTHM_GUARD_MODE_OFF
            "STATS" -> showListeningStats
            else -> false
        }

        if (isLandscapeTablet) {
            if (showDiscoverCarousel && sectionOrder.contains("DISCOVER")) {
                item(key = "section_discover") {
                    if (currentFeaturedAlbums.isNotEmpty()) {
                        ModernFeaturedSection(
                            albums = currentFeaturedAlbums,
                            onAlbumClick = onAlbumClick,
                            showAlbumName = discoverShowAlbumName,
                            showArtistName = discoverShowArtistName,
                            showYear = discoverShowYear,
                            showPlayButton = discoverShowPlayButton,
                            showGradient = discoverShowGradient,
                            widthSizeClass = widthSizeClass,
                            heightSizeClass = heightSizeClass
                        )
                    } else {
                        Box(modifier = Modifier.padding(horizontal = horizontalPadding)) {
                            ModernEmptyState(
                                icon = RhythmIcons.AlbumFilled,
                                title = context.getString(R.string.home_no_featured_albums),
                                subtitle = context.getString(R.string.home_no_featured_albums_desc),
                                iconSize = 32.dp
                            )
                        }
                    }
                }
            }

            val visibleSections = sectionOrder.filter { it != "DISCOVER" && isLocalSectionVisible(it) }
            val leftSections = visibleSections.filterIndexed { index, _ -> index % 2 == 0 }
            val rightSections = visibleSections.filterIndexed { index, _ -> index % 2 == 1 }

            if (visibleSections.isNotEmpty()) {
                item(key = "two_column_home_sections") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPadding),
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(sectionSpacing)
                        ) {
                            for (sectionId in leftSections) {
                                RenderLocalSection(sectionId)
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(sectionSpacing)
                        ) {
                            for (sectionId in rightSections) {
                                RenderLocalSection(sectionId)
                            }
                        }
                    }
                }
            }
        } else {
            if (!showDiscoverCarousel || currentFeaturedAlbums.isEmpty()) {
                item(key = "home_status_bar_spacer") {
                    Spacer(modifier = Modifier.statusBarsPadding())
                }
            }
            sectionOrder.forEach { sectionId ->
                when (sectionId) {
                    "DISCOVER" -> {
                        if (showDiscoverCarousel) {
                            item(key = "section_discover") {
                                Column {
                                    if (currentFeaturedAlbums.isNotEmpty()) {
                                        ModernFeaturedSection(
                                            albums = currentFeaturedAlbums,
                                            onAlbumClick = onAlbumClick,
                                            showAlbumName = discoverShowAlbumName,
                                            showArtistName = discoverShowArtistName,
                                            showYear = discoverShowYear,
                                            showPlayButton = discoverShowPlayButton,
                                            showGradient = discoverShowGradient,
                                            widthSizeClass = widthSizeClass,
                                            heightSizeClass = heightSizeClass
                                        )
                                    } else {
                                        Box(modifier = Modifier.padding(horizontal = horizontalPadding)) {
                                            ModernEmptyState(
                                                icon = RhythmIcons.AlbumFilled,
                                                title = context.getString(R.string.home_no_featured_albums),
                                                subtitle = context.getString(R.string.home_no_featured_albums_desc),
                                                iconSize = 32.dp
                                            )
                                        }
                                    }
                                    if (!sectionOrder.contains("RECOMMENDED") && pickedForYouSongs.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(24.dp))
                                        Box(modifier = Modifier.padding(horizontal = horizontalPadding)) {
                                            OxytocinPickedForYouShelf(
                                                songs = pickedForYouSongs,
                                                onSongClick = onSongClick,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        if (isLocalSectionVisible(sectionId)) {
                            item(key = "section_${sectionId.lowercase()}") {
                                Box(modifier = Modifier.padding(horizontal = horizontalPadding)) {
                                    RenderLocalSection(sectionId)
                                }
                            }
                        }
                    }
                }
            }
        }

            // Bottom Footer: clean borderless Customize Home pill
            item(key = "home_bottom_controls_footer") {
                val footerPalette = InfinityTokens.palette()
                val footerView = androidx.compose.ui.platform.LocalView.current
                val editSrc = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPadding)
                        .padding(top = 4.dp, bottom = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    InfinitySurface(
                        variant = InfinitySurfaceVariant.PILL,
                        shape = CircleShape,
                        borderWidth = 0.dp,
                        modifier = Modifier
                            .height(44.dp)
                            .infinityPress(editSrc, pressedScale = 0.95f)
                            .clickable(interactionSource = editSrc, indication = null) {
                                performInfinityHaptic(footerView, InfinityHapticKind.TICK)
                                onEditSectionsClick()
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = RhythmIcons.Edit,
                                contentDescription = context.getString(R.string.cd_reorder_home_sections),
                                tint = footerPalette.foreground.copy(alpha = 0.88f),
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Customize Home",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = footerPalette.foreground,
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
        }
        OxytocinProgressiveScrollBlurEdge(
            hazeState = homeProgHazeState,
            enabled = homeProgBlurEnabled,
            visible = !isListAtTop,
            fromTop = true,
            height = 76.dp,
            modifier = Modifier.align(Alignment.TopCenter),
        )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ModernRecentlyPlayedSection(
    recentlyPlayed: List<Song>,
    onSongClick: (Song) -> Unit,
    musicViewModel: chromahub.rhythm.app.viewmodel.MusicViewModel,
    coroutineScope: CoroutineScope,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    heightSizeClass: WindowHeightSizeClass = WindowHeightSizeClass.Medium
) {
    val context = LocalContext.current
    Column {
        ModernSectionTitle(
            title = context.getString(R.string.home_recently_played),
            subtitle = null,
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (recentlyPlayed.isNotEmpty()) {
            val isTablet = widthSizeClass != WindowWidthSizeClass.Compact
            if (isTablet) {
                // Grid layout for tablets - better use of space
                val gridColumns = when (widthSizeClass) {
                    WindowWidthSizeClass.Medium -> 2
                    WindowWidthSizeClass.Expanded -> 3
                    else -> 2
                }
                val gridState = rememberLazyGridState()
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridColumns),
                    state = gridState,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.height(300.dp)
                ) {
                    items(
                        items = recentlyPlayed,
                        key = { "recentplay_${it.id}" },
                        contentType = { "song" }
                    ) { song ->
                        ModernRecentSongCard(
                            song = song,
                            onClick = { onSongClick(song) },
                            widthSizeClass = widthSizeClass,
                            heightSizeClass = heightSizeClass
                        )
                    }
                }
            } else {
                // Frameless horizontal artwork shelf (zero 2015 boxed tiles!)
                val shelfState = rememberLazyListState()
                val palette = InfinityTokens.palette()
                LazyRow(
                    state = shelfState,
                    modifier = Modifier.horizontalEdgeBlend(
                        lazyListState = shelfState,
                        fadeWidth = 14.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(
                        items = recentlyPlayed.take(12),
                        key = { "recentplay_shelf_${it.id}" },
                        contentType = { "song" },
                    ) { song ->
                        val tileSrc = remember { MutableInteractionSource() }
                        Column(
                            modifier = Modifier
                                .width(136.dp)
                                .infinityPress(tileSrc, pressedScale = 0.95f)
                                .clickable(interactionSource = tileSrc, indication = null) {
                                    onSongClick(song)
                                },
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(136.dp)
                                    .clip(RoundedCornerShape(18.dp)),
                            ) {
                                M3ImageUtils.TrackImage(
                                    imageUrl = song.artworkUri,
                                    trackName = song.title,
                                    shape = RoundedCornerShape(18.dp),
                                    applyExpressiveShape = false,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = song.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.foreground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = song.artist,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.mutedForeground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Empty state for recently played
            ModernEmptyState(
                icon = MaterialSymbolIcon("history", filled = true),
                title = context.getString(R.string.home_no_recent_activity),
                subtitle = context.getString(R.string.home_no_recent_activity_desc),
                iconSize = 32.dp
            )
        }
    }
}

@Composable
private fun ModernRecentSongCard(
    song: Song,
    onClick: () -> Unit,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    heightSizeClass: WindowHeightSizeClass = WindowHeightSizeClass.Medium
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val (cardWidth, cardHeight) = when (widthSizeClass) {
        WindowWidthSizeClass.Compact -> when (heightSizeClass) {
            WindowHeightSizeClass.Compact -> 160.dp to 70.dp
            else -> 180.dp to 80.dp
        }
        WindowWidthSizeClass.Medium -> when (heightSizeClass) {
            WindowHeightSizeClass.Compact -> Dp.Unspecified to 90.dp
            else -> Dp.Unspecified to 95.dp
        }
        WindowWidthSizeClass.Expanded -> when (heightSizeClass) {
            WindowHeightSizeClass.Compact -> Dp.Unspecified to 100.dp
            else -> Dp.Unspecified to 100.dp
        }
        else -> 180.dp to 80.dp
    }

    val cardModifier = if (cardWidth == Dp.Unspecified) {
        Modifier
            .fillMaxWidth()
            .height(cardHeight)
    } else {
        Modifier
            .width(cardWidth)
            .height(cardHeight)
    }

    ExpressiveCard(
        onClick = {
            HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
            onClick()
        },
        modifier = cardModifier,
        colors = CardDefaults.cardColors(
            containerColor = chromahub.rhythm.app.shared.presentation.infinity.InfinityTokens.palette().fillCard
        ),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            M3ImageUtils.TrackImage(
                imageUrl = song.artworkUri,
                trackName = song.title,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(52.dp),
                applyExpressiveShape = false
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = song.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = RhythmIcons.Play,
                contentDescription = context.getString(R.string.cd_play),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun ModernSectionTitle(
    title: String,
    subtitle: String? = null,
    viewAllAction: (() -> Unit)? = null,
    onPlayAll: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val palette = InfinityTokens.palette()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 20.sp,
                    letterSpacing = (-0.4).sp,
                ),
                fontWeight = FontWeight.Bold,
                color = palette.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            subtitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedForeground,
                    modifier = Modifier.padding(top = 2.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onPlayAll != null) {
                val playSrc = remember { MutableInteractionSource() }
                InfinitySurface(
                    variant = InfinitySurfaceVariant.PILL,
                    shape = CircleShape,
                    customTint = palette.fillCard,
                    borderWidth = 0.dp,
                    modifier = Modifier
                        .height(32.dp)
                        .infinityPress(playSrc, pressedScale = 0.92f)
                        .clickable(interactionSource = playSrc, indication = null) {
                            HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                            onPlayAll()
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = RhythmIcons.Play,
                            contentDescription = context.getString(R.string.action_play),
                            tint = palette.foreground,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = context.getString(R.string.action_play),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.foreground,
                        )
                    }
                }
            }

            viewAllAction?.let { action ->
                val seeAllSrc = remember { MutableInteractionSource() }
                InfinitySurface(
                    variant = InfinitySurfaceVariant.PILL,
                    shape = CircleShape,
                    customTint = palette.fillCard,
                    borderWidth = 0.dp,
                    modifier = Modifier
                        .height(30.dp)
                        .infinityPress(seeAllSrc, pressedScale = 0.92f)
                        .clickable(interactionSource = seeAllSrc, indication = null) {
                            HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                            action()
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(start = 11.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "See all",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.mutedForeground,
                        )
                        Icon(
                            imageVector = MaterialSymbolIcon("chevron_right"),
                            contentDescription = context.getString(R.string.ui_view_all),
                            tint = palette.mutedForeground,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun ModernFeaturedSection(
    albums: List<Album>,
    onAlbumClick: (Album) -> Unit,
    showAlbumName: Boolean = true,
    showArtistName: Boolean = true,
    showYear: Boolean = true,
    showPlayButton: Boolean = true,
    showGradient: Boolean = true,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    heightSizeClass: WindowHeightSizeClass = WindowHeightSizeClass.Medium,
    onPlayAlbum: ((Album) -> Unit)? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val viewModel = rememberMusicViewModel()

    val screenWidth = windowScreenWidthDp().dp
    val isTablet = widthSizeClass != WindowWidthSizeClass.Compact
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    if (isTablet) {
        val carouselState = rememberCarouselState { albums.size }

        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    if (albums.isNotEmpty() && !carouselState.isScrollInProgress) {
                        coroutineScope.launch {
                            carouselState.scrollToItem(carouselState.currentItem.coerceIn(0, albums.lastIndex))
                        }
                    }
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }

        LaunchedEffect(albums.size, lifecycleOwner) {
            if (albums.size > 1) {
                lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    while (true) {
                        delay(4500)
                        if (!carouselState.isScrollInProgress) {
                            val nextItem = (carouselState.currentItem + 1) % albums.size
                            carouselState.animateScrollToItem(
                                nextItem,
                                animationSpec = tween(durationMillis = 800)
                            )
                        }
                    }
                }
            }
        }

        val carouselHeight = when (heightSizeClass) {
            WindowHeightSizeClass.Compact -> 240.dp
            else -> 280.dp
        }
        val preferredItemWidth = when (widthSizeClass) {
            WindowWidthSizeClass.Expanded -> 360.dp
            else -> 280.dp
        }
        val horizontalPadding = when (widthSizeClass) {
            WindowWidthSizeClass.Expanded -> 32.dp
            else -> 16.dp
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 32.dp, bottom = 8.dp)
        ) {
            HorizontalMultiBrowseCarousel(
                state = carouselState,
                preferredItemWidth = preferredItemWidth,
                itemSpacing = 16.dp,
                contentPadding = PaddingValues(horizontal = horizontalPadding),
                minSmallItemWidth = 48.dp,
                maxSmallItemWidth = 140.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(carouselHeight)
            ) { page ->
                val album = albums.getOrNull(page) ?: return@HorizontalMultiBrowseCarousel
                Card(
                    onClick = {
                        HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                        onAlbumClick(album)
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .maskClip(MaterialTheme.shapes.extraLarge),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        M3ImageUtils.AlbumArt(
                            imageUrl = album.artworkUri,
                            albumName = album.title,
                            modifier = Modifier.fillMaxSize(),
                            applyExpressiveShape = false
                        )

                        if (showGradient) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color.Transparent,
                                                MaterialTheme.colorScheme.surface.copy(alpha = 0.35f),
                                                MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                                                MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                                            ),
                                            startY = 0f,
                                            endY = Float.POSITIVE_INFINITY
                                        )
                                    )
                            )
                        }

                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            if (showAlbumName) {
                                Text(
                                    text = album.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (showArtistName) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = album.artist,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (showPlayButton) {
                                    Button(
                                        onClick = {
                                            HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                                            if (onPlayAlbum != null) onPlayAlbum(album) else viewModel.playAlbum(album)
                                        },
                                        shape = RoundedCornerShape(percent = 50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color.White.copy(alpha = 0.22f),
                                            contentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp),
                                        modifier = Modifier.height(44.dp)
                                    ) {
                                        Text(
                                            text = context.getString(R.string.action_play),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.width(8.dp))
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (showYear && album.year > 0) {
                                        Text(
                                            text = album.year.toString(),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                            modifier = Modifier.padding(end = 4.dp)
                                        )
                                    }
                                    album.songs.firstOrNull()?.let { firstSong ->
                                        AudioQualityIcon(song = firstSong)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        // Full-bleed cinema hero: crossfaded ambient backdrop (ZERO vertical seam) +
        // swipeable transparent gesture pager + blur-animated editorial overlay (ZERO mid-word clipping)
        val pagerState = rememberPagerState { albums.size }
        val cardHeight = when (heightSizeClass) {
            WindowHeightSizeClass.Compact -> 290.dp
            else -> 410.dp
        }
        val palette = InfinityTokens.palette()
        val activePage = pagerState.currentPage.coerceIn(0, albums.lastIndex)
        val activeAlbum = albums[activePage]
        val heroAmbient = rememberLivingAmbientPalette(activeAlbum.artworkUri)
        val heroHazeState = rememberHazeState()
        val activeMetaSuffix = if (showYear && activeAlbum.year > 0) " · ${activeAlbum.year}" else ""
        val activeArtistLine = buildString {
            if (showArtistName) append(activeAlbum.artist)
            append(activeMetaSuffix)
        }.trimStart(' ', '·')

        LaunchedEffect(albums.size, lifecycleOwner) {
            if (albums.size > 1) {
                lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    while (true) {
                        delay(5200)
                        if (!pagerState.isScrollInProgress) {
                            val next = (pagerState.currentPage + 1) % albums.size
                            pagerState.animateScrollToPage(next, animationSpec = tween(durationMillis = 720))
                        }
                    }
                }
            }
        }

        var lastHeroIdx by remember { mutableIntStateOf(activePage) }
        var heroSwipeDir by remember { mutableIntStateOf(1) }
        LaunchedEffect(activePage) {
            if (activePage != lastHeroIdx) {
                heroSwipeDir = if (activePage > lastHeroIdx) 1 else -1
                lastHeroIdx = activePage
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(cardHeight)
                    .clipToBounds(),
            ) {
                // Soft hero-matched ambient glow bleeding smoothly behind the hero dissolve
                InfinityAmbientHeaderGlow(
                    modifier = Modifier.fillMaxWidth(),
                    leftColor = heroAmbient.seamLeft,
                    rightColor = heroAmbient.accent,
                    depth = 340.dp,
                    peakAlpha = 0.28f,
                )

                // Layer 1 (RAW live blur source — NO Offscreen DstIn, NO dark scrims inside hazeSource!)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .hazeSource(state = heroHazeState),
                ) {
                    AnimatedContent(
                        targetState = activeAlbum,
                        contentKey = { it.id },
                        transitionSpec = {
                            (fadeIn(tween(380, easing = chromahub.rhythm.app.shared.presentation.infinity.InfinityMotion.EasePhysical)) +
                                androidx.compose.animation.scaleIn(
                                    initialScale = 1.025f,
                                    animationSpec = tween(420, easing = chromahub.rhythm.app.shared.presentation.infinity.InfinityMotion.EasePhysical),
                                )) togetherWith
                                fadeOut(tween(280))
                        },
                        modifier = Modifier.fillMaxSize(),
                        label = "oxytocin_home_hero_art",
                    ) { album ->
                        val offsetFrac = pagerState.currentPageOffsetFraction
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    translationX = -offsetFrac * 18f
                                },
                        ) {
                            if (album.artworkUri != null) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(album.artworkUri)
                                        .crossfade(220)
                                        .build(),
                                    contentDescription = album.title,
                                    contentScale = ContentScale.Crop,
                                    alignment = Alignment.TopCenter,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                M3ImageUtils.AlbumArt(
                                    imageUrl = null,
                                    albumName = album.title,
                                    applyExpressiveShape = false,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }

                // Bottom dissolve into Home background (sibling AFTER hazeSource so Play refracts real artwork colors!)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.00f to palette.background.copy(alpha = 0f),
                                0.66f to palette.background.copy(alpha = 0f),
                                0.86f to palette.background.copy(alpha = 0.62f),
                                1.00f to palette.background,
                            )
                        ),
                )

                // Dedicated protective scrim behind the white status bar clock
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.44f),
                                0.24f to Color.Black.copy(alpha = 0f),
                            )
                        ),
                )

                if (showGradient) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Black.copy(alpha = 0.08f),
                                    0.42f to Color.Black.copy(alpha = 0f),
                                    0.72f to Color.Black.copy(alpha = 0.42f),
                                    0.94f to Color.Black.copy(alpha = 0.14f),
                                    1.0f to Color.Black.copy(alpha = 0f),
                                )
                            ),
                    )
                }

                // Layer 2: Transparent swipe gesture pager (no side-by-side seam, full swipe feel)
                HorizontalPager(
                    state = pagerState,
                    contentPadding = PaddingValues(0.dp),
                    pageSpacing = 0.dp,
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    val album = albums[page]
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                onAlbumClick(album)
                            },
                    )
                }

                // Layer 3: Crisp padded editorial title, artist & frosted Play pill (blur-animated)
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        if (showAlbumName) {
                            OxytocinBlurAnimatedText(
                                text = activeAlbum.title,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.4).sp,
                                ),
                                color = Color.White,
                                textAlign = TextAlign.Start,
                                direction = heroSwipeDir,
                                durationMs = 280,
                                maxLines = 2,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (activeArtistLine.isNotEmpty()) {
                            OxytocinBlurAnimatedText(
                                text = activeArtistLine,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.84f),
                                textAlign = TextAlign.Start,
                                direction = heroSwipeDir,
                                durationMs = 300,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    if (showPlayButton) {
                        val playSrc = remember { MutableInteractionSource() }
                        InfinitySurface(
                            variant = InfinitySurfaceVariant.PILL,
                            shape = CircleShape,
                            hazeState = heroHazeState,
                            blurEnabled = true,
                            customTint = Color.White.copy(alpha = 0.16f),
                            borderWidth = 0.dp,
                            modifier = Modifier
                                .height(42.dp)
                                .infinityPress(playSrc, pressedScale = 0.93f)
                                .clickable(interactionSource = playSrc, indication = null) {
                                    HapticUtils.performHapticFeedback(context, haptic, HapticType.HEAVY)
                                    if (onPlayAlbum != null) onPlayAlbum(activeAlbum) else viewModel.playAlbum(activeAlbum)
                                },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .padding(horizontal = 22.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OxytocinIcons.Play(
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = context.getString(R.string.action_play),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }
            }

            if (albums.size > 1) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val dotCount = albums.size.coerceAtMost(8)
                    val activeDot = activePage % dotCount
                    repeat(dotCount) { idx ->
                        val active = idx == activeDot
                        val dotWidth by animateDpAsState(
                            targetValue = if (active) 18.dp else 5.dp,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                            label = "hero_dot_w",
                        )
                        Box(
                            modifier = Modifier
                                .height(5.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(
                                    if (active) palette.foreground else palette.foreground.copy(alpha = 0.24f)
                                ),
                        )
                    }
                }
            }
        }
    }
}

// Additional Modern Components

@Composable
private fun ModernArtistsSection(
    artists: List<Artist>,
    songs: List<Song>,
    onArtistClick: (Artist) -> Unit,
    onViewAllArtists: () -> Unit,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    heightSizeClass: WindowHeightSizeClass = WindowHeightSizeClass.Medium
) {
    val context = LocalContext.current
    Column {
        ModernSectionTitle(
            title = context.getString(R.string.home_top_artists),
            subtitle = null,
            viewAllAction = onViewAllArtists
        )

        Spacer(modifier = Modifier.height(16.dp))

        val artistsListState = rememberLazyListState()
        LazyRow(
            state = artistsListState,
            modifier = Modifier.horizontalEdgeBlend(
                lazyListState = artistsListState,
                fadeWidth = 16.dp
            ),
            contentPadding = PaddingValues(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(
                items = artists,
                key = { "artist_${it.id}" },
                contentType = { "artist" }
            ) { artist ->
                ModernArtistCard(
                    artist = artist,
                    songs = songs,
                    onClick = { onArtistClick(artist) },
                    widthSizeClass = widthSizeClass,
                    heightSizeClass = heightSizeClass
                )
            }
        }
    }
}

@Composable
private fun ModernArtistCard(
    artist: Artist,
    songs: List<Song>,
    onClick: () -> Unit,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    heightSizeClass: WindowHeightSizeClass = WindowHeightSizeClass.Medium,
    onPlayClick: ((Artist) -> Unit)? = null
) {
    val context = LocalContext.current
    val viewModel = rememberMusicViewModel()
    val haptic = LocalHapticFeedback.current
    val handleArtistPlayClick = onPlayClick ?: { artistToPlay -> viewModel.playArtist(artistToPlay) }

    val cardSize = when (widthSizeClass) {
        WindowWidthSizeClass.Compact -> when (heightSizeClass) {
            WindowHeightSizeClass.Compact -> 100.dp
            else -> 120.dp
        }
        WindowWidthSizeClass.Medium -> when (heightSizeClass) {
            WindowHeightSizeClass.Compact -> 110.dp
            else -> 120.dp
        }
        WindowWidthSizeClass.Expanded -> when (heightSizeClass) {
            WindowHeightSizeClass.Compact -> 115.dp
            else -> 125.dp
        }
        else -> 120.dp
    }

    val artistSrc = remember { MutableInteractionSource() }
    val palette = InfinityTokens.palette()
    val columnModifier = Modifier
        .width(cardSize)
        .infinityPress(artistSrc, pressedScale = 0.94f)
        .clickable(interactionSource = artistSrc, indication = null) {
            HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
            onClick()
        }

    Column(
        modifier = columnModifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val resolvedArtUri = remember(artist.artworkUri, artist.id, artist.name, songs) {
            artist.artworkUri
                ?: artist.songs.firstOrNull { it.artworkUri != null }?.artworkUri
                ?: songs.firstOrNull {
                    it.artworkUri != null && it.artist.equals(artist.name, ignoreCase = true)
                }?.artworkUri
        }
        val displayArtistName = artist.name.ifBlank { "Unknown Artist" }

        Box(
            modifier = Modifier
                .size(cardSize)
                .clip(CircleShape),
        ) {
            M3ImageUtils.ArtistImage(
                imageUrl = resolvedArtUri,
                artistName = displayArtistName,
                shape = CircleShape,
                applyExpressiveShape = false,
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = displayArtistName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            minLines = 1,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface,
            lineHeight = 18.sp
        )
    }
}

@Composable
private fun ModernAlbumCard(
    album: Album,
    onClick: (Album) -> Unit,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    heightSizeClass: WindowHeightSizeClass = WindowHeightSizeClass.Medium,
    onPlayClick: ((Album) -> Unit)? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val palette = InfinityTokens.palette()
    val cardSrc = remember { MutableInteractionSource() }

    val artSize = when (widthSizeClass) {
        WindowWidthSizeClass.Compact -> if (heightSizeClass == WindowHeightSizeClass.Compact) 130.dp else 148.dp
        WindowWidthSizeClass.Medium -> if (heightSizeClass == WindowHeightSizeClass.Compact) 156.dp else 172.dp
        WindowWidthSizeClass.Expanded -> if (heightSizeClass == WindowHeightSizeClass.Compact) 172.dp else 192.dp
        else -> 148.dp
    }

    Column(
        modifier = Modifier
            .width(artSize)
            .infinityPress(cardSrc, pressedScale = 0.95f)
            .clickable(interactionSource = cardSrc, indication = null) {
                HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                onClick(album)
            },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(artSize)
                .clip(RoundedCornerShape(18.dp)),
        ) {
            M3ImageUtils.AlbumArt(
                imageUrl = album.artworkUri,
                albumName = album.title,
                shape = RoundedCornerShape(18.dp),
                applyExpressiveShape = false,
                modifier = Modifier.fillMaxSize(),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = album.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = palette.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (album.year > 0) "${album.artist} · ${album.year}" else album.artist,
                style = MaterialTheme.typography.labelSmall,
                color = palette.mutedForeground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ModernListeningStatsSection(
    onClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val viewModel = rememberMusicViewModel()
    val songs by viewModel.songs.collectAsState()
    val palette = InfinityTokens.palette()
    val cardSrc = remember { MutableInteractionSource() }

    var statsSummary by remember { mutableStateOf<chromahub.rhythm.app.shared.data.repository.PlaybackStatsRepository.PlaybackStatsSummary?>(null) }

    LaunchedEffect(songs) {
        statsSummary = viewModel.loadPlaybackStats(chromahub.rhythm.app.shared.data.repository.StatsTimeRange.ALL_TIME)
    }

    val listeningTimeHours = remember(statsSummary) {
        val totalMillis = statsSummary?.totalDurationMs ?: 0L
        val hours = totalMillis / (1000 * 60 * 60)
        if (hours < 1) 0 else hours.toInt()
    }
    val songsPlayed = statsSummary?.totalPlayCount ?: 0
    val uniqueArtistsCount = statsSummary?.uniqueArtists ?: 0

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ModernSectionTitle(
            title = "Listening Pulse",
            subtitle = null,
            viewAllAction = onClick,
        )

        InfinitySurface(
            variant = InfinitySurfaceVariant.CARD,
            shape = RoundedCornerShape(24.dp),
            customTint = palette.fillCard,
            borderWidth = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .infinityPress(cardSrc, pressedScale = 0.97f)
                .clickable(interactionSource = cardSrc, indication = null) { onClick() },
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    OxytocinPulseStat(
                        value = if (listeningTimeHours < 1) "<1h" else "${listeningTimeHours}h",
                        label = "Hours",
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .width(0.5.dp)
                            .height(34.dp)
                            .background(palette.dividerHairline),
                    )
                    OxytocinPulseStat(
                        value = "$songsPlayed",
                        label = stringResource(R.string.homescreen_plays),
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .width(0.5.dp)
                            .height(34.dp)
                            .background(palette.dividerHairline),
                    )
                    OxytocinPulseStat(
                        value = "$uniqueArtistsCount",
                        label = stringResource(R.string.settings_tab_artists),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun OxytocinPulseStat(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    val palette = InfinityTokens.palette()
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
                letterSpacing = (-0.5).sp,
            ),
            color = palette.foreground,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.mutedForeground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun OxytocinPickedForYouShelf(
    songs: List<Song>,
    onSongClick: (Song) -> Unit,
) {
    val palette = InfinityTokens.palette()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val leadSong = songs.firstOrNull() ?: return
    val restSongs = songs.drop(1)
    val shelfState = rememberLazyListState()
    val leadSrc = remember { MutableInteractionSource() }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ModernSectionTitle(
            title = "Picked For You",
            subtitle = null,
        )

        // Editorial Spotlight Lead Card (breaks repetitive grid rhythm, borderless frosted obsidian)
        InfinitySurface(
            variant = InfinitySurfaceVariant.CARD,
            shape = RoundedCornerShape(22.dp),
            customTint = palette.fillCard,
            borderWidth = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .infinityPress(leadSrc, pressedScale = 0.97f)
                .clickable(interactionSource = leadSrc, indication = null) {
                    HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                    onSongClick(leadSong)
                },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .clip(RoundedCornerShape(16.dp)),
                ) {
                    M3ImageUtils.TrackImage(
                        imageUrl = leadSong.artworkUri,
                        trackName = leadSong.title,
                        shape = RoundedCornerShape(16.dp),
                        applyExpressiveShape = false,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = leadSong.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.2).sp,
                        ),
                        color = palette.foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildString {
                            append(leadSong.artist)
                            if (leadSong.album.isNotBlank()) append(" · ${leadSong.album}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedForeground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (palette.isDark) Color.White.copy(alpha = 0.14f)
                            else palette.foreground.copy(alpha = 0.10f),
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    OxytocinIcons.Play(
                        tint = palette.foreground,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        if (restSongs.isNotEmpty()) {
            LazyRow(
                state = shelfState,
                modifier = Modifier.horizontalEdgeBlend(
                    lazyListState = shelfState,
                    fadeWidth = 14.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(
                    items = restSongs,
                    key = { "picked_for_you_${it.id}" },
                    contentType = { "song" },
                ) { song ->
                    val tileSrc = remember { MutableInteractionSource() }
                    Column(
                        modifier = Modifier
                            .width(138.dp)
                            .infinityPress(tileSrc, pressedScale = 0.95f)
                            .clickable(interactionSource = tileSrc, indication = null) {
                                HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                onSongClick(song)
                            },
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(138.dp)
                                .clip(RoundedCornerShape(18.dp)),
                        ) {
                            M3ImageUtils.TrackImage(
                                imageUrl = song.artworkUri,
                                trackName = song.title,
                                shape = RoundedCornerShape(18.dp),
                                applyExpressiveShape = false,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.foreground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = song.artist,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.mutedForeground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModernRecommendedSection(
    recommendedSongs: List<Song>,
    artists: List<Artist>,
    onSongClick: (Song) -> Unit,
    onPlayClick: (List<Song>) -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val appSettings = remember { AppSettings.getInstance(context) }
    val artistSeparatorEnabled by appSettings.artistSeparatorEnabled.collectAsState()
    val artistSeparatorDelimiters by appSettings.artistSeparatorDelimiters.collectAsState()
    val effectiveDelimiters = artistSeparatorDelimiters.ifBlank { AppSettings.DEFAULT_ARTIST_SEPARATOR_DELIMITERS }

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        ModernSectionTitle(
            title = context.getString(R.string.home_recommended_title),
            subtitle = null
        )

        Spacer(modifier = Modifier.height(20.dp))

        if (recommendedSongs.isNotEmpty()) {
            val firstSong = recommendedSongs.firstOrNull()
            val rawArtist = firstSong?.artist ?: "Unknown Artist"

            val splitNames = remember(rawArtist, effectiveDelimiters, artistSeparatorEnabled) {
                ArtistSeparator.splitArtistNames(
                    artistName = rawArtist,
                    delimiters = effectiveDelimiters,
                    enabled = artistSeparatorEnabled
                )
            }
            val primaryArtistName = splitNames.firstOrNull() ?: rawArtist

            val recommendedArtist = remember(splitNames, primaryArtistName, artists) {
                artists.find { artist ->
                    splitNames.any { splitName -> artist.name.equals(splitName, ignoreCase = true) }
                } ?: artists.find { it.name.equals(primaryArtistName, ignoreCase = true) }
            }

            val artistName = recommendedArtist?.name ?: primaryArtistName
            val artistArtworkUri = recommendedArtist?.artworkUri ?: firstSong?.artworkUri
            val homePalette = InfinityTokens.palette()
            val cardBgColor = homePalette.fallbackCard
            val onCardBgColor = homePalette.foreground

            val artistNameLength = artistName.length
            val artistNameStyle = when {
                artistNameLength > 20 -> MaterialTheme.typography.titleLarge
                artistNameLength > 12 -> MaterialTheme.typography.headlineMedium
                else -> MaterialTheme.typography.displaySmall
            }

            InfinitySurface(
                variant = InfinitySurfaceVariant.CARD,
                shape = RoundedCornerShape(24.dp),
                strongBorder = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                ) {
                    RecommendedArtistHeadline(
                        artistName = artistName,
                        style = artistNameStyle,
                        color = onCardBgColor,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .fillMaxWidth()
                    )

                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(top = 20.dp, bottom = 40.dp)
                            .fillMaxHeight(0.72f)
                            .aspectRatio(1f)
                    ) {
                        M3ImageUtils.ArtistImage(
                            imageUrl = artistArtworkUri,
                            artistName = artistName,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxSize(),
                            applyExpressiveShape = false
                        )
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy((-12).dp)
                        ) {
                            val coverSongs = recommendedSongs.take(4)
                            coverSongs.forEach { song ->
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .border(
                                            width = 1.5.dp,
                                            color = cardBgColor,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clip(RoundedCornerShape(12.dp))
                                ) {
                                    M3ImageUtils.TrackImage(
                                        imageUrl = song.artworkUri,
                                        trackName = song.title,
                                        modifier = Modifier.fillMaxSize(),
                                        applyExpressiveShape = false
                                    )
                                }
                            }
                        }

                        InfinityPillButton(
                            onClick = {
                                HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                                onPlayClick(recommendedSongs)
                            },
                            tone = InfinityButtonTone.ACCENT,
                            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.cd_play),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }
        } else {
            ModernEmptyState(
                icon = MaterialSymbolIcon("tips_and_updates", filled = true),
                title = context.getString(R.string.home_no_recommendations),
                subtitle = context.getString(R.string.home_no_recommendations_desc),
                iconSize = 32.dp
            )
        }
    }
}

@Composable
private fun RecommendedArtistHeadline(
    artistName: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    BoxWithConstraints(modifier = modifier) {
        val fullWidthPx = with(LocalDensity.current) { maxWidth.roundToPx() }

        val firstLineEnd = remember(artistName, style, fullWidthPx) {
            if (artistName.isBlank() || fullWidthPx <= 0) {
                0
            } else {
                val layout = textMeasurer.measure(
                    text = AnnotatedString(artistName),
                    style = style.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    softWrap = true,
                    constraints = Constraints(maxWidth = fullWidthPx)
                )
                layout.getLineEnd(0, visibleEnd = true).coerceIn(0, artistName.length)
            }
        }

        val headlineFirstLine = remember(artistName, firstLineEnd) {
            artistName.take(firstLineEnd).trimEnd()
        }
        val headlineRemainder = remember(artistName, firstLineEnd) {
            artistName.drop(firstLineEnd).trimStart()
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = if (headlineFirstLine.isNotBlank()) headlineFirstLine else artistName,
                style = style,
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = 1
            )

            if (headlineRemainder.isNotBlank()) {
                Text(
                    text = headlineRemainder,
                    style = style,
                    fontWeight = FontWeight.Bold,
                    color = color,
                    modifier = Modifier.fillMaxWidth(0.48f),
                    maxLines = 6,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun RecommendedSongItem(
    song: Song,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = {
                HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                onClick()
            })
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        M3ImageUtils.TrackImage(
            imageUrl = song.artworkUri,
            trackName = song.title,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.size(52.dp),
            applyExpressiveShape = false
        )

        Spacer(modifier = Modifier.width(16.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = "${song.artist} • ${song.album}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        ExpressiveFilledIconButton(
            onClick = {
                HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                onClick()
            },
            modifier = Modifier.size(40.dp),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.tertiary,
                contentColor = MaterialTheme.colorScheme.onTertiary
            )
        ) {
            Icon(
                imageVector = RhythmIcons.Play,
                contentDescription = stringResource(R.string.cd_play),
                modifier = Modifier.size(25.dp)
            )
        }
    }
}

@Composable
private fun ModernEmptyState(
    icon: MaterialSymbolIcon,
    title: String,
    subtitle: String,
    iconSize: Dp = 32.dp
) {
    val emptyPalette = InfinityTokens.palette()
    InfinitySurface(
        variant = InfinitySurfaceVariant.CARD,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(iconSize + 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(emptyPalette.accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = emptyPalette.accent,
                    modifier = Modifier.size(iconSize)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = emptyPalette.foreground
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = emptyPalette.mutedForeground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HomeReRhythmHeaderBanner(
    year: Int,
    onClick: () -> Unit
) {
    val palette = InfinityTokens.palette()
    val container = palette.fillBar
    val onContainer = palette.foreground
    InfinitySurface(
        variant = InfinitySurfaceVariant.BAR,
        shape = RoundedCornerShape(20.dp),
        borderWidth = 0.dp,
        contentColor = onContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = MaterialSymbolIcon("auto_stories", filled = true),
                contentDescription = null,
                tint = onContainer,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = stringResource(R.string.recap_brand_short, ReRhythmMath.shortYearNumber(year)),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = onContainer,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = stringResource(R.string.home_rerhythm_launch_tagline),
                style = MaterialTheme.typography.bodySmall,
                color = onContainer.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = MaterialSymbolIcon("play_arrow", filled = true),
                contentDescription = null,
                tint = onContainer,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}