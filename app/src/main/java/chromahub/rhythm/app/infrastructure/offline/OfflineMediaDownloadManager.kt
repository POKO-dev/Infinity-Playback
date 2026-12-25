/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.offline

import android.content.Context
import android.net.Uri
import android.util.Log
import chromahub.rhythm.app.core.utils.NetworkUtils
import chromahub.rhythm.app.features.local.data.repository.LyricsRepositoryDelegate
import chromahub.rhythm.app.features.local.data.repository.MusicRepository
import chromahub.rhythm.app.network.AppleMusicCanvasProvider
import chromahub.rhythm.app.network.CanvasArtwork
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.shared.data.model.Song
import coil.Coil
import coil.request.CachePolicy
import coil.request.ImageRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class OfflineCategory(val displayName: String) {
    DYNAMIC_COVERS("Dynamic Covers"),
    ARTWORK("High-Res Artwork"),
    WORD_SYNCED_LYRICS("Word-Synced Lyrics"),
    METADATA("Track Metadata"),
    ALL("All Offline Media"),
}

data class OfflineDownloadState(
    val activeCategory: OfflineCategory? = null,
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val completedCount: Int = 0,
    val totalCount: Int = 0,
    val currentTrackLabel: String = "",
    val statusMessage: String = "",
    val canvasBytes: Long = 0L,
    val canvasCount: Int = 0,
    val artworkBytes: Long = 0L,
    val artworkCount: Int = 0,
    val lyricsBytes: Long = 0L,
    val lyricsCount: Int = 0,
    val metadataReadyCount: Int = 0,
    val totalLibrarySongs: Int = 0,
    val scannedAlbums: Int = 0,
    val totalAlbums: Int = 0,
    val downloadedCovers: Int = 0,
    val skippedCovers: Int = 0,
) {
    val totalBytes: Long get() = canvasBytes + artworkBytes + lyricsBytes
}

/**
 * Coordinates full-library offline caching for Dynamic Covers (Apple Music Canvas loops),
 * high-resolution track artwork, word-synced lyrics, and extracted audio metadata.
 *
 * Dynamic Covers are deduplicated per album using real 2-level HLS stitching
 * (master .m3u8 -> highest-quality video variant .m3u8 -> #EXT-X-MAP init + fMP4 segments)
 * and indexed by BOTH album key AND every song ID in that album so Now Playing and Album Detail
 * play offline-first without hitting the network.
 */
class OfflineMediaDownloadManager private constructor(context: Context) {

    companion object {
        private const val TAG = "OfflineMediaManager"
        private const val CANVAS_DIR_NAME = "offline_canvas"
        private const val ARTWORK_DIR_NAME = "offline_artwork"
        private const val LYRICS_DIR_NAME = "lyrics"
        private const val CANVAS_INDEX_FILE = "canvas_index.json"
        private const val MIN_VIDEO_BYTES = 16L * 1024L

        @Volatile
        private var instance: OfflineMediaDownloadManager? = null

        fun getInstance(context: Context): OfflineMediaDownloadManager =
            instance ?: synchronized(this) {
                instance ?: OfflineMediaDownloadManager(context.applicationContext).also {
                    instance = it
                }
            }

        private fun hashKey(raw: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(raw.trim().lowercase(Locale.ROOT).toByteArray(Charsets.UTF_8))
            return digest.take(16).joinToString("") { "%02x".format(it) }
        }

        private fun albumCanonicalKey(album: String?, artist: String?): String {
            val cleanArtist = AppleMusicCanvasProvider.normalizeCanvasArtistName(artist.orEmpty())
                .lowercase(Locale.ROOT)
            val cleanAlbum = AppleMusicCanvasProvider.normalizeCanvasAlbumTitle(album.orEmpty())
                .lowercase(Locale.ROOT)
            return "alb|$cleanArtist|$cleanAlbum"
        }

        private fun songLegacyHash(artist: String?, title: String?): String =
            hashKey("${artist.orEmpty().trim()}_${title.orEmpty().trim()}")
    }

    private val appContext = context.applicationContext
    private val appSettings = AppSettings.getInstance(appContext)
    private val repository = MusicRepository(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val canvasDir = File(appContext.filesDir, CANVAS_DIR_NAME).apply { mkdirs() }
    private val artworkDir = File(appContext.filesDir, ARTWORK_DIR_NAME).apply { mkdirs() }
    private val lyricsDir = File(appContext.filesDir, LYRICS_DIR_NAME).apply { mkdirs() }
    private val indexFile = File(canvasDir, CANVAS_INDEX_FILE)
    private val indexLock = Any()

    // Maps songId -> filename, and albumCanonicalKey -> filename
    private val songCanvasMap = HashMap<String, String>()
    private val albumCanvasMap = HashMap<String, String>()

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val _state = MutableStateFlow(OfflineDownloadState())
    val state: StateFlow<OfflineDownloadState> = _state.asStateFlow()

    @Volatile
    private var paused = false
    private var activeJob: Job? = null

    init {
        AppleMusicCanvasProvider.init(appContext)
        loadCanvasIndex()
        scope.launch { refreshStats() }
        scope.launch {
            var lastEmitMs = 0L
            var lastCompleted = -1
            var wasRunning = false
            _state.collect { snap ->
                val enabled = appSettings.liveUpdateOfflineDownloadEnabled.value
                if (snap.isRunning && enabled) {
                    val now = android.os.SystemClock.elapsedRealtime()
                    if (!wasRunning || snap.completedCount != lastCompleted && (now - lastEmitMs >= 550L || snap.completedCount >= snap.totalCount)) {
                        lastEmitMs = now
                        lastCompleted = snap.completedCount
                        chromahub.rhythm.app.infrastructure.service.OxytocinLiveUpdateController.postOfflineDownloadLiveUpdate(
                            context = appContext,
                            completed = snap.completedCount,
                            total = snap.totalCount,
                            statusMessage = snap.currentTrackLabel.ifBlank { snap.statusMessage },
                            hyperOsFocusEnabled = appSettings.hyperOsFocusLyricsEnabled.value,
                        )
                    }
                    wasRunning = true
                } else if (wasRunning) {
                    wasRunning = false
                    lastCompleted = -1
                    chromahub.rhythm.app.infrastructure.service.OxytocinLiveUpdateController.cancelOfflineDownloadLiveUpdate(appContext)
                }
            }
        }
    }

    private fun loadCanvasIndex() {
        synchronized(indexLock) {
            songCanvasMap.clear()
            albumCanvasMap.clear()
            if (!indexFile.exists()) return
            runCatching {
                val root = JSONObject(indexFile.readText(Charsets.UTF_8))
                root.optJSONObject("songs")?.let { songsObj ->
                    val keys = songsObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = songsObj.optString(k)
                        if (v.isNotBlank()) songCanvasMap[k] = v
                    }
                }
                root.optJSONObject("albums")?.let { albumsObj ->
                    val keys = albumsObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = albumsObj.optString(k)
                        if (v.isNotBlank()) albumCanvasMap[k] = v
                    }
                }
            }.onFailure { e ->
                Log.w(TAG, "Failed to read canvas index: ${e.message}")
            }
        }
    }

    private fun saveCanvasIndex() {
        synchronized(indexLock) {
            runCatching {
                val root = JSONObject()
                val songsObj = JSONObject()
                songCanvasMap.forEach { (k, v) -> songsObj.put(k, v) }
                val albumsObj = JSONObject()
                albumCanvasMap.forEach { (k, v) -> albumsObj.put(k, v) }
                root.put("songs", songsObj)
                root.put("albums", albumsObj)
                val tmp = File(canvasDir, "$CANVAS_INDEX_FILE.tmp")
                tmp.writeText(root.toString(), Charsets.UTF_8)
                if (!tmp.renameTo(indexFile)) {
                    tmp.copyTo(indexFile, overwrite = true)
                    tmp.delete()
                }
            }.onFailure { e ->
                Log.w(TAG, "Failed to save canvas index: ${e.message}")
            }
        }
    }

    private fun existingCanvasFile(fileName: String?): File? {
        if (fileName.isNullOrBlank()) return null
        val f = File(canvasDir, fileName)
        return f.takeIf { it.exists() && it.length() >= MIN_VIDEO_BYTES }
    }

    fun resolveLocalCanvasFile(
        artist: String?,
        title: String?,
        album: String? = null,
        songId: String? = null,
    ): File? {
        synchronized(indexLock) {
            if (!songId.isNullOrBlank()) {
                existingCanvasFile(songCanvasMap[songId])?.let { return it }
            }
            if (!album.isNullOrBlank() && !artist.isNullOrBlank()) {
                existingCanvasFile(albumCanvasMap[albumCanonicalKey(album, artist)])?.let { return it }
            }
        }
        if (!artist.isNullOrBlank() || !title.isNullOrBlank()) {
            val legacy = File(canvasDir, "${songLegacyHash(artist, title)}.mp4")
            if (legacy.exists() && legacy.length() >= 1024L) return legacy
        }
        if (!album.isNullOrBlank() && !artist.isNullOrBlank()) {
            val albumFile = File(canvasDir, "${hashKey(albumCanonicalKey(album, artist))}.mp4")
            if (albumFile.exists() && albumFile.length() >= MIN_VIDEO_BYTES) return albumFile
        }
        return null
    }

    fun resolveLocalCanvasFileForAlbum(album: String?, artist: String?): File? {
        if (album.isNullOrBlank() || artist.isNullOrBlank()) return null
        val key = albumCanonicalKey(album, artist)
        synchronized(indexLock) {
            existingCanvasFile(albumCanvasMap[key])?.let { return it }
        }
        val albumFile = File(canvasDir, "${hashKey(key)}.mp4")
        return albumFile.takeIf { it.exists() && it.length() >= MIN_VIDEO_BYTES }
    }

    fun buildOfflineCanvasArtwork(
        artist: String?,
        title: String?,
        album: String? = null,
        songId: String? = null,
    ): CanvasArtwork? {
        val localFile = resolveLocalCanvasFile(artist, title, album, songId) ?: return null
        return CanvasArtwork(
            name = title,
            artist = artist,
            albumName = album,
            animated = null,
            videoUrl = Uri.fromFile(localFile).toString(),
        )
    }

    fun buildOfflineCanvasArtworkForAlbum(album: String?, artist: String?): CanvasArtwork? {
        val localFile = resolveLocalCanvasFileForAlbum(album, artist) ?: return null
        return CanvasArtwork(
            name = album,
            artist = artist,
            albumName = album,
            animated = null,
            videoUrl = Uri.fromFile(localFile).toString(),
        )
    }

    fun refreshStats() {
        scope.launch {
            val canvasFiles = canvasDir.listFiles().orEmpty()
                .filter { it.isFile && it.name.endsWith(".mp4") && it.length() >= MIN_VIDEO_BYTES }
            val lyricsFiles = lyricsDir.listFiles().orEmpty()
                .filter { it.isFile && it.name.endsWith(".json") }
            val artworkFiles = artworkDir.listFiles().orEmpty().filter { it.isFile }
            val songs = runCatching { repository.loadSongs(forceRefresh = false) }.getOrDefault(emptyList())
            val metadataReady = songs.count {
                it.bitrate != null && it.sampleRate != null && it.channels != null && !it.codec.isNullOrBlank()
            }
            val uniqueAlbums = songs.groupBy { albumGroupKey(it) }.size
            val coilBytes = runCatching {
                Coil.imageLoader(appContext).diskCache?.size ?: 0L
            }.getOrDefault(0L)

            _state.update {
                it.copy(
                    canvasBytes = canvasFiles.sumOf { f -> f.length() },
                    canvasCount = canvasFiles.size,
                    artworkBytes = artworkFiles.sumOf { f -> f.length() } + coilBytes,
                    artworkCount = artworkFiles.size.coerceAtLeast(songs.count { s -> s.artworkUri != null }),
                    lyricsBytes = lyricsFiles.sumOf { f -> f.length() },
                    lyricsCount = lyricsFiles.size,
                    metadataReadyCount = metadataReady,
                    totalLibrarySongs = songs.size,
                    totalAlbums = uniqueAlbums,
                )
            }
        }
    }

    fun togglePause() {
        if (!_state.value.isRunning) return
        paused = !paused
        _state.update {
            it.copy(
                isPaused = paused,
                statusMessage = if (paused) "Paused" else "Resuming download...",
            )
        }
    }

    fun cancel() {
        paused = false
        activeJob?.cancel()
        activeJob = null
        chromahub.rhythm.app.infrastructure.service.OxytocinLiveUpdateController.cancelOfflineDownloadLiveUpdate(appContext)
        _state.update {
            it.copy(
                isRunning = false,
                isPaused = false,
                activeCategory = null,
                currentTrackLabel = "",
                statusMessage = "Download cancelled",
            )
        }
        refreshStats()
    }

    fun clearCategory(category: OfflineCategory) {
        if (_state.value.isRunning) return
        scope.launch {
            when (category) {
                OfflineCategory.DYNAMIC_COVERS -> {
                    canvasDir.listFiles()?.forEach { it.delete() }
                    synchronized(indexLock) {
                        songCanvasMap.clear()
                        albumCanvasMap.clear()
                    }
                }
                OfflineCategory.ARTWORK -> {
                    artworkDir.listFiles()?.forEach { it.delete() }
                    runCatching { Coil.imageLoader(appContext).diskCache?.clear() }
                }
                OfflineCategory.WORD_SYNCED_LYRICS -> {
                    lyricsDir.listFiles()?.forEach { it.delete() }
                }
                OfflineCategory.METADATA -> Unit
                OfflineCategory.ALL -> {
                    canvasDir.listFiles()?.forEach { it.delete() }
                    artworkDir.listFiles()?.forEach { it.delete() }
                    lyricsDir.listFiles()?.forEach { it.delete() }
                    synchronized(indexLock) {
                        songCanvasMap.clear()
                        albumCanvasMap.clear()
                    }
                    runCatching { Coil.imageLoader(appContext).diskCache?.clear() }
                }
            }
            _state.update {
                it.copy(
                    scannedAlbums = 0,
                    downloadedCovers = 0,
                    skippedCovers = 0,
                    statusMessage = "Cleared ${category.displayName}",
                )
            }
            refreshStats()
        }
    }

    fun start(category: OfflineCategory) {
        if (_state.value.isRunning) return
        paused = false
        activeJob = scope.launch {
            runCatching {
                val requiresNetwork = category != OfflineCategory.METADATA
                if (requiresNetwork && !canUseNetwork()) {
                    _state.update {
                        it.copy(
                            isRunning = false,
                            activeCategory = null,
                            statusMessage = if (appSettings.offlineDownloadsWifiOnly.value) {
                                "Waiting for Wi-Fi (disable Wi-Fi Only to use mobile data)"
                            } else {
                                "No internet connection available"
                            },
                        )
                    }
                    return@launch
                }

                // Always scan the ENTIRE local library
                val songs = repository.loadSongs(forceRefresh = false)
                if (songs.isEmpty()) {
                    _state.update {
                        it.copy(
                            isRunning = false,
                            activeCategory = null,
                            statusMessage = "No songs found in your library",
                        )
                    }
                    return@launch
                }

                val uniqueAlbums = songs.groupBy { albumGroupKey(it) }.size
                _state.update {
                    it.copy(
                        isRunning = true,
                        isPaused = false,
                        activeCategory = category,
                        completedCount = 0,
                        totalCount = songs.size,
                        totalLibrarySongs = songs.size,
                        scannedAlbums = 0,
                        totalAlbums = uniqueAlbums,
                        downloadedCovers = 0,
                        skippedCovers = 0,
                        statusMessage = "Scanning ${songs.size} songs across $uniqueAlbums albums...",
                    )
                }

                when (category) {
                    OfflineCategory.DYNAMIC_COVERS -> downloadDynamicCovers(songs)
                    OfflineCategory.ARTWORK -> downloadArtwork(songs)
                    OfflineCategory.WORD_SYNCED_LYRICS -> downloadLyrics(songs)
                    OfflineCategory.METADATA -> extractMetadata(songs)
                    OfflineCategory.ALL -> {
                        val grandTotal = uniqueAlbums + songs.size * 3
                        _state.update { it.copy(totalCount = grandTotal, completedCount = 0) }
                        downloadDynamicCovers(songs, offset = 0, grandTotal = grandTotal)
                        downloadArtwork(songs, offset = uniqueAlbums, grandTotal = grandTotal)
                        downloadLyrics(songs, offset = uniqueAlbums + songs.size, grandTotal = grandTotal)
                        extractMetadata(songs, offset = uniqueAlbums + songs.size * 2, grandTotal = grandTotal)
                    }
                }

                val finalState = _state.value
                val finalMsg = if (category == OfflineCategory.DYNAMIC_COVERS || category == OfflineCategory.ALL) {
                    "Scanned ${finalState.scannedAlbums}/${finalState.totalAlbums} albums · ${finalState.downloadedCovers} saved · ${finalState.skippedCovers} unavailable"
                } else {
                    "${category.displayName} synced for offline use"
                }
                _state.update {
                    it.copy(
                        isRunning = false,
                        isPaused = false,
                        activeCategory = null,
                        currentTrackLabel = "",
                        statusMessage = finalMsg,
                    )
                }
            }.onFailure { err ->
                if (err is CancellationException) return@onFailure
                Log.w(TAG, "Offline download failed for $category", err)
                _state.update {
                    it.copy(
                        isRunning = false,
                        isPaused = false,
                        activeCategory = null,
                        statusMessage = err.message ?: "Download interrupted",
                    )
                }
            }
            refreshStats()
        }
    }

    private fun albumGroupKey(song: Song): String {
        val album = song.album.takeIf { it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true) }
        return if (album != null) {
            albumCanonicalKey(album, song.artist)
        } else {
            "single|${AppleMusicCanvasProvider.normalizeCanvasArtistName(song.artist).lowercase(Locale.ROOT)}|${AppleMusicCanvasProvider.normalizeCanvasSongTitle(song.title).lowercase(Locale.ROOT)}"
        }
    }

    private fun canUseNetwork(): Boolean =
        if (appSettings.offlineDownloadsWifiOnly.value) {
            NetworkUtils.isWifiConnected(appContext)
        } else {
            NetworkUtils.isNetworkAvailable(appContext)
        }

    private suspend fun awaitIfPaused() {
        while (paused) {
            currentCoroutineContext().ensureActive()
            delay(250L)
        }
    }

    private suspend fun downloadDynamicCovers(
        songs: List<Song>,
        offset: Int = 0,
        grandTotal: Int? = null,
    ) {
        canvasDir.mkdirs()
        val groups = songs.groupBy { albumGroupKey(it) }.entries.toList()
        val effectiveTotal = grandTotal ?: groups.size
        var saved = 0
        var skipped = 0

        groups.forEachIndexed { idx, (groupKey, groupSongs) ->
            currentCoroutineContext().ensureActive()
            awaitIfPaused()
            val sample = groupSongs.first()
            val displayAlbum = sample.album.takeIf { it.isNotBlank() && !it.equals("<unknown>", ignoreCase = true) }
                ?: sample.title

            _state.update {
                it.copy(
                    completedCount = offset + idx,
                    totalCount = effectiveTotal,
                    scannedAlbums = idx + 1,
                    totalAlbums = groups.size,
                    downloadedCovers = saved,
                    skippedCovers = skipped,
                    currentTrackLabel = "${sample.artist} — $displayAlbum (${groupSongs.size} tracks)",
                    statusMessage = "Dynamic Covers · ${idx + 1}/${groups.size} albums ($saved saved)",
                )
            }

            val fileName = "${hashKey(groupKey)}.mp4"
            val target = File(canvasDir, fileName)
            if (target.exists() && target.length() >= MIN_VIDEO_BYTES) {
                linkGroupToFile(groupKey, groupSongs, fileName)
                saved++
                return@forEachIndexed
            }

            if (!canUseNetwork()) {
                skipped++
                return@forEachIndexed
            }

            var success = false
            runCatching {
                val canvas = if (groupKey.startsWith("alb|")) {
                    AppleMusicCanvasProvider.getByAlbumArtist(
                        album = displayAlbum,
                        artist = sample.artist,
                    ) ?: AppleMusicCanvasProvider.getBySongArtist(
                        song = sample.title,
                        artist = sample.artist,
                        album = displayAlbum,
                    )
                } else {
                    AppleMusicCanvasProvider.getBySongArtist(
                        song = sample.title,
                        artist = sample.artist,
                        album = sample.album.takeIf { it.isNotBlank() },
                    )
                } ?: return@runCatching

                success = downloadCanvasToMp4(canvas, target)
                if (success) {
                    linkGroupToFile(groupKey, groupSongs, fileName)
                }
            }.onFailure { e ->
                Log.v(TAG, "Dynamic cover skip for $displayAlbum: ${e.message}")
            }

            if (success) {
                saved++
            } else {
                skipped++
            }
        }

        saveCanvasIndex()
        if (saved > 0) {
            appSettings.setAppleCanvasEnabled(true)
        }

        _state.update {
            it.copy(
                completedCount = offset + groups.size,
                scannedAlbums = groups.size,
                totalAlbums = groups.size,
                downloadedCovers = saved,
                skippedCovers = skipped,
                statusMessage = "Cached $saved animated album covers ($skipped unavailable)",
            )
        }
    }

    private fun linkGroupToFile(groupKey: String, songs: List<Song>, fileName: String) {
        synchronized(indexLock) {
            albumCanvasMap[groupKey] = fileName
            songs.forEach { song ->
                songCanvasMap[song.id] = fileName
                if (song.album.isNotBlank() && !song.album.equals("<unknown>", ignoreCase = true)) {
                    albumCanvasMap[albumCanonicalKey(song.album, song.artist)] = fileName
                }
            }
        }
    }

    /**
     * Downloads an animated cover as a real playable standalone `.mp4`:
     * - Direct `.mp4` URL -> atomic download.
     * - Apple Music 2-level HLS (`master.m3u8` -> highest-quality video variant `.m3u8` ->
     *   `#EXT-X-MAP` init fMP4 segment + all media segments stitched sequentially).
     */
    private suspend fun downloadCanvasToMp4(canvas: CanvasArtwork, target: File): Boolean =
        withContext(Dispatchers.IO) {
            val direct = canvas.videoUrl?.takeIf {
                it.isNotBlank() && !it.contains(".m3u8", ignoreCase = true)
            }
            if (direct != null) {
                return@withContext downloadFileAtomically(direct, target)
            }

            val playlistUrl = canvas.animated?.takeIf { it.isNotBlank() }
                ?: canvas.videoUrl?.takeIf { it.isNotBlank() }
                ?: return@withContext false

            if (!playlistUrl.contains(".m3u8", ignoreCase = true)) {
                return@withContext downloadFileAtomically(playlistUrl, target)
            }

            val masterBody = fetchText(playlistUrl) ?: return@withContext false
            val masterLines = masterBody.lines().map { it.trim() }.filter { it.isNotEmpty() }

            // Check if this is already a media playlist (contains #EXTINF or #EXT-X-MAP)
            val isMediaPlaylist = masterLines.any {
                it.startsWith("#EXTINF") || it.startsWith("#EXT-X-MAP")
            }

            val variantUrl: String
            val variantLines: List<String>
            if (isMediaPlaylist) {
                variantUrl = playlistUrl
                variantLines = masterLines
            } else {
                val chosen = pickBestVideoVariantUrl(playlistUrl, masterLines) ?: return@withContext false
                variantUrl = chosen
                val body = fetchText(variantUrl) ?: return@withContext false
                variantLines = body.lines().map { it.trim() }.filter { it.isNotEmpty() }
            }

            // Collect init segment (#EXT-X-MAP:URI="...") + all media segment URIs
            val initUri = variantLines
                .firstOrNull { it.startsWith("#EXT-X-MAP:", ignoreCase = true) && it.contains("URI=") }
                ?.substringAfter("URI=\"")
                ?.substringBefore("\"")
                ?.takeIf { it.isNotBlank() }
                ?.let { resolveRelativeUrl(variantUrl, it) }

            val segmentUrls = variantLines
                .filter { !it.startsWith("#") }
                .map { resolveRelativeUrl(variantUrl, it) }

            if (initUri == null && segmentUrls.isEmpty()) {
                return@withContext false
            }

            val tmp = File(target.parentFile, "${target.name}.tmp")
            val success = runCatching {
                FileOutputStream(tmp).use { output ->
                    if (initUri != null) {
                        if (!streamUrlInto(initUri, output)) {
                            throw IllegalStateException("Init segment download failed")
                        }
                    }
                    for (segUrl in segmentUrls) {
                        currentCoroutineContext().ensureActive()
                        if (!streamUrlInto(segUrl, output)) {
                            throw IllegalStateException("Media segment download failed")
                        }
                    }
                    output.flush()
                }
                tmp.length() >= MIN_VIDEO_BYTES
            }.getOrDefault(false)

            if (!success) {
                tmp.delete()
                return@withContext false
            }

            if (tmp.renameTo(target)) true else {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
                target.exists() && target.length() >= MIN_VIDEO_BYTES
            }
        }

    private data class HlsVariant(
        val url: String,
        val bandwidth: Long,
        val codecs: String,
        val isAvc: Boolean,
        val isVideo: Boolean,
    )

    private fun pickBestVideoVariantUrl(masterUrl: String, lines: List<String>): String? {
        val variants = mutableListOf<HlsVariant>()
        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            if (line.startsWith("#EXT-X-STREAM-INF:", ignoreCase = true)) {
                val attrs = line.substringAfter(":")
                val bandwidth = Regex("BANDWIDTH=(\\d+)").find(attrs)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
                val codecs = Regex("CODECS=\"([^\"]+)\"").find(attrs)?.groupValues?.get(1).orEmpty()
                val lowerCodecs = codecs.lowercase(Locale.ROOT)
                val isAudioOnly = lowerCodecs.isNotEmpty() &&
                    lowerCodecs.contains("mp4a") &&
                    !lowerCodecs.contains("avc") &&
                    !lowerCodecs.contains("hvc") &&
                    !lowerCodecs.contains("hev")
                val hasResolution = attrs.contains("RESOLUTION=", ignoreCase = true)
                val isAvc = lowerCodecs.contains("avc1") || lowerCodecs.contains("avc")
                var j = i + 1
                while (j < lines.size && lines[j].startsWith("#")) j++
                if (j < lines.size) {
                    val uri = resolveRelativeUrl(masterUrl, lines[j])
                    variants.add(
                        HlsVariant(
                            url = uri,
                            bandwidth = bandwidth,
                            codecs = codecs,
                            isAvc = isAvc,
                            isVideo = !isAudioOnly || hasResolution,
                        )
                    )
                }
                i = j + 1
            } else {
                i++
            }
        }
        val videoVariants = variants.filter { it.isVideo }
        if (videoVariants.isEmpty()) return null
        // Prefer H.264/AVC for universal hardware MediaCodec decoding, highest bitrate first.
        val avc = videoVariants.filter { it.isAvc }
        val pool = if (avc.isNotEmpty()) avc else videoVariants
        return pool.maxByOrNull { it.bandwidth }?.url
    }

    private fun resolveRelativeUrl(baseUrl: String, relativeOrAbs: String): String {
        if (relativeOrAbs.startsWith("http://", ignoreCase = true) ||
            relativeOrAbs.startsWith("https://", ignoreCase = true)
        ) {
            return relativeOrAbs
        }
        return runCatching {
            URI(baseUrl).resolve(relativeOrAbs).toString()
        }.getOrElse {
            baseUrl.substringBeforeLast("/") + "/" + relativeOrAbs.trimStart('/')
        }
    }

    private fun appleRequestBuilder(url: String): Request.Builder =
        Request.Builder()
            .url(url)
            .header("Origin", AppleMusicCanvasProvider.APPLE_ORIGIN)
            .header("Referer", AppleMusicCanvasProvider.APPLE_REFERER)
            .header("User-Agent", AppleMusicCanvasProvider.APPLE_USER_AGENT)

    private fun fetchText(url: String): String? = runCatching {
        httpClient.newCall(appleRequestBuilder(url).build()).execute().use { res ->
            if (!res.isSuccessful) return@use null
            res.body.string()
        }
    }.getOrNull()

    private fun streamUrlInto(url: String, output: FileOutputStream): Boolean =
        httpClient.newCall(appleRequestBuilder(url).build()).execute().use { res ->
            if (!res.isSuccessful) return@use false
            res.body.byteStream().use { input ->
                val buf = ByteArray(16 * 1024)
                var read: Int
                while (input.read(buf).also { read = it } != -1) {
                    output.write(buf, 0, read)
                }
            }
            true
        }

    private fun downloadFileAtomically(url: String, target: File): Boolean {
        val tmp = File(target.parentFile, "${target.name}.tmp")
        val ok = runCatching {
            FileOutputStream(tmp).use { output ->
                streamUrlInto(url, output).also { if (it) output.flush() }
            }
        }.getOrDefault(false)
        if (!ok || tmp.length() < MIN_VIDEO_BYTES) {
            tmp.delete()
            return false
        }
        return if (tmp.renameTo(target)) true else {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
            target.exists() && target.length() >= MIN_VIDEO_BYTES
        }
    }

    private suspend fun downloadArtwork(
        songs: List<Song>,
        offset: Int = 0,
        grandTotal: Int = songs.size,
    ) {
        val imageLoader = Coil.imageLoader(appContext)
        songs.chunked(12).forEachIndexed { batchIdx, chunk ->
            currentCoroutineContext().ensureActive()
            awaitIfPaused()
            val doneBase = batchIdx * 12
            _state.update {
                it.copy(
                    completedCount = offset + doneBase,
                    totalCount = grandTotal,
                    currentTrackLabel = chunk.firstOrNull()?.let { s -> "${s.artist} — ${s.title}" }.orEmpty(),
                    statusMessage = "High-Res Artwork (${doneBase + 1}/${songs.size})",
                )
            }
            if (canUseNetwork()) {
                val updated = runCatching { repository.fetchTrackArtwork(chunk) }.getOrDefault(chunk)
                updated.forEach { song ->
                    val uri = song.artworkUri ?: return@forEach
                    runCatching {
                        val req = ImageRequest.Builder(appContext)
                            .data(uri)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .build()
                        imageLoader.execute(req)
                    }
                }
            }
        }
        _state.update { it.copy(completedCount = offset + songs.size) }
    }

    private suspend fun downloadLyrics(
        songs: List<Song>,
        offset: Int = 0,
        grandTotal: Int = songs.size,
    ) {
        lyricsDir.mkdirs()
        songs.forEachIndexed { idx, song ->
            currentCoroutineContext().ensureActive()
            awaitIfPaused()
            _state.update {
                it.copy(
                    completedCount = offset + idx,
                    totalCount = grandTotal,
                    currentTrackLabel = "${song.artist} — ${song.title}",
                    statusMessage = "Word-Synced Lyrics (${idx + 1}/${songs.size})",
                )
            }
            val file = File(lyricsDir, LyricsRepositoryDelegate.cacheFileName(song.artist, song.title))
            if (file.exists() && file.length() > 32L) return@forEachIndexed
            if (!canUseNetwork()) return@forEachIndexed
            runCatching {
                repository.fetchLyrics(
                    artist = song.artist,
                    title = song.title,
                    songId = song.id,
                    songUri = song.uri,
                    forceRefresh = false,
                )
            }
        }
        _state.update { it.copy(completedCount = offset + songs.size) }
    }

    private suspend fun extractMetadata(
        songs: List<Song>,
        offset: Int = 0,
        grandTotal: Int = songs.size,
    ) {
        _state.update {
            it.copy(
                completedCount = offset,
                totalCount = grandTotal,
                statusMessage = "Extracting audio metadata...",
            )
        }
        repository.extractAudioMetadataInBackground(
            songs = songs,
            onProgress = { done, total ->
                _state.update {
                    it.copy(
                        completedCount = offset + done.coerceAtMost(songs.size),
                        totalCount = grandTotal,
                        statusMessage = "Track Metadata ($done/$total)",
                    )
                }
            },
        )
        _state.update { it.copy(completedCount = offset + songs.size) }
    }
}
