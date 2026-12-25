/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * Disk SimpleCache video loop architecture adapted from Mochy Music (GPL-3.0).
 */

package chromahub.rhythm.app.shared.presentation.components.player

import android.content.Context
import android.view.TextureView
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import androidx.annotation.OptIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.isEmpty
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.ui.AspectRatioFrameLayout
import chromahub.rhythm.app.network.AppleMusicCanvasProvider
import java.io.File
import java.util.Locale

@OptIn(UnstableApi::class)
private object CanvasVideoCache {
    private const val MAX_CACHE_BYTES = 300L * 1024L * 1024L // 300 MB
    private const val CACHE_DIR_NAME = "canvas_video_cache"

    @Volatile
    private var cache: SimpleCache? = null

    fun get(context: Context): SimpleCache? {
        cache?.let { return it }
        return synchronized(this) {
            cache ?: runCatching {
                val appContext = context.applicationContext
                val dir = File(appContext.cacheDir, CACHE_DIR_NAME).apply { mkdirs() }
                SimpleCache(
                    dir,
                    LeastRecentlyUsedCacheEvictor(MAX_CACHE_BYTES),
                    StandaloneDatabaseProvider(appContext),
                )
            }.getOrNull()?.also { cache = it }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun CanvasArtworkPlayer(
    primaryUrl: String?,
    fallbackUrl: String?,
    modifier: Modifier = Modifier,
    isPlaying: Boolean = true,
    alwaysPlay: Boolean = false,
    onAspectRatioResolved: ((Float) -> Unit)? = null,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val primary = primaryUrl?.takeIf { it.isNotBlank() }
    val fallback = fallbackUrl?.takeIf { it.isNotBlank() }
    val initial = primary ?: fallback ?: return

    var currentUrl by remember(initial) { mutableStateOf(initial) }
    var isVideoReady by remember(initial) { mutableStateOf(false) }
    var videoAspectRatio by remember(initial) { mutableFloatStateOf(0f) }
    var isAppForeground by remember { mutableStateOf(true) }

    val effectivePlaying = (alwaysPlay || isPlaying) && isAppForeground
    val currentIsPlaying by rememberUpdatedState(effectivePlaying)

    val mediaSourceFactory = remember(context.applicationContext) {
        val appContext = context.applicationContext
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent(AppleMusicCanvasProvider.APPLE_USER_AGENT)
            .setConnectTimeoutMs(12_000)
            .setReadTimeoutMs(20_000)
            .setAllowCrossProtocolRedirects(true)
            .setDefaultRequestProperties(
                mapOf(
                    "Origin" to AppleMusicCanvasProvider.APPLE_ORIGIN,
                    "Referer" to AppleMusicCanvasProvider.APPLE_REFERER,
                )
            )
        val upstreamFactory = DefaultDataSource.Factory(appContext, httpFactory)
        val simpleCache = CanvasVideoCache.get(appContext)
        val cachingFactory = if (simpleCache != null) {
            CacheDataSource.Factory()
                .setCache(simpleCache)
                .setUpstreamDataSourceFactory(upstreamFactory)
                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        } else {
            upstreamFactory
        }
        DefaultMediaSourceFactory(cachingFactory)
    }

    val localMediaSourceFactory = remember(context.applicationContext) {
        DefaultMediaSourceFactory(DefaultDataSource.Factory(context.applicationContext))
    }

    val exoPlayer = remember(initial) {
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(2_000, 6_000, 500, 1_000)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val renderersFactory = DefaultRenderersFactory(context.applicationContext).apply {
            setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF)
            setEnableDecoderFallback(true)
        }

        val trackSelector = DefaultTrackSelector(context.applicationContext).apply {
            parameters = buildUponParameters()
                .setForceHighestSupportedBitrate(true)
                .setMaxVideoSize(Int.MAX_VALUE, Int.MAX_VALUE)
                .setPreferredVideoMimeType(MimeTypes.VIDEO_H264)
                .build()
        }

        ExoPlayer.Builder(context.applicationContext, renderersFactory)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .build()
            .apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                        .build(),
                    false,
                )
                volume = 0f
                repeatMode = Player.REPEAT_MODE_ONE
                playWhenReady = effectivePlaying
            }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isAppForeground = true
                Lifecycle.Event.ON_PAUSE -> isAppForeground = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(effectivePlaying) {
        exoPlayer.playWhenReady = effectivePlaying
    }

    DisposableEffect(exoPlayer, primary, fallback) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                val next = if (currentUrl == primary) fallback else null
                if (!next.isNullOrBlank()) {
                    currentUrl = next
                    isVideoReady = false
                }
            }

            override fun onRenderedFirstFrame() {
                isVideoReady = true
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    val ratio = (videoSize.width.toFloat() * videoSize.pixelWidthHeightRatio) / videoSize.height
                    videoAspectRatio = ratio
                    onAspectRatioResolved?.invoke(ratio)
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose { exoPlayer.removeListener(listener) }
    }

    LaunchedEffect(currentUrl) {
        val normalized = currentUrl.trim()
        val isLocal = normalized.startsWith("file://", ignoreCase = true) ||
            normalized.startsWith("content://", ignoreCase = true)
        val isM3u8 = normalized.contains(".m3u8", ignoreCase = true) ||
            normalized.lowercase(Locale.ROOT).substringBefore("?").endsWith(".m3u8")
        val mimeType = when {
            isLocal || normalized.lowercase(Locale.ROOT).substringBefore("?").endsWith(".mp4") -> MimeTypes.VIDEO_MP4
            isM3u8 -> MimeTypes.APPLICATION_M3U8
            else -> MimeTypes.APPLICATION_M3U8
        }

        val mediaItem = MediaItem.Builder()
            .setUri(normalized)
            .setMimeType(mimeType)
            .build()

        val source = if (isLocal) {
            localMediaSourceFactory.createMediaSource(mediaItem)
        } else {
            mediaSourceFactory.createMediaSource(mediaItem)
        }

        isVideoReady = false
        videoAspectRatio = 0f
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        exoPlayer.setMediaSource(source)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = currentIsPlaying
    }

    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
    }

    val alpha by animateFloatAsState(
        targetValue = if (isVideoReady) 1f else 0f,
        animationSpec = tween(durationMillis = 480),
        label = "canvasAlpha",
    )

    AndroidView(
        factory = { ctx ->
            AspectRatioFrameLayout(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                if (isEmpty()) {
                    val textureView = TextureView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)
                    }
                    addView(textureView)
                    exoPlayer.setVideoTextureView(textureView)
                }
            }
        },
        update = { view ->
            if (videoAspectRatio > 0f) {
                view.setAspectRatio(videoAspectRatio)
            }
        },
        modifier = modifier.alpha(alpha),
    )
}
