/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.screens

import chromahub.rhythm.app.shared.presentation.components.bottomsheets.AdaptiveSheetScrollContainer
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.RhythmAdaptiveModalSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.SheetAdaptiveType

import chromahub.rhythm.app.shared.presentation.infinity.InfinityButtonTone
import chromahub.rhythm.app.shared.presentation.infinity.InfinityIconPill
import chromahub.rhythm.app.shared.presentation.infinity.InfinityMotion
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySegmentItem
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySubSegmentedRail
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurface
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurfaceVariant
import chromahub.rhythm.app.shared.presentation.infinity.InfinityTokens
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinCatEmptyBadge
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinCatMood
import chromahub.rhythm.app.shared.presentation.infinity.infinityPress
import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveCookieEmptyState
import chromahub.rhythm.app.shared.presentation.components.common.MarqueeText
import chromahub.rhythm.app.shared.presentation.components.common.horizontalEdgeBlend
import chromahub.rhythm.app.shared.presentation.components.common.rememberExpressiveShape
import chromahub.rhythm.app.shared.presentation.components.common.rememberExpressiveShapeFor
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveShapeTarget
import chromahub.rhythm.app.shared.presentation.components.common.M3CircularLoader

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import android.net.Uri
import chromahub.rhythm.app.R
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.AddToPlaylistBottomSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.SongInfoBottomSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.SongOverflowBottomSheet
import chromahub.rhythm.app.shared.presentation.components.dialogs.CreatePlaylistDialog
import chromahub.rhythm.app.features.local.presentation.viewmodel.MusicViewModel
import chromahub.rhythm.app.shared.presentation.viewmodel.rememberMusicViewModel
import chromahub.rhythm.app.shared.presentation.viewmodel.rememberStreamingMusicViewModel
import chromahub.rhythm.app.shared.data.model.findAlbumForSong
import chromahub.rhythm.app.shared.presentation.components.common.CollapsibleHeaderScreen
import chromahub.rhythm.app.features.streaming.domain.model.StreamingAlbum
import chromahub.rhythm.app.features.streaming.domain.model.StreamingArtist
import chromahub.rhythm.app.features.streaming.domain.model.StreamingPlaylist
import chromahub.rhythm.app.features.streaming.domain.model.StreamingSong
import chromahub.rhythm.app.features.streaming.presentation.viewmodel.StreamingMusicViewModel
import chromahub.rhythm.app.shared.data.model.Album
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.shared.data.model.Artist
import chromahub.rhythm.app.shared.data.model.Playlist
import chromahub.rhythm.app.shared.data.model.Song
import chromahub.rhythm.app.shared.presentation.components.Material3SettingsGroup
import chromahub.rhythm.app.shared.presentation.components.Material3SettingsItem
import chromahub.rhythm.app.shared.presentation.components.SettingScope
import chromahub.rhythm.app.shared.presentation.components.common.M3PlaceholderType
import chromahub.rhythm.app.shared.presentation.components.dialogs.SwitchModeDialog
import chromahub.rhythm.app.ui.LocalMiniPlayerPadding
import chromahub.rhythm.app.util.GenreUtils
import chromahub.rhythm.app.util.InfinityFuzzySearchEngine
import chromahub.rhythm.app.util.HapticUtils
import chromahub.rhythm.app.util.HapticType
import chromahub.rhythm.app.util.ImageUtils
import chromahub.rhythm.app.util.M3ImageUtils
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import chromahub.rhythm.app.util.windowScreenWidthDp
import chromahub.rhythm.app.util.windowScreenHeightDp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UniversalSearchScreen(
    localViewModel: MusicViewModel = rememberMusicViewModel(),
    streamingViewModel: StreamingMusicViewModel = rememberStreamingMusicViewModel(),
    onLocalSongClick: (Song, List<Song>) -> Unit = { _, _ -> },
    onLocalAlbumClick: (Album) -> Unit = {},
    onLocalArtistClick: (Artist) -> Unit = {},
    onLocalPlaylistClick: (Playlist) -> Unit = {},
    onStreamingSongClick: (StreamingSong) -> Unit = {},
    onStreamingAlbumClick: (StreamingAlbum) -> Unit = {},
    onStreamingArtistClick: (StreamingArtist) -> Unit = {},
    onStreamingPlaylistClick: (StreamingPlaylist) -> Unit = {},
    onBack: () -> Unit = {},
    // The query lives above the layout switch (phone <-> landscape rail), so rotating does not empty the box.
    savedQuery: String = "",
    onQueryChange: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val appSettings = AppSettings.getInstance(context)
    val appMode by appSettings.appMode.collectAsState()
    val showKeyboardOnSearchOpen by appSettings.showKeyboardOnSearchOpen.collectAsState()

    DisposableEffect(context) {
        val activity = context as? android.app.Activity
        val originalMode = activity?.window?.attributes?.softInputMode
        activity?.window?.setSoftInputMode(16 /* WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE */)
        onDispose {
            if (originalMode != null) {
                activity.window?.setSoftInputMode(originalMode)
            }
        }
    }

    val focusManager = LocalFocusManager.current
    val haptics = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val isTablet = windowScreenWidthDp() >= 600
    val isLandscapeTablet = isTablet && windowScreenWidthDp() > windowScreenHeightDp()
    val horizontalPadding = if (isTablet) 28.dp else 18.dp

    var query by rememberSaveable { mutableStateOf(savedQuery) }
    val searchTextFieldState = rememberTextFieldState(query)

    LaunchedEffect(query) {
        onQueryChange(query)
        if (searchTextFieldState.text.toString() != query) {
            searchTextFieldState.setTextAndPlaceCursorAtEnd(query)
        }
    }

    LaunchedEffect(searchTextFieldState) {
        snapshotFlow { searchTextFieldState.text.toString() }
            .collect { newText ->
                if (newText != query) {
                    query = newText
                }
            }
    }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        if (showKeyboardOnSearchOpen) {
            delay(300)
            try {
                focusRequester.requestFocus()
            } catch (e: Exception) {
                // Ignore focus request failure in unexpected states
            }
        }
    }

    var showFilters by remember { mutableStateOf(false) }
    var activeFilterTab by remember { mutableStateOf("ALL") }
    val filterSongs = activeFilterTab == "ALL" || activeFilterTab == "SONGS"
    val filterAlbums = activeFilterTab == "ALL" || activeFilterTab == "ALBUMS"
    val filterArtists = activeFilterTab == "ALL" || activeFilterTab == "ARTISTS"
    val filterPlaylists = activeFilterTab == "ALL" || activeFilterTab == "PLAYLISTS"

    var showSwitchDialog by remember { mutableStateOf(false) }
    var pendingAction: (() -> Unit)? by remember { mutableStateOf(null) }
    var targetModeForPendingAction by remember { mutableStateOf("") }

    var showAllSongsPage by remember { mutableStateOf(false) }
    var showSongOptionsSheet by remember { mutableStateOf(false) }
    var selectedSongForOptions by remember { mutableStateOf<Any?>(null) }

    var showAddToPlaylistSheet by remember { mutableStateOf(false) }
    var selectedSongForPlaylist by remember { mutableStateOf<Song?>(null) }
    var showSongInfoSheet by remember { mutableStateOf(false) }
    var showSongInfoInEditMode by remember { mutableStateOf(false) }
    var selectedSongForInfo by remember { mutableStateOf<Song?>(null) }
    var isSongInfoStreaming by remember { mutableStateOf(false) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }

    var pendingMetadataEditCompleteCallback by remember { mutableStateOf<((Boolean) -> Unit)?>(null) }

    val writePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            localViewModel.completeMetadataWriteAfterPermission(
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
        } else {
            localViewModel.cancelPendingMetadataWrite()
            pendingMetadataEditCompleteCallback?.invoke(false)
            pendingMetadataEditCompleteCallback = null
            Toast.makeText(context, R.string.localnavigation_permission_denied_changes_saved, Toast.LENGTH_LONG).show()
        }
    }

    val localSongs by localViewModel.filteredSongs.collectAsState()
    val fullLocalAlbums by localViewModel.filteredAlbums.collectAsState()
    val localArtists by localViewModel.filteredArtists.collectAsState()
    val localPlaylists by localViewModel.playlists.collectAsState()
    val searchHistory by localViewModel.searchHistory.collectAsState()
    val favoriteSongs by localViewModel.favoriteSongs.collectAsState()

    val streamingSessions by streamingViewModel.serviceSessions.collectAsState()
    val isGoModeConfigured = remember(streamingSessions) { streamingViewModel.isConfigured() }
    val unifiedLibraryEnabled by appSettings.unifiedLibraryEnabled.collectAsState()
    val isGoModeActive = isGoModeConfigured && (appMode == "STREAMING" || unifiedLibraryEnabled)

    val streamingQuery by streamingViewModel.searchQuery.collectAsState()
    val streamingResults by streamingViewModel.searchResults.collectAsState()
    val isStreamingLoading by streamingViewModel.isLoading.collectAsState()
    val streamingLikedSongs by streamingViewModel.likedSongs.collectAsState()

    val isGenreDetectionComplete by localViewModel.isGenreDetectionComplete.collectAsState()
    val streamingBrowseCategories by streamingViewModel.browseCategories.collectAsState()

    val genres = remember(localSongs, streamingBrowseCategories, streamingResults.songs, isGoModeActive) {
        val localGenres = localSongs
            .flatMap { song -> GenreUtils.splitGenres(song.genre) }
        val streamingGenres = if (isGoModeActive) {
            streamingBrowseCategories.map { it.name } +
                streamingResults.songs.flatMap { song -> GenreUtils.splitGenres(song.genre) }
        } else emptyList()
        (localGenres + streamingGenres)
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
    }

    val genreSongCounts = remember(genres, localSongs, streamingResults.songs, isGoModeActive) {
        genres.associateWith { genre ->
            localSongs.count { song -> GenreUtils.matchesGenre(song.genre, genre) } +
                if (isGoModeActive) streamingResults.songs.count { song -> GenreUtils.matchesGenre(song.genre, genre) } else 0
        }
    }

    LaunchedEffect(query, isGoModeActive) {
        if (query.isNotBlank() && isGoModeActive) {
            if (streamingQuery != query) {
                streamingViewModel.search(query)
            }
        } else {
            streamingViewModel.clearSearch()
        }
    }

    val matchedLocalSongs = remember(query, localSongs, filterSongs) {
        if (!filterSongs || query.isBlank()) emptyList()
        else InfinityFuzzySearchEngine.filterAndRank(query, localSongs) { song, q ->
            InfinityFuzzySearchEngine.scoreFields(
                q,
                song.title to 1.25f,
                song.artist to 1.0f,
                song.album to 0.85f,
                song.genre to 0.65f,
            )
        }
    }
    val matchedLocalAlbums = remember(query, fullLocalAlbums, filterAlbums) {
        if (!filterAlbums || query.isBlank()) emptyList()
        else InfinityFuzzySearchEngine.filterAndRank(query, fullLocalAlbums) { album, q ->
            val direct = InfinityFuzzySearchEngine.scoreFields(
                q,
                album.title to 1.25f,
                album.artist to 1.0f,
            )
            if (direct > 0) direct
            else album.songs.maxOfOrNull { s ->
                InfinityFuzzySearchEngine.scoreFields(q, s.title to 0.8f)
            } ?: 0
        }
    }
    val matchedLocalArtists = remember(query, localArtists, filterArtists) {
        if (!filterArtists || query.isBlank()) emptyList()
        else InfinityFuzzySearchEngine.filterAndRank(query, localArtists) { artist, q ->
            InfinityFuzzySearchEngine.scoreFields(q, artist.name to 1.25f)
        }
    }
    val matchedLocalPlaylists = remember(query, localPlaylists, filterPlaylists) {
        if (!filterPlaylists || query.isBlank()) emptyList()
        else InfinityFuzzySearchEngine.filterAndRank(query, localPlaylists) { playlist, q ->
            InfinityFuzzySearchEngine.scoreFields(q, playlist.name to 1.25f)
        }
    }

    val matchedStreamingSongs = if (filterSongs && isGoModeActive) streamingResults.songs else emptyList()
    val matchedStreamingAlbums = if (filterAlbums && isGoModeActive) streamingResults.albums else emptyList()
    val matchedStreamingArtists = if (filterArtists && isGoModeActive) streamingResults.artists else emptyList()
    val matchedStreamingPlaylists = if (filterPlaylists && isGoModeActive) streamingResults.playlists else emptyList()

    val hasResults = matchedLocalSongs.isNotEmpty() || matchedStreamingSongs.isNotEmpty() ||
            matchedLocalAlbums.isNotEmpty() || matchedStreamingAlbums.isNotEmpty() ||
            matchedLocalArtists.isNotEmpty() || matchedStreamingArtists.isNotEmpty() ||
            matchedLocalPlaylists.isNotEmpty() || matchedStreamingPlaylists.isNotEmpty()

    val handleAction = { itemMode: String, action: () -> Unit ->
        if (itemMode == appMode || unifiedLibraryEnabled) {
            action()
        } else {
            targetModeForPendingAction = itemMode
            pendingAction = action
            showSwitchDialog = true
        }
    }

    val handleBack = {
        if (showAllSongsPage) {
            showAllSongsPage = false
        } else if (query.isNotEmpty() || showFilters) {
            query = ""
            showFilters = false
            focusManager.clearFocus()
        } else {
            onBack()
        }
    }

    BackHandler { handleBack() }

    if (showSwitchDialog) {
        SwitchModeDialog(
            targetMode = targetModeForPendingAction,
            onDismissRequest = {
                showSwitchDialog = false
                pendingAction = null
            },
            onConfirm = {
                appSettings.setAppMode(targetModeForPendingAction)
                pendingAction?.invoke()
                showSwitchDialog = false
                pendingAction = null
            }
        )
    }

    val statusBarsTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navigationBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val searchBarHeightPadding = 76.dp + (if (showFilters) 52.dp else 0.dp)
    val totalTopPadding = statusBarsTop + searchBarHeightPadding
    val totalBottomPadding = navigationBarsBottom + LocalMiniPlayerPadding.current.calculateBottomPadding() + 24.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(InfinityTokens.palette().background)
    ) {
        AnimatedContent(
            targetState = query.isBlank(),
            transitionSpec = {
                fadeIn(animationSpec = tween(200))
                    .togetherWith(fadeOut(animationSpec = tween(80)))
            },
            label = "SearchTransition",
            modifier = Modifier.fillMaxSize()
        ) { isBlank ->
            if (isBlank) {
                if (isLandscapeTablet && searchHistory.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = horizontalPadding),
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentPadding = PaddingValues(
                                top = totalTopPadding,
                                bottom = totalBottomPadding
                            ),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            item(key = "history_header") {
                                SearchRecentHeader(
                                    title = context.getString(R.string.search_recent_searches),
                                    clearLabel = stringResource(R.string.ui_clear_all),
                                    onClear = {
                                        HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                        localViewModel.clearSearchHistory()
                                    },
                                    modifier = Modifier.animateItem(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
                                )
                            }
                            item(key = "history_list") {
                                SearchHistoryList(
                                    history = searchHistory.take(8),
                                    onSelect = { item ->
                                        HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                        query = item
                                    },
                                    onRemove = { item ->
                                        HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                                        localViewModel.removeSearchQuery(item)
                                    },
                                    modifier = Modifier.animateItem(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
                                )
                            }
                        }

                        LazyColumn(
                            modifier = Modifier
                                .weight(1.2f)
                                .fillMaxHeight(),
                            contentPadding = PaddingValues(
                                top = totalTopPadding,
                                bottom = totalBottomPadding
                            ),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            item(key = "genre_browse") {
                                UniversalGenreBrowseSection(
                                    genres = genres,
                                    genreSongCounts = genreSongCounts,
                                    isGenreDetectionComplete = isGenreDetectionComplete,
                                    onGenreClick = { genre ->
                                        HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                        query = genre
                                    }
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = horizontalPadding),
                        contentPadding = PaddingValues(
                            top = totalTopPadding,
                            bottom = totalBottomPadding
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (searchHistory.isNotEmpty()) {
                            item(key = "history_header") {
                                SearchRecentHeader(
                                    title = context.getString(R.string.search_recent_searches),
                                    clearLabel = stringResource(R.string.ui_clear_all),
                                    onClear = {
                                        HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                        localViewModel.clearSearchHistory()
                                    },
                                    modifier = Modifier.animateItem(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
                                )
                            }
                            item(key = "history_list") {
                                SearchHistoryList(
                                    history = searchHistory.take(8),
                                    onSelect = { item ->
                                        HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                        query = item
                                    },
                                    onRemove = { item ->
                                        HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                                        localViewModel.removeSearchQuery(item)
                                    },
                                    modifier = Modifier.animateItem(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
                                )
                            }
                        }

                        if (searchHistory.isEmpty()) {
                            item(key = "empty_prompt") {
                                val searchPalette = InfinityTokens.palette()
                                val catsOn by appSettings.cuteCatsEnabled.collectAsState()
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 24.dp, bottom = 12.dp, start = 16.dp, end = 16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (catsOn) {
                                        OxytocinCatEmptyBadge(
                                            message = stringResource(
                                                if (isGoModeActive) R.string.universalsearchscreen_search_across_local_streaming
                                                else R.string.universalsearchscreen_search_everywhere
                                            ),
                                            mood = OxytocinCatMood.DETECTIVE,
                                            size = 104.dp,
                                        )
                                    } else {
                                        Text(
                                            text = "Search",
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontSize = 28.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = (-0.6).sp
                                            ),
                                            color = searchPalette.foreground,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = stringResource(
                                                if (isGoModeActive) R.string.universalsearchscreen_search_across_local_streaming
                                                else R.string.universalsearchscreen_search_everywhere
                                            ),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = searchPalette.mutedForeground,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(horizontal = 24.dp)
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "genre_browse") {
                            UniversalGenreBrowseSection(
                                genres = genres,
                                genreSongCounts = genreSongCounts,
                                isGenreDetectionComplete = isGenreDetectionComplete,
                                onGenreClick = { genre ->
                                    HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                    query = genre
                                }
                            )
                        }
                    }
                }
            } else {
                if (!hasResults && !isStreamingLoading) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = horizontalPadding),
                        contentPadding = PaddingValues(
                            top = totalTopPadding,
                            bottom = totalBottomPadding
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item(key = "no_results") {
                            val emptyPalette = InfinityTokens.palette()
                            val catsOn by appSettings.cuteCatsEnabled.collectAsState()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 72.dp, horizontal = 24.dp)
                                    .animateItem(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (catsOn) {
                                    OxytocinCatEmptyBadge(
                                        message = stringResource(R.string.search_no_results_query_format, query),
                                        mood = OxytocinCatMood.DETECTIVE,
                                        size = 104.dp
                                    )
                                } else {
                                    Text(
                                        text = stringResource(R.string.no_results_found),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = (-0.3).sp
                                        ),
                                        color = emptyPalette.foreground,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = stringResource(R.string.search_no_results_query_format, query),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = emptyPalette.mutedForeground,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                } else if (isLandscapeTablet) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = horizontalPadding),
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        // Left Column (Songs + Playlists)
                        LazyColumn(
                            modifier = Modifier
                                .weight(1.1f)
                                .fillMaxHeight(),
                            contentPadding = PaddingValues(
                                top = totalTopPadding,
                                bottom = totalBottomPadding
                            ),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            if (isGoModeActive && isStreamingLoading && !hasResults) {
                                item(key = "loading_left") {
                                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                                        M3CircularLoader(modifier = Modifier.size(48.dp), strokeWidth = 4f)
                                    }
                                }
                            } else {
                                val allSongs = buildList {
                                    matchedLocalSongs.take(3).forEach { song ->
                                        add(SongSearchItem("LOCAL", song.title, "${song.artist} • ${song.album}", song.artworkUri, song) {
                                            if (query.isNotBlank()) localViewModel.addSearchQuery(query)
                                            handleAction("LOCAL") { onLocalSongClick(song, matchedLocalSongs) }
                                        })
                                    }
                                    matchedStreamingSongs.take(3).forEach { song ->
                                        add(SongSearchItem("STREAMING", song.title, "${song.artist} • ${song.album}", song.artworkUri, song) {
                                            if (query.isNotBlank()) localViewModel.addSearchQuery(query)
                                            handleAction("STREAMING") { onStreamingSongClick(song) }
                                        })
                                    }
                                }

                                if (allSongs.isNotEmpty()) {
                                    item(key = "songs_group") {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .animateItem(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
                                        ) {
                                            Text(
                                                text = stringResource(R.string.settings_tab_songs),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
                                            )

                                            Column(
                                                modifier = Modifier.padding(horizontal = 4.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                allSongs.forEachIndexed { index, item ->
                                                    UniversalSearchSongItem(
                                                        title = item.title,
                                                        subtitle = item.subtitle,
                                                        artworkUri = item.artworkUri,
                                                        mode = item.mode,
                                                        onClick = item.onClick,
                                                        onMoreClick = {
                                                            selectedSongForOptions = item.originalSong
                                                            showSongOptionsSheet = true
                                                        },
                                                        haptics = haptics,
                                                        index = index,
                                                        totalCount = allSongs.size
                                                    )
                                                }
                                            }

                                            val totalSongs = matchedLocalSongs.size + matchedStreamingSongs.size
                                            if (totalSongs > allSongs.size) {
                                                Spacer(modifier = Modifier.height(12.dp))
                                                InfinitySurface(
                                                    variant = InfinitySurfaceVariant.PILL,
                                                    shape = CircleShape,
                                                    borderWidth = 0.dp,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                                                            showAllSongsPage = true
                                                        }
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 18.dp, vertical = 13.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = "${context.getString(R.string.search_view_all_songs)} · $totalSongs",
                                                            style = MaterialTheme.typography.labelLarge.copy(
                                                                fontWeight = FontWeight.SemiBold,
                                                                fontFeatureSettings = "tnum"
                                                            ),
                                                            color = InfinityTokens.palette().foreground
                                                        )
                                                        Icon(
                                                            imageVector = MaterialSymbolIcon("chevron_right"),
                                                            contentDescription = stringResource(R.string.cd_view_all),
                                                            tint = InfinityTokens.palette().mutedForeground,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                val allPlaylists = buildList {
                                    matchedLocalPlaylists.take(5).forEach { playlist ->
                                        add(Triple("LOCAL", playlist.name, "Local Playlist") to {
                                            if (query.isNotBlank()) localViewModel.addSearchQuery(query)
                                            handleAction("LOCAL") { onLocalPlaylistClick(playlist) }
                                        })
                                    }
                                    matchedStreamingPlaylists.take(5).forEach { playlist ->
                                        add(Triple("STREAMING", playlist.name, "Streaming Playlist") to {
                                            if (query.isNotBlank()) localViewModel.addSearchQuery(query)
                                            handleAction("STREAMING") { onStreamingPlaylistClick(playlist) }
                                        })
                                    }
                                }
                                if (allPlaylists.isNotEmpty()) {
                                    item(key = "playlists_group") {
                                        SearchPlaylistsList(
                                            header = stringResource(R.string.settings_tab_playlists),
                                            playlists = allPlaylists,
                                            onSelect = { action ->
                                                HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                                action()
                                            },
                                            modifier = Modifier.animateItem(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
                                        )
                                    }
                                }
                            }
                        }

                        // Right Column (Albums + Artists)
                        LazyColumn(
                            modifier = Modifier
                                .weight(0.9f)
                                .fillMaxHeight(),
                            contentPadding = PaddingValues(
                                top = totalTopPadding,
                                bottom = totalBottomPadding
                            ),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            val allAlbums = buildList {
                                matchedLocalAlbums.take(6).forEach { album ->
                                    add(SearchGridItem("LOCAL", album.title, album.artist, album.artworkUri) {
                                        if (query.isNotBlank()) localViewModel.addSearchQuery(query)
                                        handleAction("LOCAL") { onLocalAlbumClick(album) }
                                    })
                                }
                                matchedStreamingAlbums.take(6).forEach { album ->
                                    add(SearchGridItem("STREAMING", album.title, album.artist, album.artworkUri) {
                                        if (query.isNotBlank()) localViewModel.addSearchQuery(query)
                                        handleAction("STREAMING") { onStreamingAlbumClick(album) }
                                    })
                                }
                            }
                            if (allAlbums.isNotEmpty()) {
                                item(key = "albums_header") {
                                    Text(stringResource(R.string.settings_tab_albums), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp).animateItem())
                                }
                                item(key = "albums_grid") {
                                    val searchAlbumsRowState = rememberLazyListState()
                                    LazyRow(
                                        state = searchAlbumsRowState,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier
                                            .animateItem()
                                            .horizontalEdgeBlend(lazyListState = searchAlbumsRowState, fadeWidth = 12.dp)
                                    ) {
                                        items(allAlbums.size, key = { i -> "album_${allAlbums[i].title}_$i" }) { i ->
                                            SearchGridCard(item = allAlbums[i], haptics = haptics, context = context, isAlbum = true)
                                        }
                                    }
                                }
                            }

                            val allArtists = buildList {
                                matchedLocalArtists.take(6).forEach { artist ->
                                    add(SearchGridItem("LOCAL", artist.name, "${artist.numberOfTracks} tracks", artist.artworkUri) {
                                        if (query.isNotBlank()) localViewModel.addSearchQuery(query)
                                        handleAction("LOCAL") { onLocalArtistClick(artist) }
                                    })
                                }
                                matchedStreamingArtists.take(6).forEach { artist ->
                                    add(SearchGridItem("STREAMING", artist.name, "Streaming Artist", artist.artworkUri) {
                                        if (query.isNotBlank()) localViewModel.addSearchQuery(query)
                                        handleAction("STREAMING") { onStreamingArtistClick(artist) }
                                    })
                                }
                            }
                            if (allArtists.isNotEmpty()) {
                                item(key = "artists_header") {
                                    Text(stringResource(R.string.settings_tab_artists), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp).animateItem())
                                }
                                item(key = "artists_grid") {
                                    val searchArtistsRowState = rememberLazyListState()
                                    LazyRow(
                                        state = searchArtistsRowState,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier
                                            .animateItem()
                                            .horizontalEdgeBlend(lazyListState = searchArtistsRowState, fadeWidth = 12.dp)
                                    ) {
                                        items(allArtists.size, key = { i -> "artist_${allArtists[i].title}_$i" }) { i ->
                                            SearchGridCard(item = allArtists[i], haptics = haptics, context = context, isAlbum = false)
                                        }
                                    }
                                }
                            }

                            if (isGoModeActive && isStreamingLoading) {
                                item(key = "streaming_loading_right") {
                                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp).animateItem(), contentAlignment = Alignment.Center) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                            M3CircularLoader(modifier = Modifier.size(20.dp), strokeWidth = 2.5f)
                                            Text(stringResource(R.string.universalsearchscreen_loading_streaming_results), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = horizontalPadding),
                        contentPadding = PaddingValues(
                            top = totalTopPadding,
                            bottom = totalBottomPadding
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (isGoModeActive && isStreamingLoading && !hasResults) {
                            item(key = "loading") {
                                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp).animateItem(), contentAlignment = Alignment.Center) {
                                    M3CircularLoader(modifier = Modifier.size(48.dp), strokeWidth = 4f)
                                }
                            }
                        } else {
                            val allSongs = buildList {
                                matchedLocalSongs.take(3).forEach { song ->
                                    add(SongSearchItem("LOCAL", song.title, "${song.artist} • ${song.album}", song.artworkUri, song) {
                                        if (query.isNotBlank()) localViewModel.addSearchQuery(query)
                                        handleAction("LOCAL") { onLocalSongClick(song, matchedLocalSongs) }
                                    })
                                }
                                matchedStreamingSongs.take(3).forEach { song ->
                                    add(SongSearchItem("STREAMING", song.title, "${song.artist} • ${song.album}", song.artworkUri, song) {
                                        if (query.isNotBlank()) localViewModel.addSearchQuery(query)
                                        handleAction("STREAMING") { onStreamingSongClick(song) }
                                    })
                                }
                            }

                            if (allSongs.isNotEmpty()) {
                                item(key = "songs_group") {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .animateItem(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
                                    ) {
                                        Text(
                                            text = stringResource(R.string.settings_tab_songs),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
                                        )

                                        Column(
                                            modifier = Modifier.padding(horizontal = 4.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            allSongs.forEachIndexed { index, item ->
                                                UniversalSearchSongItem(
                                                    title = item.title,
                                                    subtitle = item.subtitle,
                                                    artworkUri = item.artworkUri,
                                                    mode = item.mode,
                                                    onClick = item.onClick,
                                                    onMoreClick = {
                                                        selectedSongForOptions = item.originalSong
                                                        showSongOptionsSheet = true
                                                    },
                                                    haptics = haptics,
                                                    index = index,
                                                    totalCount = allSongs.size
                                                )
                                            }
                                        }

                                        val totalSongs = matchedLocalSongs.size + matchedStreamingSongs.size
                                        if (totalSongs > allSongs.size) {
                                            Spacer(modifier = Modifier.height(12.dp))
                                            InfinitySurface(
                                                variant = InfinitySurfaceVariant.PILL,
                                                shape = CircleShape,
                                                borderWidth = 0.dp,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                                                        showAllSongsPage = true
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 18.dp, vertical = 13.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "${context.getString(R.string.search_view_all_songs)} · $totalSongs",
                                                        style = MaterialTheme.typography.labelLarge.copy(
                                                            fontWeight = FontWeight.SemiBold,
                                                            fontFeatureSettings = "tnum"
                                                        ),
                                                        color = InfinityTokens.palette().foreground
                                                    )
                                                    Icon(
                                                        imageVector = MaterialSymbolIcon("chevron_right"),
                                                        contentDescription = stringResource(R.string.cd_view_all),
                                                        tint = InfinityTokens.palette().mutedForeground,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            val allAlbums = buildList {
                                matchedLocalAlbums.take(6).forEach { album ->
                                    add(SearchGridItem("LOCAL", album.title, album.artist, album.artworkUri) {
                                        if (query.isNotBlank()) localViewModel.addSearchQuery(query)
                                        handleAction("LOCAL") { onLocalAlbumClick(album) }
                                    })
                                }
                                matchedStreamingAlbums.take(6).forEach { album ->
                                    add(SearchGridItem("STREAMING", album.title, album.artist, album.artworkUri) {
                                        if (query.isNotBlank()) localViewModel.addSearchQuery(query)
                                        handleAction("STREAMING") { onStreamingAlbumClick(album) }
                                    })
                                }
                            }
                            if (allAlbums.isNotEmpty()) {
                                item(key = "albums_header") {
                                    Text(stringResource(R.string.settings_tab_albums), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp).animateItem())
                                }
                                item(key = "albums_grid") {
                                    val searchAlbumsRowState = rememberLazyListState()
                                    LazyRow(
                                        state = searchAlbumsRowState,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier
                                            .animateItem()
                                            .horizontalEdgeBlend(lazyListState = searchAlbumsRowState, fadeWidth = 12.dp)
                                    ) {
                                        items(allAlbums.size, key = { i -> "album_${allAlbums[i].title}_$i" }) { i ->
                                            SearchGridCard(item = allAlbums[i], haptics = haptics, context = context, isAlbum = true)
                                        }
                                    }
                                }
                            }

                            val allArtists = buildList {
                                matchedLocalArtists.take(6).forEach { artist ->
                                    add(SearchGridItem("LOCAL", artist.name, "${artist.numberOfTracks} tracks", artist.artworkUri) {
                                        if (query.isNotBlank()) localViewModel.addSearchQuery(query)
                                        handleAction("LOCAL") { onLocalArtistClick(artist) }
                                    })
                                }
                                matchedStreamingArtists.take(6).forEach { artist ->
                                    add(SearchGridItem("STREAMING", artist.name, "Streaming Artist", artist.artworkUri) {
                                        if (query.isNotBlank()) localViewModel.addSearchQuery(query)
                                        handleAction("STREAMING") { onStreamingArtistClick(artist) }
                                    })
                                }
                            }
                            if (allArtists.isNotEmpty()) {
                                item(key = "artists_header") {
                                    Text(stringResource(R.string.settings_tab_artists), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp).animateItem())
                                }
                                item(key = "artists_grid") {
                                    val searchArtistsRowState = rememberLazyListState()
                                    LazyRow(
                                        state = searchArtistsRowState,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier
                                            .animateItem()
                                            .horizontalEdgeBlend(lazyListState = searchArtistsRowState, fadeWidth = 12.dp)
                                    ) {
                                        items(allArtists.size, key = { i -> "artist_${allArtists[i].title}_$i" }) { i ->
                                            SearchGridCard(item = allArtists[i], haptics = haptics, context = context, isAlbum = false)
                                        }
                                    }
                                }
                            }

                            val allPlaylists = buildList {
                                matchedLocalPlaylists.take(5).forEach { playlist ->
                                    add(Triple("LOCAL", playlist.name, "Local Playlist") to {
                                        if (query.isNotBlank()) localViewModel.addSearchQuery(query)
                                        handleAction("LOCAL") { onLocalPlaylistClick(playlist) }
                                    })
                                }
                                matchedStreamingPlaylists.take(5).forEach { playlist ->
                                    add(Triple("STREAMING", playlist.name, "Streaming Playlist") to {
                                        if (query.isNotBlank()) localViewModel.addSearchQuery(query)
                                        handleAction("STREAMING") { onStreamingPlaylistClick(playlist) }
                                    })
                                }
                            }
                            if (allPlaylists.isNotEmpty()) {
                                item(key = "playlists_group") {
                                    SearchPlaylistsList(
                                        header = stringResource(R.string.settings_tab_playlists),
                                        playlists = allPlaylists,
                                        onSelect = { action ->
                                            HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                            action()
                                        },
                                        modifier = Modifier.animateItem(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
                                    )
                                }
                            }

                            if (isGoModeActive && isStreamingLoading) {
                                item(key = "streaming_loading") {
                                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp).animateItem(), contentAlignment = Alignment.Center) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                            M3CircularLoader(modifier = Modifier.size(20.dp), strokeWidth = 2.5f)
                                            Text(stringResource(R.string.universalsearchscreen_loading_streaming_results), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Top Floating Search Bar & Controls Area (zero overlap over Browse by Genre cards)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0f to MaterialTheme.colorScheme.background,
                            0.78f to MaterialTheme.colorScheme.background.copy(alpha = 0.94f),
                            1f to Color.Transparent
                        )
                    )
                )
                .statusBarsPadding()
        ) {
        Column(
            modifier = Modifier
                .then(
                    if (isTablet) {
                        Modifier.widthIn(max = 680.dp).align(Alignment.TopCenter)
                    } else {
                        Modifier.fillMaxWidth()
                    }
                )
                .padding(horizontal = horizontalPadding)
                .padding(top = 10.dp, bottom = 14.dp)
                .animateContentSize(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium))
                .align(Alignment.TopCenter)
        ) {
            val palette = InfinityTokens.palette()
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InfinityIconPill(
                    icon = RhythmIcons.Back,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = handleBack,
                    size = 50.dp,
                    iconSize = 20.dp,
                )

                InfinitySurface(
                    variant = InfinitySurfaceVariant.BAR,
                    shape = CircleShape,
                    borderWidth = 0.dp,
                    modifier = Modifier.weight(1f).height(50.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(RhythmIcons.Search, contentDescription = null, modifier = Modifier.size(19.dp), tint = palette.mutedForeground)
                        Spacer(modifier = Modifier.width(10.dp))
                        BasicTextField(
                            state = searchTextFieldState,
                            modifier = Modifier.weight(1f).focusRequester(focusRequester),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = palette.foreground,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = (-0.1).sp,
                            ),
                            lineLimits = TextFieldLineLimits.SingleLine,
                            cursorBrush = SolidColor(palette.accent),
                            decorator = { innerTextField ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (searchTextFieldState.text.isEmpty()) {
                                        Text(
                                            stringResource(R.string.universalsearchscreen_search_everywhere),
                                            style = MaterialTheme.typography.bodyLarge.copy(letterSpacing = (-0.05).sp),
                                            color = palette.mutedForeground,
                                        )
                                    }
                                    innerTextField()
                                }
                            }
                        )
                        if (query.isNotEmpty()) {
                            IconButton(onClick = {
                                HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                query = ""
                            }, modifier = Modifier.size(32.dp)) {
                                Icon(MaterialSymbolIcon("close", filled = true), contentDescription = stringResource(R.string.ui_clear), modifier = Modifier.size(17.dp), tint = palette.mutedForeground)
                            }
                        }
                    }
                }

                InfinityIconPill(
                    icon = RhythmIcons.FilterList,
                    contentDescription = stringResource(R.string.cd_filters),
                    onClick = {
                        HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                        showFilters = !showFilters
                    },
                    size = 50.dp,
                    iconSize = 20.dp,
                    tone = if (showFilters) InfinityButtonTone.ACCENT else InfinityButtonTone.SURFACE,
                )
            }

            AnimatedVisibility(
                visible = showFilters,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                val filterTabs = listOf(
                    InfinitySegmentItem("ALL", "All"),
                    InfinitySegmentItem("SONGS", stringResource(R.string.settings_tab_songs)),
                    InfinitySegmentItem("ALBUMS", stringResource(R.string.settings_tab_albums)),
                    InfinitySegmentItem("ARTISTS", stringResource(R.string.settings_tab_artists)),
                    InfinitySegmentItem("PLAYLISTS", stringResource(R.string.settings_tab_playlists)),
                )
                InfinitySubSegmentedRail(
                    items = filterTabs,
                    selected = activeFilterTab,
                    onSelect = { tabId ->
                        HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                        activeFilterTab = tabId
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                )
            }
        }
    }

        AnimatedVisibility(
            visible = showAllSongsPage,
            enter = fadeIn(animationSpec = tween(300)) + slideInVertically(
                initialOffsetY = { it },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            ),
            exit = fadeOut(animationSpec = tween(250)) + slideOutVertically(
                targetOffsetY = { it },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        ) {
            UniversalAllSongsPage(
                localSongs = matchedLocalSongs,
                streamingSongs = matchedStreamingSongs,
                onBack = { showAllSongsPage = false },
                onOptionsClick = { songObj ->
                    selectedSongForOptions = songObj
                    showSongOptionsSheet = true
                },
                onLocalSongClick = { song, songsList -> handleAction("LOCAL") { onLocalSongClick(song, songsList) } },
                onStreamingSongClick = { song -> handleAction("STREAMING") { onStreamingSongClick(song) } },
                haptics = haptics
            )
        }

        if (showSongOptionsSheet) {
            selectedSongForOptions?.let { songObj ->
            val localSong = songObj as? Song
            val streamingSong = songObj as? StreamingSong
            val isLocal = localSong != null
            val targetSong = remember(songObj) {
                localSong ?: streamingSong?.toLocalSong()
            }
            if (targetSong != null) {
            val isFavorite = if (localSong != null) {
                favoriteSongs.contains(localSong.id)
            } else {
                streamingLikedSongs.any { it.id == streamingSong?.id }
            }

            SongOverflowBottomSheet(
                song = targetSong,
                onDismiss = { showSongOptionsSheet = false },
                onPlay = {
                    handleAction(if (isLocal) "LOCAL" else "STREAMING") {
                        if (localSong != null) {
                            onLocalSongClick(localSong, matchedLocalSongs)
                        } else if (streamingSong != null) {
                            onStreamingSongClick(streamingSong)
                        }
                    }
                    showSongOptionsSheet = false
                },
                onPlayNext = {
                    handleAction(if (isLocal) "LOCAL" else "STREAMING") {
                        if (localSong != null) {
                            localViewModel.playNext(localSong)
                        } else if (streamingSong != null) {
                            streamingViewModel.playNext(streamingSong, localViewModel)
                        }
                    }
                    showSongOptionsSheet = false
                },
                onAddToQueue = {
                    handleAction(if (isLocal) "LOCAL" else "STREAMING") {
                        if (localSong != null) {
                            localViewModel.addSongToQueue(localSong)
                        } else if (streamingSong != null) {
                            streamingViewModel.addSongToQueue(streamingSong, localViewModel)
                        }
                    }
                    showSongOptionsSheet = false
                },
                onAddToPlaylist = {
                    selectedSongForPlaylist = localSong ?: streamingSong?.toLocalSong()
                    showAddToPlaylistSheet = true
                    showSongOptionsSheet = false
                },
                onToggleFavorite = {
                    if (localSong != null) {
                        localViewModel.toggleFavorite(localSong)
                    } else if (streamingSong != null) {
                        val isCurrentlyLiked = streamingLikedSongs.any { it.id == streamingSong.id }
                        if (isCurrentlyLiked) {
                            streamingViewModel.unlikeSong(streamingSong)
                            Toast.makeText(context, R.string.universalsearchscreen_removed_from_streaming_favorites, Toast.LENGTH_SHORT).show()
                        } else {
                            streamingViewModel.likeSong(streamingSong)
                            Toast.makeText(context, R.string.universalsearchscreen_added_to_streaming_favorites, Toast.LENGTH_SHORT).show()
                        }
                    }
                    showSongOptionsSheet = false
                },
                isFavorite = isFavorite,
                onShowSongInfo = {
                    selectedSongForInfo = targetSong
                    isSongInfoStreaming = !isLocal
                    showSongInfoInEditMode = false
                    showSongInfoSheet = true
                    showSongOptionsSheet = false
                },
                onEditSong = if (localSong != null) {
                    {
                        selectedSongForInfo = targetSong
                        isSongInfoStreaming = false
                        showSongInfoInEditMode = true
                        showSongInfoSheet = true
                        showSongOptionsSheet = false
                    }
                } else null,
                onGoToAlbum = {
                    showSongOptionsSheet = false
                    if (localSong != null) {
                        val allLocalAlbums = localViewModel.albums.value.ifEmpty { localViewModel.filteredAlbums.value }
                        val album = allLocalAlbums.findAlbumForSong(localSong)
                            ?: localSong.album.trim().takeIf { it.isNotBlank() }?.let { albumTitle ->
                                Album(
                                    id = localSong.albumId.ifBlank { "unknown_$albumTitle" },
                                    title = albumTitle,
                                    artist = localSong.albumArtist?.takeIf { it.isNotBlank() } ?: localSong.artist,
                                    artworkUri = localSong.artworkUri
                                )
                            }
                        if (album != null) {
                            handleAction("LOCAL") { onLocalAlbumClick(album) }
                        } else Toast.makeText(context, R.string.universalsearchscreen_album_not_found, Toast.LENGTH_SHORT).show()
                    } else if (streamingSong != null) {
                        if (streamingSong.albumId != null) {
                            val streamingAlbum = StreamingAlbum(
                                id = streamingSong.albumId,
                                title = streamingSong.album,
                                artist = streamingSong.artist,
                                artworkUri = streamingSong.artworkUri,
                                songCount = 0,
                                year = null,
                                sourceType = streamingSong.sourceType
                            )
                            handleAction("STREAMING") { onStreamingAlbumClick(streamingAlbum) }
                        } else {
                            Toast.makeText(context, R.string.universalsearchscreen_album_not_found, Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onGoToArtist = {
                    showSongOptionsSheet = false
                    if (localSong != null) {
                        val separatorEnabled = appSettings.artistSeparatorEnabled.value
                        val delimiters = appSettings.artistSeparatorDelimiters.value.ifBlank { AppSettings.DEFAULT_ARTIST_SEPARATOR_DELIMITERS }
                        val songArtistNames = chromahub.rhythm.app.util.ArtistSeparator.splitArtistNames(
                            artistName = localSong.artist,
                            delimiters = delimiters,
                            enabled = separatorEnabled
                        )
                        val artist = songArtistNames.firstNotNullOfOrNull { name ->
                            localArtists.find { it.name.equals(name, ignoreCase = true) }
                        } ?: songArtistNames.firstOrNull()?.trim()?.takeIf { it.isNotBlank() }?.let { name ->
                            Artist(id = name, name = name)
                        } ?: localSong.artist.trim().takeIf { it.isNotBlank() }?.let { name ->
                            Artist(id = name, name = name)
                        }
                        if (artist != null) {
                            handleAction("LOCAL") { onLocalArtistClick(artist) }
                        } else Toast.makeText(context, R.string.universalsearchscreen_artist_not_found, Toast.LENGTH_SHORT).show()
                    } else if (streamingSong != null) {
                        val streamingArtist = StreamingArtist(
                            id = streamingSong.albumArtist ?: streamingSong.artist,
                            name = streamingSong.artist,
                            artworkUri = streamingSong.artworkUri,
                            songCount = 0,
                            albumCount = 0,
                            sourceType = streamingSong.sourceType
                        )
                        handleAction("STREAMING") { onStreamingArtistClick(streamingArtist) }
                    }
                },
                onAddToBlacklist = if (localSong != null) {
                    {
                        handleAction("LOCAL") {
                            appSettings.addToBlacklist(localSong.id)
                            Toast.makeText(context, context.getString(R.string.song_added_to_blacklist_format, localSong.title), Toast.LENGTH_SHORT).show()
                        }
                        showSongOptionsSheet = false
                    }
                } else null,
                onDeleteSong = if (localSong != null) {
                    {
                        handleAction("LOCAL") {
                            localViewModel.deleteSong(localSong)
                        }
                        showSongOptionsSheet = false
                    }
                } else null,
                isStreaming = !isLocal
            )
            }
            }
        }

        if (showAddToPlaylistSheet) {
            selectedSongForPlaylist?.let { targetSong ->
            AddToPlaylistBottomSheet(
                song = targetSong,
                playlists = localPlaylists,
                onDismissRequest = { showAddToPlaylistSheet = false },
                onAddToPlaylist = { playlist ->
                    localViewModel.addSongToPlaylist(targetSong, playlist.id) { msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                    showAddToPlaylistSheet = false
                },
                onCreateNewPlaylist = {
                    showAddToPlaylistSheet = false
                    showCreatePlaylistDialog = true
                }
            )
            }
        }

        if (showSongInfoSheet && selectedSongForInfo != null) {
            SongInfoBottomSheet(
                song = selectedSongForInfo,
                onDismiss = {
                    showSongInfoSheet = false
                    showSongInfoInEditMode = false
                },
                startInEditMode = showSongInfoInEditMode,
                appSettings = appSettings,
                isStreamingMode = isSongInfoStreaming,
                onEditSong = { title, artist, album, genre, year, trackNumber, artworkUri, removeArtwork, albumArtist, composer, discNumber, onComplete ->
                    pendingMetadataEditCompleteCallback = onComplete
                    try {
                        val infoSong = selectedSongForInfo
                        if (infoSong == null) {
                            pendingMetadataEditCompleteCallback?.invoke(false)
                            pendingMetadataEditCompleteCallback = null
                        } else {
                        localViewModel.saveMetadataChanges(
                            song = infoSong,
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
                                    Toast.makeText(context, context.getString(R.string.failed_to_request_permission, e.message ?: ""), Toast.LENGTH_LONG).show()
                                    localViewModel.cancelPendingMetadataWrite()
                                    pendingMetadataEditCompleteCallback?.invoke(false)
                                    pendingMetadataEditCompleteCallback = null
                                }
                            }
                        )
                        }
                    } catch (e: Exception) {
                        Toast.makeText(context, context.getString(R.string.unexpected_error, e.message ?: ""), Toast.LENGTH_LONG).show()
                        android.util.Log.w("UniversalSearchScreen", "Metadata update failed for song: ${selectedSongForInfo?.title}", e)
                        pendingMetadataEditCompleteCallback?.invoke(false)
                        pendingMetadataEditCompleteCallback = null
                    }
                },
                onShowLyricsEditor = { }
            )
        }

        if (showCreatePlaylistDialog) {
            CreatePlaylistDialog(
                onDismiss = { showCreatePlaylistDialog = false },
                song = selectedSongForPlaylist,
                onConfirm = { name ->
                    localViewModel.createPlaylist(name)
                    showCreatePlaylistDialog = false
                },
                onConfirmWithSong = { name ->
                    selectedSongForPlaylist?.let { song ->
                        localViewModel.createPlaylist(name, listOf(song)) { msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    } ?: run {
                        localViewModel.createPlaylist(name)
                    }
                    showCreatePlaylistDialog = false
                }
            )
        }
    }
}

private fun StreamingSong.toLocalSong(): Song {
    return Song(
        id = this.id,
        title = this.title,
        artist = this.artist,
        album = this.album,
        albumId = this.albumId ?: "",
        duration = this.duration,
        uri = (this.streamingUrl ?: this.previewUrl ?: "").toUri(),
        artworkUri = this.artworkUri?.let { (it).toUri() },
        trackNumber = 0,
        year = 0,
        genre = null,
        albumArtist = this.albumArtist
    )
}

data class SearchGridItem(
    val mode: String,
    val title: String,
    val subtitle: String,
    val artworkUrl: Any?,
    val onClick: () -> Unit
)

data class SongSearchItem(
    val mode: String,
    val title: String,
    val subtitle: String,
    val artworkUri: Any?,
    val originalSong: Any,
    val onClick: () -> Unit
)

private fun groupedSongItemShape(index: Int, totalCount: Int): RoundedCornerShape {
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
fun UniversalSearchSongItem(
    title: String,
    subtitle: String,
    artworkUri: Any?,
    mode: String,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback,
    index: Int = 0,
    totalCount: Int = 1
) {
    val context = LocalContext.current
    val palette = InfinityTokens.palette()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.982f else 1f,
        animationSpec = InfinityMotion.pressSpring(),
        label = "search_song_press_scale"
    )
    val rowBg by animateColorAsState(
        targetValue = if (isPressed) {
            if (palette.isDark) Color.White.copy(alpha = 0.05f) else Color(0xFF101218).copy(alpha = 0.04f)
        } else {
            Color.Transparent
        },
        animationSpec = InfinityMotion.fastTween(),
        label = "search_song_row_bg"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(14.dp))
            .background(rowBg, RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                onClick()
            }
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(10.dp))
        ) {
            M3ImageUtils.TrackImage(
                imageUrl = artworkUri,
                trackName = title,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxSize(),
                applyExpressiveShape = false
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 13.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    letterSpacing = (-0.15).sp
                ),
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = palette.foreground
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                    color = palette.mutedForeground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (mode == "STREAMING") {
                    Icon(
                        imageVector = MaterialSymbolIcon("cloud", filled = true),
                        contentDescription = "Streaming",
                        modifier = Modifier.size(12.dp),
                        tint = palette.mutedForeground.copy(alpha = 0.72f)
                    )
                }
            }
        }

        IconButton(
            onClick = {
                HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                onMoreClick()
            },
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = RhythmIcons.More,
                contentDescription = stringResource(R.string.content_desc_more_options),
                tint = palette.mutedForeground.copy(alpha = 0.56f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SearchGridCard(
    item: SearchGridItem,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback,
    context: android.content.Context,
    isAlbum: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = InfinityTokens.palette()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.955f else 1f,
        animationSpec = InfinityMotion.pressSpring(),
        label = "grid_card_scale"
    )
    val cardWidth = if (isAlbum) 142.dp else 112.dp

    Column(
        modifier = modifier
            .width(cardWidth)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                item.onClick()
            },
        horizontalAlignment = if (isAlbum) Alignment.Start else Alignment.CenterHorizontally
    ) {
        if (isAlbum) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp))
            ) {
                M3ImageUtils.AlbumArt(
                    imageUrl = item.artworkUrl,
                    albumName = item.title,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxSize(),
                    applyExpressiveShape = false
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .clip(CircleShape)
            ) {
                M3ImageUtils.ArtistImage(
                    imageUrl = item.artworkUrl,
                    artistName = item.title,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxSize(),
                    applyExpressiveShape = false
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = item.title,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.5.sp,
                letterSpacing = (-0.1).sp
            ),
            fontWeight = FontWeight.Medium,
            color = palette.foreground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (isAlbum) TextAlign.Start else TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = item.subtitle,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal
            ),
            color = palette.mutedForeground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (isAlbum) TextAlign.Start else TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SearchRecentHeader(
    title: String,
    clearLabel: String,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = InfinityTokens.palette()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.2.sp
            ),
            color = palette.mutedForeground
        )
        Text(
            text = clearLabel,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium
            ),
            color = palette.mutedForeground.copy(alpha = 0.85f),
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onClear)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun SearchHistoryList(
    history: List<String>,
    onSelect: (String) -> Unit,
    onRemove: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = InfinityTokens.palette()
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        history.forEach { item ->
            val src = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .infinityPress(src, pressedScale = 0.985f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(interactionSource = src, indication = null) { onSelect(item) }
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = MaterialSymbolIcon("history"),
                    contentDescription = null,
                    tint = palette.mutedForeground.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = item,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                    color = palette.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable { onRemove(item) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = MaterialSymbolIcon("close"),
                        contentDescription = stringResource(R.string.universalsearchscreen_remove_search),
                        tint = palette.mutedForeground.copy(alpha = 0.55f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchPlaylistsList(
    header: String,
    playlists: List<Pair<Triple<String, String, String>, () -> Unit>>,
    onSelect: (() -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = InfinityTokens.palette()
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = header,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = palette.mutedForeground,
            modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
        )
        playlists.forEach { (info, action) ->
            val (mode, title, subtitle) = info
            val src = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .infinityPress(src, pressedScale = 0.985f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(interactionSource = src, indication = null) { onSelect(action) }
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.fillCard),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (mode == "STREAMING") MaterialSymbolIcon("cloud") else RhythmIcons.Playlist,
                        contentDescription = null,
                        tint = palette.foreground.copy(alpha = 0.8f),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                        fontWeight = FontWeight.Medium,
                        color = palette.foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                        color = palette.mutedForeground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = MaterialSymbolIcon("chevron_right"),
                    contentDescription = null,
                    tint = palette.mutedForeground.copy(alpha = 0.5f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UniversalAllSongsPage(
    localSongs: List<Song>,
    streamingSongs: List<StreamingSong>,
    onBack: () -> Unit,
    onOptionsClick: (Any) -> Unit,
    onLocalSongClick: (Song, List<Song>) -> Unit,
    onStreamingSongClick: (StreamingSong) -> Unit,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback
) {
    val context = LocalContext.current
    val allSongs = buildList {
        localSongs.forEach { add(it to "LOCAL") }
        streamingSongs.forEach { add(it to "STREAMING") }
    }

    val miniPlayerBottomPadding = LocalMiniPlayerPadding.current.calculateBottomPadding()
    val contentBottomPadding = (miniPlayerBottomPadding + 20.dp).coerceAtLeast(96.dp)
    val isTablet = windowScreenWidthDp() >= 600
    val horizontalPadding = if (isTablet) 28.dp else 18.dp

    CollapsibleHeaderScreen(
        title = stringResource(R.string.settings_tab_songs),
        showBackButton = true,
        onBackClick = onBack,
        containerColor = MaterialTheme.colorScheme.background
    ) { modifier ->
        LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(
                start = horizontalPadding,
                end = horizontalPadding,
                top = 12.dp,
                bottom = contentBottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            item(key = "header_spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
            itemsIndexed(
                items = allSongs,
                key = { index, _ -> "song_$index" }
            ) { index, item ->
                val isLocal = item.second == "LOCAL"
                val title = if (isLocal) (item.first as Song).title else (item.first as StreamingSong).title
                val artist = if (isLocal) (item.first as Song).artist else (item.first as StreamingSong).artist
                val album = if (isLocal) (item.first as Song).album else (item.first as StreamingSong).album
                val artworkUri = if (isLocal) (item.first as Song).artworkUri else (item.first as StreamingSong).artworkUri

                UniversalSearchSongItem(
                    title = title,
                    subtitle = "$artist • $album",
                    artworkUri = artworkUri,
                    mode = item.second,
                    onClick = {
                        if (isLocal) onLocalSongClick(item.first as Song, localSongs)
                        else onStreamingSongClick(item.first as StreamingSong)
                    },
                    onMoreClick = {
                        onOptionsClick(item.first)
                    },
                    haptics = haptics,
                    index = index,
                    totalCount = allSongs.size
                )
            }
        }
    }
}

@Composable
private fun UniversalGenreBrowseSection(
    genres: List<String>,
    genreSongCounts: Map<String, Int>,
    isGenreDetectionComplete: Boolean,
    onGenreClick: (String) -> Unit
) {
    val palette = InfinityTokens.palette()
    val isActuallyLoading = !isGenreDetectionComplete && genres.isEmpty()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
    ) {
        Text(
            text = stringResource(R.string.search_browse_by_genre),
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.2.sp
            ),
            color = palette.mutedForeground,
            modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
        )

        if (isActuallyLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                M3CircularLoader(
                    modifier = Modifier.size(28.dp),
                    color = palette.mutedForeground,
                    strokeWidth = 2.5f
                )
            }
        } else if (genres.isNotEmpty()) {
            val isTablet = windowScreenWidthDp() >= 600
            val columnsCount = if (isTablet) 3 else 2
            val rows = remember(genres, columnsCount) { genres.chunked(columnsCount) }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { rowGenres ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowGenres.forEach { genre ->
                            UniversalGenreBrowseItemCard(
                                genre = genre,
                                songCount = genreSongCounts[genre] ?: 0,
                                onClick = { onGenreClick(genre) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowGenres.size < columnsCount) {
                            repeat(columnsCount - rowGenres.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UniversalGenreBrowseItemCard(
    genre: String,
    songCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = InfinityTokens.palette()
    val src = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(16.dp)

    Row(
        modifier = modifier
            .height(54.dp)
            .infinityPress(src, pressedScale = 0.968f)
            .clip(shape)
            .background(palette.fillCard, shape)
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = genre,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.15).sp
            ),
            color = palette.foreground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )
        Text(
            text = songCount.toString(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                fontFeatureSettings = "tnum"
            ),
            color = palette.mutedForeground.copy(alpha = 0.72f),
            maxLines = 1
        )
    }
}
