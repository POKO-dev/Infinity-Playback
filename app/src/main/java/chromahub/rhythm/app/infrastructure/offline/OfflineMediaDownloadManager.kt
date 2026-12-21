/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.infrastructure.offline

import android.content.Context
import android.net.Uri
import android.util.Log
import chromahub.rhythm.app.features.local.data.repository.LyricsRepositoryDelegate
import chromahub.rhythm.app.features.local.data.repository.MusicRepository
import chromahub.rhythm.app.network.AppleMusicCanvasProvider
import chromahub.rhythm.app.network.CanvasArtwork
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.shared.data.model.Song
import chromahub.rhythm.app.core.utils.NetworkUtils
import coil.Coil
import coil.request.CachePolicy
import coil.request.ImageRequest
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
import java.io.File
import java.io.FileOutputStream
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
) {
    val totalBytes: Long get() = canvasBytes + artworkBytes + lyricsBytes
}

/**
 * Coordinates offline caching for Dynamic Covers (Apple Music Canvas loops),
 * high-resolution track artwork, word-synced lyrics, and extracted audio metadata.
 *
 * Serves cached Dynamic Covers offline-first so playback keeps moving covers
 * even without network connectivity.
 */
class OfflineMediaDownloadManager private constructor(context: Context) {

    companion object {
        private const val TAG = "OfflineMediaManager"
        private const val CANVAS_DIR_NAME = "offline_canvas"
        private const val ARTWORK_DIR_NAME = "offline_artwork"
        private const val LYRICS_DIR_NAME = "lyrics"

        @Volatile
        private var instance: OfflineMediaDownloadManager? = null

        fun getInstance(context: Context): OfflineMediaDownloadManager =
            instance ?: synchronized(this) {
                instance ?: OfflineMediaDownloadManager(context.applicationContext).also {
                    instance = it
                }
            }

        private fun hashKey(artist: String?, title: String?): String {
            val raw = "${artist.orEmpty().trim().lowercase(Locale.ROOT)}_${title.orEmpty().trim().lowercase(Locale.ROOT)}"
            val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
            return digest.take(16).joinToString("") { "%02x".format(it) }
        }
    }

    private val appContext = context.applicationContext
    private val appSettings = AppSettings.getInstance(appContext)
    private val repository = MusicRepository(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val canvasDir = File(appContext.filesDir, CANVAS_DIR_NAME).apply { mkdirs() }
    private val artworkDir = File(appContext.filesDir, ARTWORK_DIR_NAME).apply { mkdirs() }
    private val lyricsDir = File(appContext.filesDir, LYRICS_DIR_NAME).apply { mkdirs() }

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val _state = MutableStateFlow(OfflineDownloadState())
    val state: StateFlow<OfflineDownloadState> = _state.asStateFlow()

    @Volatile
    private var paused = false
    private var activeJob: Job? = null

    init {
        scope.launch { refreshStats() }
    }

    fun resolveLocalCanvasFile(artist: String?, title: String?, album: String? = null): File? {
        if (artist.isNullOrBlank() && title.isNullOrBlank()) return null
        val candidate = File(canvasDir, "${hashKey(artist, title)}.mp4")
        return candidate.takeIf { it.exists() && it.length() > 1024L }
    }

    fun buildOfflineCanvasArtwork(artist: String?, title: String?, album: String? = null): CanvasArtwork? {
        val localFile = resolveLocalCanvasFile(artist, title, album) ?: return null
        return CanvasArtwork(
            name = title,
            artist = artist,
            albumName = album,
            animated = null,
            videoUrl = Uri.fromFile(localFile).toString(),
        )
    }

    fun refreshStats() {
        scope.launch {
            val canvasFiles = canvasDir.listFiles().orEmpty().filter { it.isFile && it.name.endsWith(".mp4") }
            val lyricsFiles = lyricsDir.listFiles().orEmpty().filter { it.isFile && it.name.endsWith(".json") }
            val artworkFiles = artworkDir.listFiles().orEmpty().filter { it.isFile }
            val songs = runCatching { repository.loadSongs(forceRefresh = false) }.getOrDefault(emptyList())
            val metadataReady = songs.count {
                it.bitrate != null && it.sampleRate != null && it.channels != null && !it.codec.isNullOrBlank()
            }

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
                }
                OfflineCategory.ARTWORK -> {
                    artworkDir.listFiles()?.forEach { it.delete() }
                    runCatching { Coil.imageLoader(appContext).diskCache?.clear() }
                }
                OfflineCategory.WORD_SYNCED_LYRICS -> {
                    lyricsDir.listFiles()?.forEach { it.delete() }
                }
                OfflineCategory.METADATA -> {
                    // Metadata lives inside library Room records; keep songs intact.
                }
                OfflineCategory.ALL -> {
                    canvasDir.listFiles()?.forEach { it.delete() }
                    artworkDir.listFiles()?.forEach { it.delete() }
                    lyricsDir.listFiles()?.forEach { it.delete() }
                    runCatching { Coil.imageLoader(appContext).diskCache?.clear() }
                }
            }
            _state.update { it.copy(statusMessage = "Cleared ${category.displayName}") }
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

                _state.update {
                    it.copy(
                        isRunning = true,
                        isPaused = false,
                        activeCategory = category,
                        completedCount = 0,
                        totalCount = songs.size,
                        totalLibrarySongs = songs.size,
                        statusMessage = "Preparing ${category.displayName}...",
                    )
                }

                when (category) {
                    OfflineCategory.DYNAMIC_COVERS -> downloadDynamicCovers(songs)
                    OfflineCategory.ARTWORK -> downloadArtwork(songs)
                    OfflineCategory.WORD_SYNCED_LYRICS -> downloadLyrics(songs)
                    OfflineCategory.METADATA -> extractMetadata(songs)
                    OfflineCategory.ALL -> {
                        val grandTotal = songs.size * 4
                        _state.update { it.copy(totalCount = grandTotal, completedCount = 0) }
                        downloadDynamicCovers(songs, offset = 0, grandTotal = grandTotal)
                        downloadArtwork(songs, offset = songs.size, grandTotal = grandTotal)
                        downloadLyrics(songs, offset = songs.size * 2, grandTotal = grandTotal)
                        extractMetadata(songs, offset = songs.size * 3, grandTotal = grandTotal)
                    }
                }

                _state.update {
                    it.copy(
                        isRunning = false,
                        isPaused = false,
                        activeCategory = null,
                        currentTrackLabel = "",
                        statusMessage = "${category.displayName} synced for offline use",
                    )
                }
            }.onFailure { err ->
                if (err is kotlinx.coroutines.CancellationException) return@onFailure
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

    private fun canUseNetwork(): Boolean {
        return if (appSettings.offlineDownloadsWifiOnly.value) {
            NetworkUtils.isWifiConnected(appContext)
        } else {
            NetworkUtils.isNetworkAvailable(appContext)
        }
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
        grandTotal: Int = songs.size,
    ) {
        canvasDir.mkdirs()
        var saved = 0
        songs.forEachIndexed { idx, song ->
            currentCoroutineContext().ensureActive()
            awaitIfPaused()
            _state.update {
                it.copy(
                    completedCount = offset + idx,
                    totalCount = grandTotal,
                    currentTrackLabel = "${song.artist} — ${song.title}",
                    statusMessage = "Dynamic Covers (${idx + 1}/${songs.size})",
                )
            }
            val target = File(canvasDir, "${hashKey(song.artist, song.title)}.mp4")
            if (target.exists() && target.length() > 1024L) {
                saved++
                return@forEachIndexed
            }
            if (!canUseNetwork()) return@forEachIndexed

            runCatching {
                val canvas = AppleMusicCanvasProvider.getBySongArtist(
                    song = song.title,
                    artist = song.artist,
                    album = song.album,
                ) ?: return@runCatching
                val sourceUrl = resolveDirectMp4Url(canvas) ?: return@runCatching
                if (downloadFileAtomically(sourceUrl, target)) {
                    saved++
                }
            }.onFailure { e ->
                Log.v(TAG, "Dynamic cover skip for ${song.title}: ${e.message}")
            }
        }
        _state.update {
            it.copy(
                completedCount = offset + songs.size,
                statusMessage = "Cached $saved dynamic covers",
            )
        }
    }

    private suspend fun resolveDirectMp4Url(canvas: CanvasArtwork): String? = withContext(Dispatchers.IO) {
        val direct = canvas.videoUrl?.takeIf { it.isNotBlank() && !it.contains(".m3u8", ignoreCase = true) }
        if (direct != null) return@withContext direct
        val playlistUrl = canvas.animated?.takeIf { it.isNotBlank() } ?: canvas.videoUrl?.takeIf { it.isNotBlank() }
            ?: return@withContext null
        if (!playlistUrl.contains(".m3u8", ignoreCase = true)) {
            return@withContext playlistUrl
        }
        // Parse HLS playlist for direct MP4 / variant URL
        val req = Request.Builder().url(playlistUrl).build()
        val body = httpClient.newCall(req).execute().use { res ->
            if (!res.isSuccessful) return@withContext null
            res.body.string()
        }
        val baseUrl = playlistUrl.substringBeforeLast("/") + "/"
        val lines = body.lines().map { it.trim() }.filter { it.isNotEmpty() }
        // Check master playlist for highest-bandwidth variant referencing mp4
        val mp4Line = lines.firstOrNull { !it.startsWith("#") && it.contains(".mp4", ignoreCase = true) }
        if (mp4Line != null) {
            return@withContext if (mp4Line.startsWith("http")) mp4Line else baseUrl + mp4Line
        }
        val initUri = lines.firstOrNull { it.startsWith("#EXT-X-MAP:URI=") }
            ?.substringAfter("URI=\"")
            ?.substringBefore("\"")
        if (!initUri.isNullOrBlank()) {
            return@withContext if (initUri.startsWith("http")) initUri else baseUrl + initUri
        }
        null
    }

    private fun downloadFileAtomically(url: String, target: File): Boolean {
        val tmp = File(target.parentFile, "${target.name}.tmp")
        val req = Request.Builder().url(url).build()
        httpClient.newCall(req).execute().use { res ->
            if (!res.isSuccessful) return false
            val body = res.body
            body.byteStream().use { input ->
                FileOutputStream(tmp).use { output ->
                    val buf = ByteArray(16 * 1024)
                    var read: Int
                    while (input.read(buf).also { read = it } != -1) {
                        output.write(buf, 0, read)
                    }
                    output.flush()
                }
            }
        }
        if (tmp.length() < 1024L) {
            tmp.delete()
            return false
        }
        return if (tmp.renameTo(target)) true else {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
            target.exists() && target.length() >= 1024L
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
