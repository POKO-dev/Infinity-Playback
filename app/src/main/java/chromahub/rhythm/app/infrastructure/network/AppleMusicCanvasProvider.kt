/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * Lookup normalization and persistent cache adapted from Mochy Music (GPL-3.0).
 */

package chromahub.rhythm.app.network

import android.content.Context
import android.util.Log
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.Base64
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

private object AppleCanvasLogger {
    private const val TAG = "AppleMusicCanvas"
    fun d(msg: String) {
        try {
            Log.d(TAG, msg)
        } catch (_: RuntimeException) {
            println("[$TAG] D: $msg")
        }
    }
    fun w(msg: String) {
        try {
            Log.w(TAG, msg)
        } catch (_: RuntimeException) {
            println("[$TAG] W: $msg")
        }
    }
    fun e(msg: String, t: Throwable) {
        try {
            Log.e(TAG, msg, t)
        } catch (_: RuntimeException) {
            System.err.println("[$TAG] E: $msg")
            t.printStackTrace()
        }
    }
}

object AppleMusicCanvasProvider {

    const val APPLE_ORIGIN = "https://music.apple.com"
    const val APPLE_REFERER = "https://music.apple.com/"
    const val APPLE_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    private val APPLE_MUSIC_TOKEN: String
        get() = chromahub.rhythm.app.BuildConfig.APPLE_MUSIC_FALLBACK_TOKEN

    private val tokenMutex = Mutex()
    @Volatile
    private var cachedToken: String? = null
    @Volatile
    private var tokenExpiryMs: Long = 0L

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    private data class CacheEntry(
        val value: CanvasArtwork?,
        val expiresAtMs: Long,
    )

    private const val HIT_TTL_MS = 1000L * 60 * 60 * 24 * 30 // 30 days
    private const val MISS_TTL_MS = 1000L * 60 * 60 * 24 * 3 // 3 days
    private const val DISK_CACHE_FILE = "canvas_lookup_cache.json"

    private val cache = ConcurrentHashMap<String, CacheEntry>()
    @Volatile
    private var diskCacheFile: File? = null
    @Volatile
    private var diskLoaded = false
    private val diskLock = Any()

    fun init(context: Context) {
        if (diskCacheFile != null && diskLoaded) return
        synchronized(diskLock) {
            if (diskCacheFile == null) {
                diskCacheFile = File(context.applicationContext.filesDir, DISK_CACHE_FILE)
            }
            if (!diskLoaded) {
                loadDiskCacheLocked()
                diskLoaded = true
            }
        }
    }

    private fun loadDiskCacheLocked() {
        val file = diskCacheFile ?: return
        if (!file.exists()) return
        runCatching {
            val now = System.currentTimeMillis()
            val root = JSONObject(file.readText(Charsets.UTF_8))
            val keys = root.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val obj = root.optJSONObject(k) ?: continue
                val exp = obj.optLong("exp", 0L)
                if (exp <= now) continue
                val animated = obj.optString("animated").takeIf { it.isNotBlank() }
                val videoUrl = obj.optString("videoUrl").takeIf { it.isNotBlank() }
                val artwork = if (animated != null || videoUrl != null) {
                    CanvasArtwork(
                        name = obj.optString("name").takeIf { it.isNotBlank() },
                        artist = obj.optString("artist").takeIf { it.isNotBlank() },
                        albumId = obj.optString("albumId").takeIf { it.isNotBlank() },
                        albumName = obj.optString("albumName").takeIf { it.isNotBlank() },
                        animated = animated,
                        videoUrl = videoUrl,
                    )
                } else {
                    null
                }
                cache[k] = CacheEntry(artwork, exp)
            }
        }.onFailure { e ->
            AppleCanvasLogger.w("Could not read canvas lookup cache: ${e.message}")
        }
    }

    private fun persistDiskCache() {
        val file = diskCacheFile ?: return
        synchronized(diskLock) {
            runCatching {
                val now = System.currentTimeMillis()
                val root = JSONObject()
                cache.entries.forEach { (k, entry) ->
                    if (entry.expiresAtMs <= now) return@forEach
                    val obj = JSONObject()
                    obj.put("exp", entry.expiresAtMs)
                    val art = entry.value
                    if (art != null) {
                        art.name?.let { obj.put("name", it) }
                        art.artist?.let { obj.put("artist", it) }
                        art.albumId?.let { obj.put("albumId", it) }
                        art.albumName?.let { obj.put("albumName", it) }
                        art.animated?.let { obj.put("animated", it) }
                        art.videoUrl?.let { obj.put("videoUrl", it) }
                    }
                    root.put(k, obj)
                }
                val tmp = File(file.parentFile, "${file.name}.tmp")
                tmp.writeText(root.toString(), Charsets.UTF_8)
                if (!tmp.renameTo(file)) {
                    tmp.copyTo(file, overwrite = true)
                    tmp.delete()
                }
            }.onFailure { e ->
                AppleCanvasLogger.w("Could not write canvas lookup cache: ${e.message}")
            }
        }
    }

    private fun putCache(key: String, value: CanvasArtwork?) {
        val ttl = if (value != null) HIT_TTL_MS else MISS_TTL_MS
        cache[key] = CacheEntry(value, System.currentTimeMillis() + ttl)
        persistDiskCache()
    }

    private fun getCached(key: String): Pair<Boolean, CanvasArtwork?> {
        val entry = cache[key] ?: return false to null
        if (entry.expiresAtMs <= System.currentTimeMillis()) {
            cache.remove(key)
            return false to null
        }
        return true to entry.value
    }

    fun normalizeCanvasSongTitle(raw: String): String {
        return raw
            .replace(Regex("\\s*[\\[(]\\s*(feat\\.?|ft\\.?|featuring|with)\\b[^\\])]*[\\])]", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s*\\b(feat\\.?|ft\\.?|featuring)\\b.*$", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s*[\\[(][^\\])]*(remaster|deluxe|expanded|bonus|explicit|clean|anniversary|edition|version|mono|stereo)[^\\])]*[\\])]", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s*-\\s*.*(remaster|deluxe|expanded|bonus|radio edit|single version|album version|anniversary).*$", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifBlank { raw.trim() }
    }

    fun normalizeCanvasAlbumTitle(raw: String): String {
        return raw
            .replace(Regex("\\s*[\\[(][^\\])]*(deluxe|expanded|remaster|bonus|explicit|clean|anniversary|edition|collector|standard|complete|special|reissue)[^\\])]*[\\])]", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s*-\\s*(ep|single|deluxe|expanded|remastered).*$", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifBlank { raw.trim() }
    }

    fun normalizeCanvasArtistName(raw: String): String {
        val primary = raw
            .split(Regex("(?:\\s*,\\s*|\\s*&\\s*|\\s*;\\s*|\\s+/\\s+|\\s+×\\s+|\\s+x\\s+|\\bfeat\\.?\\b|\\bft\\.?\\b|\\bfeaturing\\b|\\bwith\\b)", RegexOption.IGNORE_CASE))
            .firstOrNull { it.isNotBlank() }
            ?: raw
        return primary.replace(Regex("\\s+"), " ").trim().ifBlank { raw.trim() }
    }

    private suspend fun getOrFetchToken(forceRefresh: Boolean = false): String =
        tokenMutex.withLock {
            withContext(Dispatchers.IO) {
                val now = System.currentTimeMillis()
                if (!forceRefresh && cachedToken != null && now < tokenExpiryMs - 60_000) {
                    return@withContext cachedToken!!
                }

                AppleCanvasLogger.d("Fetching fresh Apple Music developer token (force=$forceRefresh)...")
                try {
                    val request = Request.Builder()
                        .url("https://music.apple.com/us/browse")
                        .header("User-Agent", APPLE_USER_AGENT)
                        .build()

                    client.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) {
                            AppleCanvasLogger.w("Failed to get Apple Music browse page: ${response.code}")
                            return@use null
                        }
                        val html = response.body.string()

                        val scriptRegex = Pattern.compile("/assets/index(?:-legacy)?[~-][a-zA-Z0-9_-]+\\.js")
                        val matcher = scriptRegex.matcher(html)
                        val scripts = mutableListOf<String>()
                        while (matcher.find()) {
                            val script = matcher.group()
                            if (!scripts.contains(script)) scripts.add(script)
                        }

                        var fetchedToken: String? = null
                        for (scriptPath in scripts) {
                            val scriptUrl = "https://music.apple.com$scriptPath"
                            val scriptReq = Request.Builder()
                                .url(scriptUrl)
                                .header("User-Agent", APPLE_USER_AGENT)
                                .build()

                            client.newCall(scriptReq).execute().use { scriptRes ->
                                if (!scriptRes.isSuccessful) return@use
                                val scriptText = scriptRes.body.string()
                                val tokenRegex = Pattern.compile("ey[a-zA-Z0-9_-]+\\.ey[a-zA-Z0-9_-]+\\.[a-zA-Z0-9_-]+")
                                val tokenMatcher = tokenRegex.matcher(scriptText)

                                while (tokenMatcher.find()) {
                                    val token = tokenMatcher.group()
                                    try {
                                        val parts = token.split(".")
                                        if (parts.size >= 2) {
                                            val decoded = String(Base64.getUrlDecoder().decode(parts[1]), Charsets.UTF_8)
                                            if (decoded.contains("iss") && decoded.contains("exp")) {
                                                val expIndex = decoded.indexOf("\"exp\":")
                                                if (expIndex != -1) {
                                                    val endIdx = decoded.indexOf("}", expIndex)
                                                    val segment = if (endIdx != -1) decoded.substring(expIndex + 6, endIdx) else decoded.substring(expIndex + 6)
                                                    val expSeconds = segment.takeWhile { it.isDigit() }.toLongOrNull() ?: 0L
                                                    if (expSeconds * 1000 > now) {
                                                        fetchedToken = token
                                                        tokenExpiryMs = expSeconds * 1000
                                                        AppleCanvasLogger.d("Verified fresh token expiring ${Date(tokenExpiryMs)}")
                                                        break
                                                    }
                                                }
                                            }
                                        }
                                    } catch (_: Exception) {
                                    }
                                }
                            }
                            if (fetchedToken != null) break
                        }

                        if (fetchedToken != null) {
                            cachedToken = fetchedToken
                            fetchedToken
                        } else {
                            AppleCanvasLogger.w("No valid token found in scripts; using fallback token.")
                            APPLE_MUSIC_TOKEN
                        }
                    } ?: APPLE_MUSIC_TOKEN
                } catch (e: Exception) {
                    AppleCanvasLogger.e("Dynamic token fetch failed; using fallback token.", e)
                    APPLE_MUSIC_TOKEN
                }
            }
        }

    suspend fun getBySongArtist(
        song: String,
        artist: String,
        album: String? = null,
        storefront: String = "us",
    ): CanvasArtwork? = withContext(Dispatchers.IO) {
        val cleanSong = normalizeCanvasSongTitle(song)
        val cleanArtist = normalizeCanvasArtistName(artist)
        val cleanAlbum = album?.let { normalizeCanvasAlbumTitle(it) }?.takeIf { it.isNotBlank() }

        val key = cacheKey("song", cleanSong, cleanArtist, cleanAlbum ?: "", storefront)
        val (hit, cached) = getCached(key)
        if (hit) return@withContext cached

        val result = searchAndFetchMotion(cleanSong, cleanArtist, cleanAlbum, storefront, "songs")
        if (result != null) {
            putCache(key, result)
            return@withContext result
        }

        if (!cleanAlbum.isNullOrBlank()) {
            val albumResult = getByAlbumArtist(cleanAlbum, cleanArtist, storefront)
            if (albumResult != null) {
                val songResult = albumResult.copy(name = song)
                putCache(key, songResult)
                return@withContext songResult
            }
        }

        putCache(key, null)
        return@withContext null
    }

    suspend fun getByAlbumArtist(
        album: String,
        artist: String,
        storefront: String = "us",
    ): CanvasArtwork? = withContext(Dispatchers.IO) {
        val cleanAlbum = normalizeCanvasAlbumTitle(album)
        val cleanArtist = normalizeCanvasArtistName(artist)

        val key = cacheKey("album", cleanAlbum, cleanArtist, storefront)
        val (hit, cached) = getCached(key)
        if (hit) return@withContext cached

        val result = searchAndFetchMotion(term = cleanAlbum, artist = cleanArtist, album = null, storefront = storefront, type = "albums")
        putCache(key, result)
        return@withContext result
    }

    suspend fun getAlbumDescription(
        album: String,
        artist: String,
        storefront: String = "us",
    ): String? = withContext(Dispatchers.IO) {
        try {
            val cleanAlbum = normalizeCanvasAlbumTitle(album)
            val cleanArtist = normalizeCanvasArtistName(artist)
            val query = if (cleanAlbum.contains(cleanArtist, ignoreCase = true)) cleanAlbum else "$cleanArtist $cleanAlbum"
            val urlBuilder = "https://amp-api.music.apple.com/v1/catalog/$storefront/search".toHttpUrl().newBuilder()
                .addQueryParameter("term", query)
                .addQueryParameter("types", "albums")
                .addQueryParameter("limit", "5")
                .addQueryParameter("extend", "editorialNotes")
            val bodyStr = executeAppleGetWithRetry(urlBuilder.build().toString()) ?: return@withContext null
            val root = JsonParser.parseString(bodyStr).asJsonObject
            val dataArray = root.getAsJsonObject("results")
                ?.getAsJsonObject("albums")
                ?.getAsJsonArray("data") ?: return@withContext null

            for (itemElement in dataArray) {
                val attributes = itemElement.asJsonObject.getAsJsonObject("attributes") ?: continue
                val resultArtistName = attributes.get("artistName")?.asString ?: ""
                val resultName = attributes.get("name")?.asString ?: ""

                if (artistMatches(cleanArtist, resultArtistName) &&
                    (resultName.equals(cleanAlbum, ignoreCase = true) ||
                        resultName.contains(cleanAlbum, ignoreCase = true) ||
                        cleanAlbum.contains(resultName, ignoreCase = true))
                ) {
                    val editorialNotes = attributes.getAsJsonObject("editorialNotes") ?: continue
                    val description = editorialNotes.get("standard")?.asString
                        ?: editorialNotes.get("short")?.asString
                    if (!description.isNullOrBlank()) {
                        return@withContext description.replace(Regex("<[^>]*>"), "").trim()
                    }
                }
            }
            null
        } catch (e: Exception) {
            AppleCanvasLogger.e("Error fetching album description", e)
            null
        }
    }

    private suspend fun executeAppleGetWithRetry(url: String): String? = withContext(Dispatchers.IO) {
        for (attempt in 0..1) {
            val token = getOrFetchToken(forceRefresh = attempt == 1)
            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $token")
                .header("Origin", APPLE_ORIGIN)
                .header("Referer", APPLE_REFERER)
                .header("User-Agent", APPLE_USER_AGENT)
                .build()
            client.newCall(request).execute().use { response ->
                if (response.code == 401 && attempt == 0) {
                    AppleCanvasLogger.w("Apple Music API returned 401; forcing token refresh and retrying once.")
                    return@use
                }
                if (response.code != 200) {
                    AppleCanvasLogger.w("Apple Music API status ${response.code} for $url")
                    return@withContext null
                }
                return@withContext response.body.string()
            }
        }
        null
    }

    private suspend fun searchAndFetchMotion(
        term: String,
        artist: String,
        album: String?,
        storefront: String,
        type: String,
    ): CanvasArtwork? = withContext(Dispatchers.IO) {
        try {
            var query = if (term.contains(artist, ignoreCase = true)) term else "$artist $term"
            if (!album.isNullOrBlank() && !query.contains(album, ignoreCase = true)) {
                query = "$query $album"
            }

            val urlBuilder = "https://amp-api.music.apple.com/v1/catalog/$storefront/search".toHttpUrl().newBuilder()
                .addQueryParameter("term", query)
                .addQueryParameter("types", type)
                .addQueryParameter("limit", "10")
                .addQueryParameter("extend", "editorialVideo")
                .addQueryParameter("include", "albums")

            val bodyStr = executeAppleGetWithRetry(urlBuilder.build().toString()) ?: return@withContext null
            val root = JsonParser.parseString(bodyStr).asJsonObject
            val dataArray = root.getAsJsonObject("results")
                ?.getAsJsonObject(type)
                ?.getAsJsonArray("data") ?: return@withContext null

            val scoredResults = mutableListOf<Pair<Int, JsonObject>>()

            for (itemElement in dataArray) {
                val obj = itemElement.asJsonObject
                val attributes = obj.getAsJsonObject("attributes") ?: continue
                val resultArtistName = attributes.get("artistName")?.asString ?: ""
                val resultName = attributes.get("name")?.asString ?: ""
                val resultCollectionName = attributes.get("albumName")?.asString
                    ?: attributes.get("collectionName")?.asString
                    ?: ""

                val nameLower = resultName.lowercase(Locale.ROOT)
                val collectionLower = resultCollectionName.lowercase(Locale.ROOT)
                val isBlacklisted = nameLower.contains("playlist") || nameLower.contains("set list") ||
                    collectionLower.contains("playlist") || collectionLower.contains("set list") ||
                    nameLower.contains("essentials") || collectionLower.contains("essentials") ||
                    collectionLower.contains("dj mix") || collectionLower.contains("apple music") ||
                    collectionLower.contains("today's hits")
                if (isBlacklisted) continue

                if (!artistMatches(artist, resultArtistName)) continue

                var score = 10
                val normResultName = if (type == "albums") normalizeCanvasAlbumTitle(resultName) else normalizeCanvasSongTitle(resultName)
                val nameMatch = normResultName.equals(term, ignoreCase = true) || resultName.equals(term, ignoreCase = true)
                val nameFuzzy = normResultName.contains(term, ignoreCase = true) || term.contains(normResultName, ignoreCase = true)
                score += when {
                    nameMatch -> 18
                    nameFuzzy -> 9
                    else -> -10
                }

                if (!album.isNullOrBlank() && resultCollectionName.isNotEmpty()) {
                    val normResultAlbum = normalizeCanvasAlbumTitle(resultCollectionName)
                    val albumMatch = normResultAlbum.equals(album, ignoreCase = true) || resultCollectionName.equals(album, ignoreCase = true)
                    val albumFuzzy = normResultAlbum.contains(album, ignoreCase = true) || album.contains(normResultAlbum, ignoreCase = true)
                    if (albumMatch) score += 20 else if (albumFuzzy) score += 10
                }

                if (attributes.getAsJsonObject("editorialVideo") != null) score += 6
                scoredResults.add(score to obj)
            }

            scoredResults.sortByDescending { it.first }

            for ((score, obj) in scoredResults) {
                if (score < 12) continue
                val attributes = obj.getAsJsonObject("attributes") ?: continue
                val resultName = attributes.get("name")?.asString ?: ""
                val resultArtistName = attributes.get("artistName")?.asString ?: ""

                var targetAlbumId: String? = null
                val objType = obj.get("type")?.asString
                if (objType == "songs") {
                    targetAlbumId = obj.getAsJsonObject("relationships")
                        ?.getAsJsonObject("albums")
                        ?.getAsJsonArray("data")
                        ?.takeIf { it.size() > 0 }
                        ?.get(0)?.asJsonObject?.get("id")?.asString
                        ?: attributes.get("collectionId")?.asString
                        ?: attributes.get("url")?.asString?.let { url ->
                            url.substringAfter("/album/", "").substringBefore("?").substringAfterLast("/", "")
                                .takeIf { id -> id.isNotEmpty() && id.all { it.isDigit() } }
                        }
                } else if (objType == "albums") {
                    targetAlbumId = obj.get("id")?.asString
                }

                if (targetAlbumId == null || targetAlbumId.startsWith("pl.")) continue

                val ev = attributes.getAsJsonObject("editorialVideo")
                if (ev != null) {
                    val hlsUrl = extractEditorialVideoUrl(ev)
                    if (!hlsUrl.isNullOrBlank()) {
                        val collName = attributes.get("albumName")?.asString
                            ?: attributes.get("collectionName")?.asString
                        return@withContext CanvasArtwork(
                            name = resultName,
                            artist = resultArtistName,
                            albumId = targetAlbumId,
                            albumName = if (objType == "songs") collName else resultName,
                            animated = hlsUrl,
                        )
                    }
                }

                val fetched = fetchMotionArtwork(
                    albumId = targetAlbumId,
                    storefront = storefront,
                    fallbackArtist = resultArtistName,
                    titleOverride = if (objType == "songs") resultName else null,
                    artistOverride = if (objType == "songs") resultArtistName else null,
                )
                if (fetched != null) return@withContext fetched
            }
            null
        } catch (e: Exception) {
            AppleCanvasLogger.e("Error searching and fetching motion", e)
            null
        }
    }

    private suspend fun fetchMotionArtwork(
        albumId: String,
        storefront: String,
        fallbackArtist: String?,
        titleOverride: String? = null,
        artistOverride: String? = null,
    ): CanvasArtwork? = withContext(Dispatchers.IO) {
        if (albumId.startsWith("pl.")) return@withContext null
        try {
            val url = "https://amp-api.music.apple.com/v1/catalog/$storefront/albums/$albumId?extend=editorialVideo&include=tracks"
            val bodyStr = executeAppleGetWithRetry(url) ?: return@withContext null
            val root = JsonParser.parseString(bodyStr).asJsonObject
            val dataArray = root.getAsJsonArray("data") ?: return@withContext null
            if (dataArray.size() == 0) return@withContext null

            val attributes = dataArray.get(0).asJsonObject.getAsJsonObject("attributes") ?: return@withContext null
            val albumName = attributes.get("name")?.asString ?: ""
            val artistName = attributes.get("artistName")?.asString ?: fallbackArtist
            val nameLower = albumName.lowercase(Locale.ROOT)
            if (nameLower.contains("playlist") || nameLower.contains("essentials") ||
                nameLower.contains("dj mix") || nameLower.contains("apple music")
            ) {
                return@withContext null
            }

            val ev = attributes.getAsJsonObject("editorialVideo") ?: return@withContext null
            val videoUrl = extractEditorialVideoUrl(ev) ?: return@withContext null
            CanvasArtwork(
                name = titleOverride ?: albumName,
                artist = artistOverride ?: artistName,
                albumId = albumId,
                albumName = albumName,
                animated = videoUrl,
            )
        } catch (e: Exception) {
            AppleCanvasLogger.e("Error in fetchMotionArtwork for $albumId", e)
            null
        }
    }

    /**
     * Prefers tall 3:4 portrait loops for edge-to-edge Now Playing immersion,
     * falling back cleanly to square 1:1 loops.
     */
    private fun extractEditorialVideoUrl(ev: JsonObject): String? {
        val candidates = listOf(
            "motionDetailTall",
            "motionTallVideo3x4",
            "motionDetailSquare",
            "motionSquareVideo1x1",
            "motionDetailRaw",
            "motionDetailStatic",
        )
        for (key in candidates) {
            val asset = ev.getAsJsonObject(key) ?: continue
            val video = asset.get("video")?.asString
                ?: asset.get("videoUrl")?.asString
                ?: asset.get("hlsUrl")?.asString
                ?: asset.get("url")?.asString
            if (!video.isNullOrBlank()) return video
        }
        return null
    }

    private fun cacheKey(prefix: String, vararg parts: String): String =
        "$prefix|" + parts.joinToString("|") { it.trim().lowercase(Locale.ROOT) }

    private fun artistMatches(requested: String, returned: String): Boolean {
        val delimiters = "(?:\\s*,\\s*|\\s*&\\s*|\\s*;\\s*|\\s+×\\s+|\\s+x\\s+|\\bfeat\\.?\\b|\\bft\\.?\\b|\\bfeaturing\\b|\\bwith\\b)"
        val requestedList = requested.split(Regex(delimiters, RegexOption.IGNORE_CASE))
            .map { it.replace(Regex("\\s+"), " ").trim().lowercase(Locale.ROOT) }
            .filter { it.isNotBlank() }
        val returnedList = returned.split(Regex(delimiters, RegexOption.IGNORE_CASE))
            .map { it.replace(Regex("\\s+"), " ").trim().lowercase(Locale.ROOT) }
            .filter { it.isNotBlank() }

        if (requestedList.isEmpty() || returnedList.isEmpty()) return false
        return requestedList.any { req ->
            returnedList.any { res -> res == req || res.contains(req) || req.contains(res) }
        }
    }
}
