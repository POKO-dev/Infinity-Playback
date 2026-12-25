/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)

package chromahub.rhythm.app.features.local.presentation.screens

import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurface
import chromahub.rhythm.app.shared.presentation.infinity.InfinitySurfaceVariant
import chromahub.rhythm.app.shared.presentation.infinity.InfinityTokens
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinFrostedPopover
import chromahub.rhythm.app.shared.presentation.infinity.LocalInfinityHazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinBlurAnimatedText
import chromahub.rhythm.app.shared.presentation.infinity.OxytocinIcons
import chromahub.rhythm.app.shared.presentation.infinity.infinityPress
import chromahub.rhythm.app.shared.presentation.components.icons.RhythmIcons
import chromahub.rhythm.app.ui.theme.ActiveItemShape
import chromahub.rhythm.app.shared.presentation.components.icons.Icon
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import chromahub.rhythm.app.shared.presentation.components.dialogs.CustomizeArtistImageDialog

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import chromahub.rhythm.app.shared.presentation.components.common.horizontalEdgeBlend
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import chromahub.rhythm.app.R
import chromahub.rhythm.app.shared.presentation.components.player.PlayingEqIcon
import chromahub.rhythm.app.shared.presentation.components.player.formatDuration
import chromahub.rhythm.app.shared.presentation.components.AudioQualityIcon
import chromahub.rhythm.app.ui.LocalMiniPlayerPadding
import chromahub.rhythm.app.features.local.presentation.viewmodel.MusicViewModel
import chromahub.rhythm.app.shared.presentation.viewmodel.rememberMusicViewModel
import chromahub.rhythm.app.shared.data.model.Album
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.shared.data.model.ArtistArtworkSource
import chromahub.rhythm.app.shared.data.model.Artist
import chromahub.rhythm.app.shared.data.model.Song
import chromahub.rhythm.app.shared.presentation.components.common.M3PlaceholderType
import chromahub.rhythm.app.shared.presentation.components.common.M3CircularLoader
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveShapeTarget
import chromahub.rhythm.app.shared.presentation.components.common.rememberExpressiveShapeFor
import chromahub.rhythm.app.shared.presentation.components.common.RhythmSongMenuContent
import chromahub.rhythm.app.shared.presentation.components.common.RhythmSortMenuContent
import chromahub.rhythm.app.shared.presentation.components.common.RhythmSortMenuElevation
import chromahub.rhythm.app.shared.presentation.components.common.RhythmSortMenuShape
import chromahub.rhythm.app.shared.presentation.components.common.RhythmSortOption
import chromahub.rhythm.app.shared.presentation.components.common.HeaderAction
import chromahub.rhythm.app.shared.presentation.components.common.HeaderActionGroup
import chromahub.rhythm.app.shared.presentation.components.common.RhythmDetailActionButton
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonType
import chromahub.rhythm.app.network.WikipediaProvider
import chromahub.rhythm.app.util.HapticUtils
import chromahub.rhythm.app.util.HapticType
import chromahub.rhythm.app.util.ImageUtils
import chromahub.rhythm.app.util.M3ImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import chromahub.rhythm.app.util.windowScreenWidthDp
import chromahub.rhythm.app.util.windowScreenHeightDp

private enum class ArtistSortOrder {
    DEFAULT,
    TITLE_ASC,
    TITLE_DESC,
    DURATION_ASC,
    DURATION_DESC
}

private data class ArtistDetailContent(
    val songs: List<Song>,
    val albums: List<Album>
)

@Composable
fun ArtistDetailScreen(
    artistName: String,
    onBack: () -> Unit,
    onSongClick: (Song) -> Unit,
    onSongClickInContext: (Song, List<Song>) -> Unit = { song, _ -> onSongClick(song) },
    onAlbumClick: (Album) -> Unit,
    onPlayAll: (List<Song>) -> Unit,
    onShufflePlay: (List<Song>) -> Unit,
    onAddToQueueAll: (List<Song>) -> Unit = {},
    onAddToQueue: (Song) -> Unit,
    onAddSongToPlaylist: (Song) -> Unit,
    onPlayerClick: () -> Unit,
    onPlayNext: (Song) -> Unit = {},
    onToggleFavorite: (Song) -> Unit = {},
    favoriteSongs: Set<String> = emptySet(),
    onShowSongInfo: (Song) -> Unit = {},
    showPlayNextAction: Boolean = true,
    showAddToQueueAction: Boolean = true,
    showToggleFavoriteAction: Boolean = true,
    showAddToPlaylistAction: Boolean = true,
    showSongInfoAction: Boolean = true,
    currentSong: Song? = null,
    isPlaying: Boolean = false,
    artistOverride: Artist? = null,
    songsOverride: List<Song>? = null,
    albumsOverride: List<Album>? = null,
    isContentLoadingOverride: Boolean? = null,
    viewModel: MusicViewModel = rememberMusicViewModel()
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    BackHandler { onBack() }
    val isTablet = windowScreenWidthDp() >= 600
    val isLandscapeTablet = isTablet && windowScreenWidthDp() > windowScreenHeightDp()

    val appSettings = remember { AppSettings.getInstance(context) }
    val groupByAlbumArtist by appSettings.groupByAlbumArtist.collectAsState()
    val artistSeparatorEnabled by appSettings.artistSeparatorEnabled.collectAsState()
    val artistSeparatorDelimiters by appSettings.artistSeparatorDelimiters.collectAsState()
    val useHoursFormat by appSettings.useHoursInTimeFormat.collectAsState()
    val integrationsEnabled by appSettings.integrationsEnabled.collectAsState()
    val wikipediaApiEnabled by appSettings.wikipediaApiEnabled.collectAsState()
    val wikipediaApiActive = wikipediaApiEnabled && integrationsEnabled
    val albumScreenGradientBlur by appSettings.albumBottomSheetGradientBlur.collectAsState()
    
    // Get songs and albums from viewModel
    val allSongs by viewModel.filteredSongs.collectAsState()
    val allAlbums by viewModel.albums.collectAsState()
    val allArtists by viewModel.artists.collectAsState()
    
    val artist = remember(allArtists, artistName, artistOverride) {
        artistOverride ?: allArtists.find { it.name.equals(artistName, ignoreCase = true) }
    }

    var currentArtworkUri by remember(artist?.id, artist?.artworkUri) {
        mutableStateOf(artist?.artworkUri)
    }
    var showCustomizeImageDialog by remember { mutableStateOf(false) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && artist != null) {
            viewModel.updateArtistArtwork(artist, uri) {
                currentArtworkUri = uri
            }
        }
    }

    if (showCustomizeImageDialog && artist != null) {
        CustomizeArtistImageDialog(
            artistName = artist.name,
            onDismiss = { showCustomizeImageDialog = false },
            onSelectImage = {
                imagePickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onResetImage = {
                viewModel.updateArtistArtwork(artist, null) {
                    currentArtworkUri = null
                }
            }
        )
    }


    val artistContent by produceState<ArtistDetailContent?>(
        initialValue = if (songsOverride != null && albumsOverride != null) {
            ArtistDetailContent(songs = songsOverride, albums = albumsOverride)
        } else {
            null
        },
        allSongs,
        allAlbums,
        artistName,
        groupByAlbumArtist,
        artistSeparatorEnabled,
        artistSeparatorDelimiters,
        songsOverride,
        albumsOverride
    ) {
        if (songsOverride != null && albumsOverride != null) {
            value = ArtistDetailContent(songs = songsOverride, albums = albumsOverride)
            return@produceState
        }

        value = withContext(Dispatchers.Default) {
            fun splitArtistNames(artistNameStr: String): List<String> {
                return chromahub.rhythm.app.util.ArtistSeparator.splitArtistNames(
                    artistName = artistNameStr,
                    delimiters = artistSeparatorDelimiters,
                    enabled = artistSeparatorEnabled
                )
            }

            fun songMatchesArtist(song: Song): Boolean {
                val artistField = if (groupByAlbumArtist) {
                    val explicitAlbumArtist = song.albumArtist?.trim().orEmpty()
                    if (explicitAlbumArtist.isNotBlank() && !explicitAlbumArtist.equals("<unknown>", ignoreCase = true)) {
                        explicitAlbumArtist
                    } else {
                        song.artist
                    }
                } else {
                    song.artist
                }

                return splitArtistNames(artistField).any { it.equals(artistName, ignoreCase = true) }
            }

            val songs = allSongs.filter(::songMatchesArtist)
            val albums = allAlbums.filter { album -> album.songs.any { song -> songMatchesArtist(song) } }
            ArtistDetailContent(songs = songs, albums = albums)
        }
    }

    val rawArtistSongs = songsOverride ?: artistContent?.songs.orEmpty()
    val rawArtistAlbums = albumsOverride ?: artistContent?.albums.orEmpty()
    val isArtistContentLoading = isContentLoadingOverride ?: (
        if (songsOverride != null && albumsOverride != null) {
            false
        } else {
            artistContent == null
        }
    )

    // Sort State
    var sortOrder by remember { mutableStateOf(ArtistSortOrder.DEFAULT) }
    var showSortMenu by remember { mutableStateOf(false) }
    var albumSortNewestFirst by remember { mutableStateOf(true) }

    val artistAlbums = remember(rawArtistAlbums, albumSortNewestFirst) {
        chromahub.rhythm.app.core.domain.library.AlbumSortPolicy.sortArtistDiscography(
            albums = rawArtistAlbums,
            newestFirst = albumSortNewestFirst
        )
    }

    val artistSongs = remember(rawArtistSongs, sortOrder) {
        when (sortOrder) {
            ArtistSortOrder.DEFAULT -> rawArtistSongs
            ArtistSortOrder.TITLE_ASC -> rawArtistSongs.sortedBy { it.title.lowercase() }
            ArtistSortOrder.TITLE_DESC -> rawArtistSongs.sortedByDescending { it.title.lowercase() }
            ArtistSortOrder.DURATION_ASC -> rawArtistSongs.sortedBy { it.duration }
            ArtistSortOrder.DURATION_DESC -> rawArtistSongs.sortedByDescending { it.duration }
        }
    }

    val isArtistActive = remember(currentSong, artistSongs) {
        currentSong != null && artistSongs.any { it.id == currentSong.id }
    }
    val isArtistPlaying = isArtistActive && isPlaying
    val isShuffleActive by viewModel.isShuffleEnabled.collectAsState()

    // Artist description from Wikipedia if enabled
    var artistDescription by remember(artistName) { mutableStateOf<String?>(null) }
    var isDescriptionLoading by remember(artistName) { mutableStateOf(false) }

    LaunchedEffect(artistName, wikipediaApiActive) {
        if (artistName.isNotBlank() && wikipediaApiActive) {
            isDescriptionLoading = true
            withContext(Dispatchers.IO) {
                val desc = WikipediaProvider.getAlbumDescription(artistName, null)
                withContext(Dispatchers.Main) {
                    artistDescription = desc
                    isDescriptionLoading = false
                }
            }
        } else {
            artistDescription = null
        }
    }

    val imageRefreshRequestedArtistIds = remember { mutableStateListOf<String>() }
    LaunchedEffect(artist?.id, artist?.artworkUri, artistOverride) {
        if (artistOverride != null) {
            return@LaunchedEffect
        }
        val currentArtist = artist ?: return@LaunchedEffect
        if (currentArtist.artworkUri == null && !imageRefreshRequestedArtistIds.contains(currentArtist.id)) {
            imageRefreshRequestedArtistIds.add(currentArtist.id)
            viewModel.refreshArtistImage(currentArtist.id)
        }
    }

    val totalDuration = remember(rawArtistSongs) { rawArtistSongs.sumOf { it.duration } }
    val artistArtworkSource by appSettings.artistArtworkSource.collectAsState()
    val displayArtworkUri = if (artistArtworkSource == ArtistArtworkSource.DISABLED) null else (currentArtworkUri ?: rawArtistSongs.firstNotNullOfOrNull { it.artworkUri })
    val artistPalette = InfinityTokens.palette()
    val backgroundColor = artistPalette.background
    val artistArtShape = CircleShape

    if (isLandscapeTablet) {
        // Animated infinite transition for backdrop orbs (matching AlbumDetailScreen)
        val infiniteTransition = rememberInfiniteTransition(label = "tabletArtistBackdrop")
        val translationX1 by infiniteTransition.animateFloat(
            initialValue = -60f, targetValue = 60f,
            animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Reverse),
            label = "tx1"
        )
        val translationY1 by infiniteTransition.animateFloat(
            initialValue = -40f, targetValue = 40f,
            animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse),
            label = "ty1"
        )
        val pulseScale1 by infiniteTransition.animateFloat(
            initialValue = 0.92f, targetValue = 1.08f,
            animationSpec = infiniteRepeatable(tween(5000, easing = LinearEasing), RepeatMode.Reverse),
            label = "ps1"
        )
        val pulseScale2 by infiniteTransition.animateFloat(
            initialValue = 1.05f, targetValue = 0.95f,
            animationSpec = infiniteRepeatable(tween(6500, easing = LinearEasing), RepeatMode.Reverse),
            label = "ps2"
        )
        val rotationAngle by infiniteTransition.animateFloat(
            initialValue = 0f, targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(20000, easing = LinearEasing), RepeatMode.Restart),
            label = "rot"
        )

        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (albumScreenGradientBlur) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .blur(56.dp)
                            .alpha(0.68f)
                    ) {
                        if (displayArtworkUri != null) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .apply(ImageUtils.buildImageRequest(displayArtworkUri, artistName, context.cacheDir, M3PlaceholderType.ARTIST))
                                    .build(),
                                contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(340.dp)
                                .align(Alignment.TopStart)
                                .graphicsLayer {
                                    translationX = translationX1
                                    translationY = translationY1
                                    scaleX = pulseScale1
                                    scaleY = pulseScale1
                                    rotationZ = rotationAngle
                                }
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .size(420.dp)
                                .align(Alignment.BottomEnd)
                                .graphicsLayer {
                                    translationX = -translationX1 * 0.8f
                                    translationY = -translationY1 * 0.9f
                                    scaleX = pulseScale2
                                    scaleY = pulseScale2
                                    rotationZ = -rotationAngle * 1.2f
                                }
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.52f),
                                    MaterialTheme.colorScheme.background.copy(alpha = 0.78f)
                                )
                            )
                        )
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    // Left Panel: Info & Artwork (40%)
                    Surface(modifier = Modifier.weight(0.4f).fillMaxHeight(), color = Color.Transparent) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            IconButton(
                                onClick = {
                                    HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                    onBack()
                                },
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(16.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (artistPalette.isDark) Color.White.copy(alpha = 0.14f)
                                            else artistPalette.fillCard,
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = RhythmIcons.Back,
                                        contentDescription = stringResource(R.string.cd_back),
                                        tint = artistPalette.foreground,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(32.dp)
                                    .verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    contentAlignment = Alignment.BottomEnd,
                                    modifier = Modifier.size(280.dp)
                                ) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clickable {
                                                HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                                showCustomizeImageDialog = true
                                            },
                                        shape = artistArtShape,
                                        shadowElevation = 12.dp
                                    ) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .apply(
                                                    ImageUtils.buildImageRequest(
                                                        displayArtworkUri,
                                                        artistName,
                                                        context.cacheDir,
                                                        M3PlaceholderType.ARTIST
                                                    )
                                                )
                                                .build(),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    Surface(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .padding(6.dp)
                                            .clickable {
                                                HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                                showCustomizeImageDialog = true
                                            },
                                        shape = CircleShape,
                                        color = if (artistPalette.isDark) Color.White.copy(alpha = 0.22f) else artistPalette.fillCard,
                                        shadowElevation = 0.dp
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            Icon(
                                                imageVector = RhythmIcons.Edit,
                                                contentDescription = stringResource(R.string.content_desc_edit_image),
                                                tint = artistPalette.foreground,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(28.dp))

                                Text(
                                    text = artistName,
                                    style = MaterialTheme.typography.displaySmall,
                                    fontWeight = FontWeight.Black,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                // Clean details text (no raw chips below artist name)
                                val songsCount = rawArtistSongs.size.takeIf { it > 0 } ?: artist?.numberOfTracks ?: 0
                                val albumsCount = artistAlbums.size.takeIf { it > 0 } ?: artist?.numberOfAlbums ?: 0
                                val detailsText = buildString {
                                    append("$albumsCount albums • $songsCount tracks")
                                    if (totalDuration > 0) {
                                        append(" • ${formatDuration(totalDuration, useHoursFormat)}")
                                    }
                                }
                                Text(
                                    text = detailsText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                    textAlign = TextAlign.Center
                                )

                                if (!isArtistContentLoading && artistSongs.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(20.dp))
                                    ArtistActionButtons(
                                        artistSongs = artistSongs,
                                        onPlayAll = {
                                            if (artistSongs.isNotEmpty()) {
                                                onPlayAll(artistSongs)
                                                onPlayerClick()
                                            }
                                        },
                                        onShufflePlay = {
                                            if (artistSongs.isNotEmpty()) {
                                                onShufflePlay(artistSongs)
                                                onPlayerClick()
                                            }
                                        },
                                        onAddToQueueAll = {
                                            if (artistSongs.isNotEmpty()) {
                                                onAddToQueueAll(artistSongs)
                                            }
                                        },
                                        haptics = haptics,
                                        isArtistActive = isArtistActive,
                                        isArtistPlaying = isArtistPlaying,
                                        isShuffleActive = isShuffleActive,
                                        onPlayPause = { viewModel.togglePlayPause() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Right Panel: Actions, Albums & Songs (60%)
                    Surface(
                        modifier = Modifier
                            .weight(0.6f)
                            .fillMaxHeight(),
                        color = Color.Transparent
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                top = 24.dp,
                                bottom = (LocalMiniPlayerPadding.current.calculateBottomPadding() + 24.dp).coerceAtLeast(100.dp),
                                start = 16.dp,
                                end = 24.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (isArtistContentLoading) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        M3CircularLoader(modifier = Modifier.size(48.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 4f)
                                    }
                                }
                            }

                            if (!isArtistContentLoading && artistAlbums.isNotEmpty()) {
                                item {
                                    Spacer(modifier = Modifier.height(24.dp))
                                    ArtistAlbumsSection(
                                        artistAlbums = artistAlbums,
                                        viewModel = viewModel,
                                        onAlbumClick = onAlbumClick,
                                        haptics = haptics,
                                        newestFirst = albumSortNewestFirst,
                                        onToggleSort = { albumSortNewestFirst = !albumSortNewestFirst }
                                    )
                                }
                            }

                            if (!isArtistContentLoading && artistSongs.isNotEmpty()) {
                                item {
                                    Spacer(modifier = Modifier.height(24.dp))
                                    ArtistSongsSectionHeader(
                                        songsCount = artistSongs.size,
                                        context = context
                                    )
                                }

                                itemsIndexed(artistSongs, key = { _, song -> "artist_song_${song.id}" }) { index, song ->
                                    AnimateIn {
                                        ArtistSongItem(
                                            song = song,
                                            index = index,
                                            totalCount = artistSongs.size,
                                            onClick = {
                                                HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                                onSongClickInContext(song, artistSongs)
                                                onPlayerClick()
                                            },
                                            onAddToQueue = {
                                                HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                                onAddToQueue(song)
                                            },
                                            onAddToPlaylist = {
                                                HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                                onAddSongToPlaylist(song)
                                            },
                                            onPlayNext = {
                                                HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                                onPlayNext(song)
                                            },
                                            onToggleFavorite = {
                                                HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                                onToggleFavorite(song)
                                            },
                                            isFavorite = favoriteSongs.contains(song.id),
                                            onShowSongInfo = {
                                                HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                                onShowSongInfo(song)
                                            },
                                            showPlayNextAction = showPlayNextAction,
                                            showAddToQueueAction = showAddToQueueAction,
                                            showToggleFavoriteAction = showToggleFavoriteAction,
                                            showAddToPlaylistAction = showAddToPlaylistAction,
                                            showSongInfoAction = showSongInfoAction,
                                            currentSong = currentSong,
                                            isPlaying = isPlaying,
                                            useHoursFormat = useHoursFormat,
                                            haptics = haptics
                                        )
                                    }
                                }
                            }

                            if (artistDescription != null) {
                                item {
                                    Spacer(modifier = Modifier.height(24.dp))
                                    AboutArtistSection(
                                        description = artistDescription!!,
                                        modifier = Modifier.padding(horizontal = 24.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        // Mobile layout with live Haze blur + smooth GPU-only parallax scroll (zero nestedScroll stutter)
        val rootHaze = LocalInfinityHazeState.current
        val detailHaze = rememberHazeState()
        val artistListState = rememberLazyListState()
        val heroHeightDp = 420.dp
        val heroPx = with(LocalDensity.current) { heroHeightDp.toPx() }
        val collapsedFraction by remember(heroPx) {
            derivedStateOf {
                if (artistListState.firstVisibleItemIndex > 0) 1f
                else (artistListState.firstVisibleItemScrollOffset / (heroPx * 0.72f)).coerceIn(0f, 1f)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (rootHaze != null) Modifier.hazeSource(state = rootHaze) else Modifier),
        ) {
            val expandedAlpha = ((0.65f - collapsedFraction) / 0.4f).coerceIn(0f, 1f)

            if (expandedAlpha > 0.01f && !isArtistContentLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(450.dp)
                        .hazeSource(state = detailHaze)
                        .clipToBounds()
                        .graphicsLayer {
                            alpha = expandedAlpha
                            translationY = -collapsedFraction * 96f
                            scaleX = 1f + collapsedFraction * 0.06f
                            scaleY = 1f + collapsedFraction * 0.06f
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    ) {
                        if (displayArtworkUri != null) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .apply(ImageUtils.buildImageRequest(displayArtworkUri, artistName, context.cacheDir, M3PlaceholderType.ARTIST))
                                    .build(),
                                contentDescription = stringResource(R.string.artist_artwork_description, artistName),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                MaterialTheme.colorScheme.primaryContainer,
                                                MaterialTheme.colorScheme.tertiaryContainer
                                            )
                                        )
                                    )
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            backgroundColor.copy(alpha = 0.6f),
                                            backgroundColor
                                        )
                                    )
                                )
                        )
                    }

                    // Hero Artist Details - bottom aligned cleanly without raw chips
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(24.dp)
                            .graphicsLayer {
                                translationY = -collapsedFraction * 120f
                            }
                    ) {
                        Text(
                            text = artistName,
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        val songsCount = rawArtistSongs.size.takeIf { it > 0 } ?: artist?.numberOfTracks ?: 0
                        val albumsCount = artistAlbums.size.takeIf { it > 0 } ?: artist?.numberOfAlbums ?: 0
                        val detailsText = buildString {
                            append("$albumsCount albums • $songsCount tracks")
                            if (totalDuration > 0) {
                                append(" • ${formatDuration(totalDuration, useHoursFormat)}")
                            }
                        }
                        Text(
                            text = detailsText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (isArtistContentLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    M3CircularLoader(modifier = Modifier.size(56.dp), color = MaterialTheme.colorScheme.primary, strokeWidth = 5f)
                }
                FilledIconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(start = 16.dp, top = 8.dp)
                        .size(40.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Icon(
                        imageVector = RhythmIcons.Back,
                        contentDescription = stringResource(R.string.cd_back),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            val currentSortKey = when (sortOrder) {
                ArtistSortOrder.DEFAULT -> "DEFAULT"
                ArtistSortOrder.TITLE_ASC, ArtistSortOrder.TITLE_DESC -> "TITLE"
                ArtistSortOrder.DURATION_ASC, ArtistSortOrder.DURATION_DESC -> "DURATION"
            }
            val isAscending = when (sortOrder) {
                ArtistSortOrder.TITLE_DESC, ArtistSortOrder.DURATION_DESC -> false
                else -> true
            }
            val sortOptions = remember(context) {
                listOf(
                    RhythmSortOption("DEFAULT", "Default Order", RhythmIcons.FormatListNumbered),
                    RhythmSortOption("TITLE", context.getString(R.string.library_sort_title), RhythmIcons.SortByAlpha),
                    RhythmSortOption("DURATION", context.getString(R.string.sort_duration), RhythmIcons.AccessTime)
                )
            }

            Scaffold(
                modifier = Modifier
                    .fillMaxSize(),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    Column {
                        Spacer(modifier = Modifier.height(10.dp))
                        LargeTopAppBar(
                            title = {
                                val titleAlpha = ((collapsedFraction - 0.2f) / 0.4f).coerceIn(0f, 1f)
                                if (titleAlpha > 0.01f) {
                                    Box(
                                        modifier = Modifier
                                            .padding(start = 10.dp)
                                            .graphicsLayer { alpha = titleAlpha }
                                    ) {
                                        OxytocinBlurAnimatedText(
                                            text = artistName,
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = (20 + (26 - 20) * (1 - collapsedFraction)).sp,
                                            ),
                                            color = artistPalette.foreground,
                                            textAlign = TextAlign.Start,
                                            durationMs = 240,
                                        )
                                    }
                                }
                            },
                            navigationIcon = {
                                IconButton(
                                    onClick = {
                                        HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                        onBack()
                                    },
                                    modifier = Modifier.padding(start = 12.dp)
                                ) {
                                    InfinitySurface(
                                        variant = InfinitySurfaceVariant.PILL,
                                        shape = CircleShape,
                                        hazeState = detailHaze,
                                        blurEnabled = true,
                                        customTint = if (displayArtworkUri != null && collapsedFraction < 0.72f) Color.Black.copy(alpha = 0.34f) else artistPalette.fillControl,
                                        borderWidth = 0.dp,
                                        modifier = Modifier.size(40.dp),
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = RhythmIcons.Back,
                                                contentDescription = stringResource(R.string.cd_back),
                                                tint = if (displayArtworkUri != null && collapsedFraction < 0.72f) Color.White else artistPalette.foreground,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            },
                            actions = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(end = 14.dp)
                                ) {
                                    val pillTint = if (displayArtworkUri != null && collapsedFraction < 0.72f) Color.Black.copy(alpha = 0.34f) else artistPalette.fillControl
                                    val pillFg = if (displayArtworkUri != null && collapsedFraction < 0.72f) Color.White else artistPalette.foreground
                                    InfinitySurface(
                                        variant = InfinitySurfaceVariant.PILL,
                                        shape = CircleShape,
                                        hazeState = detailHaze,
                                        blurEnabled = true,
                                        customTint = pillTint,
                                        borderWidth = 0.dp,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clickable {
                                                HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                                showCustomizeImageDialog = true
                                            },
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = RhythmIcons.Edit,
                                                contentDescription = stringResource(R.string.content_desc_customize_artwork),
                                                tint = pillFg,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    Box {
                                        InfinitySurface(
                                            variant = InfinitySurfaceVariant.PILL,
                                            shape = CircleShape,
                                            hazeState = detailHaze,
                                            blurEnabled = true,
                                            customTint = pillTint,
                                            borderWidth = 0.dp,
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clickable {
                                                    HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                                    showSortMenu = true
                                                },
                                        ) {
                                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = RhythmIcons.Actions.Sort,
                                                    contentDescription = stringResource(R.string.content_desc_sort_songs),
                                                    tint = pillFg,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }


                                    }
                                }
                            },
                            
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = Color.Transparent,
                                scrolledContainerColor = Color.Transparent
                            )
                        )
                    }
                }
            ) { paddingValues ->
,
                    hazeState = detailHaze,
                    topPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 58.dp,
                    endPadding = 16.dp,
                    minWidth = 240.dp,
                ) {
                    val artKey = when (sortOrder) {
                        ArtistSortOrder.DEFAULT -> "DEFAULT"
                        ArtistSortOrder.TITLE_ASC, ArtistSortOrder.TITLE_DESC -> "TITLE"
                        ArtistSortOrder.DURATION_ASC, ArtistSortOrder.DURATION_DESC -> "DURATION"
                    }
                    val artAsc = when (sortOrder) {
                        ArtistSortOrder.TITLE_DESC, ArtistSortOrder.DURATION_DESC -> false
                        else -> true
                    }
                    val artSortOpts = remember(context) {
                        listOf(
                            RhythmSortOption("DEFAULT", "Default", RhythmIcons.Sort),
                            RhythmSortOption("TITLE", context.getString(R.string.library_sort_title), RhythmIcons.SortByAlpha),
                            RhythmSortOption("DURATION", context.getString(R.string.sort_duration), RhythmIcons.AccessTime),
                        )
                    }
                    RhythmSortMenuContent(
                        selectedKey = artKey,
                        isAscending = artAsc,
                        options = artSortOpts,
                        onKeySelected = { key ->
                            HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                            sortOrder = when (key) {
                                "DEFAULT" -> ArtistSortOrder.DEFAULT
                                "TITLE" -> if (artAsc) ArtistSortOrder.TITLE_ASC else ArtistSortOrder.TITLE_DESC
                                "DURATION" -> if (artAsc) ArtistSortOrder.DURATION_ASC else ArtistSortOrder.DURATION_DESC
                                else -> ArtistSortOrder.DEFAULT
                            }
                            showSortMenu = false
                        },
                        onDirectionToggled = { asc ->
                            HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                            sortOrder = when (artKey) {
                                "DEFAULT" -> ArtistSortOrder.DEFAULT
                                "TITLE" -> if (asc) ArtistSortOrder.TITLE_ASC else ArtistSortOrder.TITLE_DESC
                                "DURATION" -> if (asc) ArtistSortOrder.DURATION_ASC else ArtistSortOrder.DURATION_DESC
                                else -> ArtistSortOrder.DEFAULT
                            }
                            showSortMenu = false
                        }
                    )
                }
                Box(modifier = Modifier.fillMaxSize().hazeSource(state = detailHaze)) {
                    LazyColumn(
                        state = artistListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            top = 0.dp,
                            bottom = (LocalMiniPlayerPadding.current.calculateBottomPadding() + 24.dp).coerceAtLeast(100.dp),
                        ),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        item(key = "artist_hero_spacer") {
                            Spacer(modifier = Modifier.height(446.dp))
                        }
                        if (!isArtistContentLoading) {
                            // Action Buttons (Play / Shuffle / Queue)
                            item {
                                if (rawArtistSongs.isNotEmpty()) {
                                    ArtistActionButtons(
                                        artistSongs = artistSongs,
                                        onPlayAll = {
                                            if (artistSongs.isNotEmpty()) {
                                                onPlayAll(artistSongs)
                                                onPlayerClick()
                                            }
                                        },
                                        onShufflePlay = {
                                            if (artistSongs.isNotEmpty()) {
                                                onShufflePlay(artistSongs)
                                                onPlayerClick()
                                            }
                                        },
                                        onAddToQueueAll = {
                                            if (artistSongs.isNotEmpty()) {
                                                onAddToQueueAll(artistSongs)
                                            }
                                        },
                                        haptics = haptics,
                                        isArtistActive = isArtistActive,
                                        isArtistPlaying = isArtistPlaying,
                                        isShuffleActive = isShuffleActive,
                                        onPlayPause = { viewModel.togglePlayPause() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 24.dp, vertical = 8.dp)
                                    )
                                }
                            }

                            // Albums Section
                            if (artistAlbums.isNotEmpty()) {
                                item {
                                    Spacer(modifier = Modifier.height(20.dp))
                                    ArtistAlbumsSection(
                                        artistAlbums = artistAlbums,
                                        viewModel = viewModel,
                                        onAlbumClick = onAlbumClick,
                                        haptics = haptics,
                                        newestFirst = albumSortNewestFirst,
                                        onToggleSort = { albumSortNewestFirst = !albumSortNewestFirst }
                                    )
                                }
                            }

                            // Songs Section Header
                            if (artistSongs.isNotEmpty()) {
                                item {
                                    Spacer(modifier = Modifier.height(20.dp))
                                    ArtistSongsSectionHeader(
                                        songsCount = artistSongs.size,
                                        context = context
                                    )
                                }

                                itemsIndexed(artistSongs, key = { _, song -> "artist_song_${song.id}" }) { index, song ->
                                    AnimateIn {
                                        ArtistSongItem(
                                            song = song,
                                            index = index,
                                            totalCount = artistSongs.size,
                                            onClick = {
                                                HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                                onSongClickInContext(song, artistSongs)
                                                onPlayerClick()
                                            },
                                            onAddToQueue = {
                                                HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                                onAddToQueue(song)
                                            },
                                            onAddToPlaylist = {
                                                HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                                onAddSongToPlaylist(song)
                                            },
                                            onPlayNext = {
                                                HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                                onPlayNext(song)
                                            },
                                            onToggleFavorite = {
                                                HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                                onToggleFavorite(song)
                                            },
                                            isFavorite = favoriteSongs.contains(song.id),
                                            onShowSongInfo = {
                                                HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                                                onShowSongInfo(song)
                                            },
                                            showPlayNextAction = showPlayNextAction,
                                            showAddToQueueAction = showAddToQueueAction,
                                            showToggleFavoriteAction = showToggleFavoriteAction,
                                            showAddToPlaylistAction = showAddToPlaylistAction,
                                            showSongInfoAction = showSongInfoAction,
                                            currentSong = currentSong,
                                            isPlaying = isPlaying,
                                            useHoursFormat = useHoursFormat,
                                            haptics = haptics
                                        )
                                    }
                                }
                            }
                        }

                        if (artistDescription != null) {
                            item {
                                Spacer(modifier = Modifier.height(24.dp))
                                AboutArtistSection(
                                    description = artistDescription!!,
                                    modifier = Modifier.padding(horizontal = 24.dp)
                                )
                            }
                        }
                    }

                    val headerBlendAlpha by animateFloatAsState(
                        targetValue = ((collapsedFraction - 0.65f) / 0.35f).coerceIn(0f, 1f),
                        animationSpec = tween(250),
                        label = "artistHeaderBlendAlpha"
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(24.dp)
                            .graphicsLayer { alpha = headerBlendAlpha }
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        backgroundColor,
                                        backgroundColor.copy(alpha = 0.72f),
                                        backgroundColor.copy(alpha = 0.32f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }
            }
                OxytocinFrostedPopover(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false }

        }
    }
}

@Composable
private fun AboutArtistSection(
    description: String,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val aboutLabel = stringResource(R.string.artistdetail_about_artist)

    Column(modifier = modifier.fillMaxWidth()) {
        Icon(
            icon = RhythmIcons.Info,
            contentDescription = aboutLabel,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = if (expanded) Int.MAX_VALUE else 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
        )
        if (description.length > 150) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (expanded) "Show Less" else "Show More",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clickable { expanded = !expanded }
                    .align(Alignment.End)
            )
        }
    }
}

@Composable
private fun ArtistActionButtons(
    artistSongs: List<Song>,
    onPlayAll: () -> Unit,
    onShufflePlay: () -> Unit,
    onAddToQueueAll: () -> Unit,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback,
    modifier: Modifier = Modifier,
    isArtistActive: Boolean = false,
    isArtistPlaying: Boolean = false,
    isShuffleActive: Boolean = false,
    onPlayPause: () -> Unit = {}
) {
    val context = LocalContext.current
    val palette = InfinityTokens.palette()
    val playSrc = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val shuffleSrc = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val queueSrc = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val enabled = artistSongs.isNotEmpty()
    val playBg = if (palette.isDark) Color.White else palette.foreground
    val playFg = if (palette.isDark) Color(0xFF0B0C10) else Color.White
    val frostedBg = if (palette.isDark) Color.White.copy(alpha = 0.11f) else palette.fillCard

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .weight(1.25f)
                .height(48.dp)
                .infinityPress(playSrc, pressedScale = 0.94f)
                .clip(CircleShape)
                .background(if (enabled) playBg else playBg.copy(alpha = 0.4f), CircleShape)
                .clickable(enabled = enabled, interactionSource = playSrc, indication = null) {
                    HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                    if (isArtistActive) onPlayPause() else onPlayAll()
                },
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OxytocinIcons.PlayPauseMorph(
                    isPlaying = isArtistPlaying,
                    tint = playFg,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = if (isArtistPlaying) stringResource(R.string.action_pause)
                    else if (isArtistActive) stringResource(R.string.action_resume)
                    else stringResource(R.string.action_play_all),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = playFg,
                    maxLines = 1,
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .infinityPress(shuffleSrc, pressedScale = 0.94f)
                .clip(CircleShape)
                .background(
                    if (isArtistActive && isShuffleActive) palette.accent.copy(alpha = 0.24f) else frostedBg,
                    CircleShape,
                )
                .clickable(enabled = enabled, interactionSource = shuffleSrc, indication = null) {
                    HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                    onShufflePlay()
                },
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(
                    imageVector = RhythmIcons.Shuffle,
                    contentDescription = null,
                    tint = if (isArtistActive && isShuffleActive) palette.accent else palette.foreground,
                    modifier = Modifier.size(17.dp),
                )
                Text(
                    text = stringResource(R.string.cd_shuffle),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isArtistActive && isShuffleActive) palette.accent else palette.foreground,
                    maxLines = 1,
                )
            }
        }

        Box(
            modifier = Modifier
                .size(48.dp)
                .infinityPress(queueSrc, pressedScale = 0.92f)
                .clip(CircleShape)
                .background(frostedBg, CircleShape)
                .clickable(enabled = enabled, interactionSource = queueSrc, indication = null) {
                    HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                    onAddToQueueAll()
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = RhythmIcons.Queue,
                contentDescription = stringResource(R.string.action_add_to_queue),
                tint = palette.foreground,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

@Composable
private fun ArtistAlbumsSection(
    artistAlbums: List<Album>,
    viewModel: MusicViewModel,
    onAlbumClick: (Album) -> Unit,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback,
    newestFirst: Boolean = true,
    onToggleSort: (() -> Unit)? = null
) {
    val context = LocalContext.current
    
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = context.getString(R.string.bottomsheet_albums),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onToggleSort != null && artistAlbums.size > 1) {
                    val sortPalette = InfinityTokens.palette()
                    Surface(
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                            onToggleSort()
                        },
                        shape = CircleShape,
                        color = sortPalette.fillCard
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = context.getString(
                                    if (newestFirst) R.string.artist_albums_sort_newest
                                    else R.string.artist_albums_sort_oldest
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = sortPalette.mutedForeground,
                                fontWeight = FontWeight.Medium
                            )
                            Icon(
                                imageVector = if (newestFirst) RhythmIcons.ArrowDownward else RhythmIcons.ArrowUpward,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = sortPalette.mutedForeground
                            )
                        }
                    }
                }
                val countPalette = InfinityTokens.palette()
                Surface(
                    shape = CircleShape,
                    color = countPalette.fillCard
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = RhythmIcons.Album,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = countPalette.mutedForeground
                        )
                        Text(
                            text = "${artistAlbums.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = countPalette.foreground,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        
        val artistAlbumsListState = rememberLazyListState()
        LazyRow(
            state = artistAlbumsListState,
            modifier = Modifier.horizontalEdgeBlend(
                lazyListState = artistAlbumsListState,
                fadeWidth = 20.dp
            ),
            contentPadding = PaddingValues(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                items = artistAlbums,
                key = { "artistalbum_${it.id}" }
            ) { album ->
                ArtistAlbumCard(
                    album = album,
                    onClick = {
                        HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                        onAlbumClick(album)
                    },
                    onPlay = {
                        HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                        viewModel.playAlbum(album)
                    },
                    haptics = haptics
                )
            }
        }
    }
}

@Composable
private fun ArtistAlbumCard(
    album: Album,
    onClick: () -> Unit,
    onPlay: () -> Unit,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback
) {
    val context = LocalContext.current
    val palette = InfinityTokens.palette()
    val albumArtShape = RoundedCornerShape(16.dp)
    val cardSrc = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }

    Column(
        modifier = Modifier
            .width(138.dp)
            .infinityPress(cardSrc, pressedScale = 0.95f)
            .clickable(interactionSource = cardSrc, indication = null) {
                HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                onClick()
            },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(albumArtShape)
                .background(palette.fillCard)
        ) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .apply(
                        ImageUtils.buildImageRequest(
                            album.artworkUri,
                            album.title,
                            context.cacheDir,
                            M3PlaceholderType.ALBUM
                        )
                    )
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.48f), CircleShape)
                    .clickable {
                        HapticUtils.performHapticFeedback(context, haptics, HapticType.LIGHT)
                        onPlay()
                    },
                contentAlignment = Alignment.Center,
            ) {
                OxytocinIcons.Play(
                    tint = Color.White,
                    modifier = Modifier.size(13.dp),
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = album.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = palette.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${album.numberOfSongs} ${if (album.numberOfSongs == 1) "song" else "songs"}${if (album.year > 0) " · ${album.year}" else ""}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.mutedForeground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ArtistSongsSectionHeader(
    songsCount: Int,
    context: android.content.Context
) {
    val palette = InfinityTokens.palette()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = context.getString(R.string.bottomsheet_songs),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = palette.foreground,
        )

        Surface(
            shape = CircleShape,
            color = palette.fillCard
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = RhythmIcons.Music.Song,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp),
                    tint = palette.mutedForeground
                )
                Text(
                    text = "$songsCount",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.foreground,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ArtistSongItem(
    song: Song,
    onClick: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onPlayNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    isFavorite: Boolean,
    onShowSongInfo: () -> Unit,
    showPlayNextAction: Boolean = true,
    showAddToQueueAction: Boolean = true,
    showToggleFavoriteAction: Boolean = true,
    showAddToPlaylistAction: Boolean = true,
    showSongInfoAction: Boolean = true,
    currentSong: Song?,
    isPlaying: Boolean,
    useHoursFormat: Boolean,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback,
    index: Int = 0,
    totalCount: Int = 0,
    itemShape: RoundedCornerShape? = null
) {
    val context = LocalContext.current
    var showDropdown by remember { mutableStateOf(false) }
    val palette = InfinityTokens.palette()
    val isCurrentSong = currentSong?.id == song.id

    val containerColor by animateColorAsState(
        targetValue = when {
            isCurrentSong -> palette.accent.copy(alpha = if (palette.isDark) 0.14f else 0.09f)
            else -> Color.Transparent
        },
        animationSpec = tween(260),
        label = "containerColor"
    )

    val hasOverflowActions =
        showPlayNextAction ||
            showAddToQueueAction ||
            showToggleFavoriteAction ||
            showAddToPlaylistAction ||
            showSongInfoAction

    Surface(
        onClick = onClick,
        color = containerColor,
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(12.dp)),
            ) {
                M3ImageUtils.TrackImage(
                    imageUrl = song.artworkUri,
                    trackName = song.title,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxSize(),
                    applyExpressiveShape = false
                )
                if (isCurrentSong && isPlaying) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.42f)),
                        contentAlignment = Alignment.Center,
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
                    .padding(horizontal = 12.dp)
            ) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isCurrentSong) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (isCurrentSong) palette.accent else palette.foreground
                )
                Spacer(modifier = Modifier.height(1.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = song.album,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedForeground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    AudioQualityIcon(
                        song = song,
                        iconSize = 15.dp,
                        padding = 0.dp,
                        tint = if (isCurrentSong) palette.accent else null,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }

            if (song.duration > 0) {
                Text(
                    text = formatDuration(song.duration, useHoursFormat),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = palette.mutedForeground,
                    modifier = Modifier.padding(end = 2.dp)
                )
            }

            if (hasOverflowActions) {
                Box {
                    IconButton(
                        onClick = {
                            HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                            showDropdown = true
                        },
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(
                            imageVector = RhythmIcons.More,
                            contentDescription = stringResource(R.string.content_desc_more_options),
                            tint = if (isCurrentSong) palette.accent else palette.mutedForeground,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showDropdown,
                        onDismissRequest = {
                            HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                            showDropdown = false
                        },
                        modifier = Modifier
                            .widthIn(min = 220.dp)
                            .padding(4.dp),
                        containerColor = palette.fallbackSheet,
                        shadowElevation = 0.dp,
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        RhythmSongMenuContent(
                            song = song,
                            onPlayNext = if (showPlayNextAction) {
                                {
                                    HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                                    showDropdown = false
                                    onPlayNext()
                                }
                            } else null,
                            onAddToQueue = if (showAddToQueueAction) {
                                {
                                    HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                                    showDropdown = false
                                    onAddToQueue()
                                }
                            } else null,
                            isFavorite = isFavorite,
                            onToggleFavorite = if (showToggleFavoriteAction) {
                                {
                                    HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                                    showDropdown = false
                                    onToggleFavorite()
                                }
                            } else null,
                            onAddToPlaylist = if (showAddToPlaylistAction) {
                                {
                                    HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                                    showDropdown = false
                                    onAddToPlaylist()
                                }
                            } else null,
                            onShowSongInfo = if (showSongInfoAction) {
                                {
                                    HapticUtils.performHapticFeedback(context, haptics, HapticType.HEAVY)
                                    showDropdown = false
                                    onShowSongInfo()
                                }
                            } else null
                        )
                    }
                }
            }
        }
    }
}

private fun groupedArtistItemShape(index: Int, totalCount: Int): RoundedCornerShape {
    return when {
        totalCount <= 1 -> RoundedCornerShape(24.dp)
        index == 0 -> RoundedCornerShape(
            topStart = 24.dp, topEnd = 24.dp,
            bottomStart = 6.dp, bottomEnd = 6.dp
        )
        index == totalCount - 1 -> RoundedCornerShape(
            topStart = 6.dp, topEnd = 6.dp,
            bottomStart = 24.dp, bottomEnd = 24.dp
        )
        else -> RoundedCornerShape(6.dp)
    }
}

@Composable
private fun AnimateIn(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier = modifier) {
        content()
    }
}
