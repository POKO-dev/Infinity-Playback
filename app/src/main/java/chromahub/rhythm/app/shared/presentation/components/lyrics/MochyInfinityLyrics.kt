/*
 * SPDX-FileCopyrightText: 2025-2026 realidkroo (Mochy Music)
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * Adapted from Mochy Music's lyrics rendering system (`LyricsGlowLine`,
 * `LyricsInterludeDots`, `LyricsSoftLight`, `MiniLyricsTicker`) for
 * Oxytocin's live Ambient Blur player.
 */

package chromahub.rhythm.app.shared.presentation.components.lyrics

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import chromahub.rhythm.app.shared.data.model.LyricsData
import chromahub.rhythm.app.shared.presentation.components.common.InfinitySpinner
import chromahub.rhythm.app.shared.presentation.infinity.InfinityHapticKind
import chromahub.rhythm.app.shared.presentation.infinity.InfinityMotion
import chromahub.rhythm.app.shared.presentation.infinity.InfinityPillButton
import chromahub.rhythm.app.shared.presentation.infinity.LocalOxytocinHdrConfig
import chromahub.rhythm.app.shared.presentation.infinity.performInfinityHaptic
import chromahub.rhythm.app.shared.presentation.infinity.toOxytocinHdrColor
import chromahub.rhythm.app.util.EnhancedLyricLine
import chromahub.rhythm.app.util.EnhancedWord
import chromahub.rhythm.app.util.LyricLine
import chromahub.rhythm.app.util.LyricsParser
import chromahub.rhythm.app.util.RhythmLyricsParser
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val BLUR_QUANT_STEP_PX = 0.5f
private const val MAX_BLUR_PX = 18f
private val BlurEffectCache: Array<RenderEffect?> =
    arrayOfNulls((MAX_BLUR_PX / BLUR_QUANT_STEP_PX).toInt() + 2)

private const val MIN_INTERLUDE_GAP_MS = 4_000L
private const val LONG_UNBOUNDED_GAP_MS = 9_000L

private enum class MochyLineState { ACTIVE, UPCOMING, PAST, DEFAULT }

private sealed class MochyLyricEntry {
    abstract val timestampMs: Long
    abstract val endTimeMs: Long?
    abstract val key: String

    data class WordLine(
        val enhanced: EnhancedLyricLine,
        val plainText: String,
        val backgroundLines: List<Pair<EnhancedLyricLine, String>> = emptyList(),
        override val key: String,
    ) : MochyLyricEntry() {
        override val timestampMs: Long get() = enhanced.lineTimestamp
        override val endTimeMs: Long
            get() = maxOf(
                enhanced.lineEndtime,
                backgroundLines.maxOfOrNull { it.first.lineEndtime } ?: 0L,
            )
    }

    data class SyncedLine(
        val line: LyricLine,
        override val key: String,
    ) : MochyLyricEntry() {
        override val timestampMs: Long get() = line.timestamp
        override val endTimeMs: Long? get() = line.endTime
    }

    data class PlainLine(
        val text: String,
        val index: Int,
        override val key: String,
    ) : MochyLyricEntry() {
        override val timestampMs: Long get() = -1L
        override val endTimeMs: Long? get() = null
    }

    data class Interlude(
        val startMs: Long,
        val endMs: Long,
        override val key: String,
    ) : MochyLyricEntry() {
        override val timestampMs: Long get() = startMs
        override val endTimeMs: Long get() = endMs
    }
}

private fun cachedDecalBlur(radiusPx: Float): RenderEffect? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || radiusPx <= 0.1f) return null
    val step = (radiusPx / BLUR_QUANT_STEP_PX).roundToInt().coerceIn(1, BlurEffectCache.lastIndex)
    BlurEffectCache[step]?.let { return it }
    val quantized = step * BLUR_QUANT_STEP_PX
    return AndroidRenderEffect
        .createBlurEffect(quantized, quantized, Shader.TileMode.DECAL)
        .asComposeRenderEffect()
        .also { BlurEffectCache[step] = it }
}

internal fun oxytocinNeedsSpaceAfter(wordText: String, nextText: String, isPart: Boolean): Boolean {
    if (isPart) return false
    if (wordText.endsWith(' ') || nextText.startsWith(' ')) return false
    val firstNext = nextText.firstOrNull() ?: return false
    if (firstNext in ",.!?;:)]}…") return false
    if (firstNext == '\'' || firstNext == '’') {
        val tail = nextText.lowercase()
        if (tail.startsWith("'t") || tail.startsWith("’t") ||
            tail.startsWith("'s") || tail.startsWith("’s") ||
            tail.startsWith("'m") || tail.startsWith("’m") ||
            tail.startsWith("'re") || tail.startsWith("’re") ||
            tail.startsWith("'ve") || tail.startsWith("’ve") ||
            tail.startsWith("'ll") || tail.startsWith("’ll") ||
            tail.startsWith("'d") || tail.startsWith("’d") ||
            tail.startsWith("'n") || tail.startsWith("’n") ||
            nextText.length == 1
        ) return false
    }
    if (firstNext == '"' && nextText.length == 1) return false
    val lowerWord = wordText.lowercase()
    val lowerNext = nextText.lowercase()
    if (lowerWord.endsWith("n") && (lowerNext == "'t" || lowerNext == "’t")) return false
    return true
}

private fun needsSpaceAfter(word: EnhancedWord, nextWord: EnhancedWord?): Boolean {
    if (nextWord == null) return false
    return oxytocinNeedsSpaceAfter(word.text, nextWord.text, word.isPart)
}

private fun formatEnhancedPlainText(line: EnhancedLyricLine): String = buildString {
    line.words.forEachIndexed { wIdx, w ->
        append(w.text)
        if (needsSpaceAfter(w, line.words.getOrNull(wIdx + 1))) {
            append(' ')
        }
    }
}.trim()

/**
 * Normalizes enhanced word timestamps monotonically within a line so words always
 * illuminate strictly left-to-right even when upstream LRC files contain out-of-order,
 * missing, or slightly drifted word start times — and caps spans across long breaks.
 */
private fun normalizeWordTimings(
    line: EnhancedLyricLine,
    nextLineStart: Long?,
): EnhancedLyricLine {
    if (line.words.isEmpty()) return line
    val lineStart = line.lineTimestamp.coerceAtLeast(0L)
    val maxNaturalSpan = (line.words.size * 620L).coerceIn(2_000L, 8_500L)
    val fallbackEnd = lineStart + (line.words.size * 380L).coerceAtLeast(1_600L)
    val lineEnd = when {
        line.lineEndtime > lineStart && line.lineEndtime - lineStart <= maxNaturalSpan + 3_000L -> line.lineEndtime
        nextLineStart != null && nextLineStart > lineStart -> minOf(nextLineStart, lineStart + maxNaturalSpan)
        line.lineEndtime > lineStart -> lineStart + maxNaturalSpan
        else -> fallbackEnd
    }
    val count = line.words.size
    val starts = LongArray(count) { -1L }
    var lastValid = -1L
    for (i in 0 until count) {
        val rawTs = line.words[i].timestamp
        val earlyTolerance = if (i == 0) 350L else 150L
        if (rawTs >= lineStart - earlyTolerance && rawTs <= lineEnd + 500L && (lastValid < 0L || rawTs >= lastValid)) {
            val clamped = rawTs.coerceAtLeast(lineStart)
            starts[i] = clamped
            lastValid = clamped
        }
    }
    var i = 0
    while (i < count) {
        if (starts[i] < 0L) {
            val runStart = i
            while (i < count && starts[i] < 0L) i++
            val runEnd = i // exclusive
            val prevAnchor = if (runStart > 0) starts[runStart - 1] else lineStart
            val nextAnchor = if (runEnd < count) starts[runEnd] else lineEnd
            val span = (nextAnchor - prevAnchor).coerceAtLeast((runEnd - runStart + 1) * 90L)
            val steps = (runEnd - runStart + 1).toFloat()
            for (k in runStart until runEnd) {
                val frac = (k - runStart + 1) / steps
                val interp = prevAnchor + (span * frac).toLong()
                starts[k] = if (k > 0) interp.coerceAtLeast(starts[k - 1]) else interp.coerceAtLeast(lineStart)
            }
        } else {
            if (i > 0 && starts[i] < starts[i - 1]) {
                starts[i] = starts[i - 1]
            }
            i++
        }
    }
    val normalizedWords = line.words.mapIndexed { idx, word ->
        val ts = starts[idx]
        val nextTs = if (idx + 1 < count) starts[idx + 1] else lineEnd
        val rawEnd = word.endtime
        val end = if (rawEnd > ts && rawEnd <= nextTs + 250L) {
            rawEnd
        } else {
            nextTs.coerceAtLeast(ts + 110L)
        }
        word.copy(timestamp = ts, endtime = end)
    }
    return line.copy(lineTimestamp = lineStart, lineEndtime = lineEnd, words = normalizedWords)
}

private fun smoothstep(edge: Float): Float {
    val t = edge.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * Full-stage Mochy-inspired lyrics panel with:
 * - Bold 30sp editorial typography, 1.06x active zoom, and subtle 3dp rise-into-place
 * - Word-by-word karaoke glow & luminance sweep when Enhanced LRC word timing is present
 * - Quantized TileMode.DECAL progressive distance blur (instant sharpen on user scroll)
 * - Pulsing 3-dot instrumental interlude breaks for gaps >= 3.5 seconds
 * - Tap-any-line seek with tactile haptic feedback
 */
@Composable
fun MochyInfinityLyricsView(
    lyrics: LyricsData?,
    isLoadingLyrics: Boolean,
    isPlaying: Boolean,
    positionProvider: () -> Long,
    onLyricsSeek: ((Long) -> Unit)?,
    onRetryLyrics: () -> Unit,
    onShowLyricsEditor: () -> Unit,
    showTranslation: Boolean = true,
    showRomanization: Boolean = true,
    textAlignment: TextAlign = TextAlign.Start,
    textSizeMultiplier: Float = 1f,
    edgeFadeColor: Color = Color.Transparent,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val listState = rememberLazyListState()
    val hdr = LocalOxytocinHdrConfig.current
    val activeLyricColor = if (hdr.uiHdrActive && hdr.hdrLyricsAndBadges) {
        Color.White.toOxytocinHdrColor(gain = 1.15f + 0.45f * hdr.glowIntensity, config = hdr)
    } else Color.White

    // Parse word-by-word, line-synced, or plain lyrics off the main thread
    val parsedState by produceState(
        initialValue = emptyList<MochyLyricEntry>() to false,
        lyrics?.wordByWordLyrics,
        lyrics?.syncedLyrics,
        lyrics?.plainLyrics,
    ) {
        value = withContext(Dispatchers.Default) {
            val rawWord = lyrics?.wordByWordLyrics?.takeIf { it.isNotBlank() }
            val rawSynced = lyrics?.syncedLyrics?.takeIf { it.isNotBlank() }
            val rawPlain = lyrics?.plainLyrics?.takeIf { it.isNotBlank() }

            val jsonWordLines = if (rawWord != null && rawWord.trimStart().startsWith("[")) {
                runCatching {
                    RhythmLyricsParser.parseWordByWordLyrics(rawWord).map { wLine ->
                        EnhancedLyricLine(
                            words = wLine.words.map { w ->
                                EnhancedWord(
                                    text = w.text,
                                    timestamp = w.timestamp,
                                    endtime = w.endtime,
                                    isPart = w.isPart,
                                )
                            },
                            lineTimestamp = wLine.lineTimestamp,
                            lineEndtime = wLine.lineEndtime,
                            translation = wLine.translation,
                            romanization = wLine.romanization,
                            voiceTag = wLine.voiceTag,
                            background = wLine.background,
                        )
                    }
                }.getOrDefault(emptyList())
            } else emptyList()

            val wordSource = when {
                jsonWordLines.isEmpty() && rawWord != null && LyricsParser.hasWordTimestamps(rawWord) -> rawWord
                jsonWordLines.isEmpty() && rawSynced != null && LyricsParser.hasWordTimestamps(rawSynced) -> rawSynced
                else -> null
            }

            if (jsonWordLines.isNotEmpty() || wordSource != null) {
                val enhancedLines = jsonWordLines.ifEmpty {
                    runCatching {
                        val parsed = LyricsParser.parseEnhancedLRC(wordSource!!)
                        parsed.ifEmpty { LyricsParser.parseSyllableLRC(wordSource) }
                    }.getOrDefault(emptyList())
                }
                if (enhancedLines.isNotEmpty()) {
                    val sortedEnhanced = enhancedLines.sortedBy { it.lineTimestamp }
                    val entries = buildList<MochyLyricEntry> {
                        val firstStart = sortedEnhanced.first().lineTimestamp
                        if (firstStart >= MIN_INTERLUDE_GAP_MS) {
                            add(MochyLyricEntry.Interlude(0L, firstStart, "gap_intro"))
                        }
                        sortedEnhanced.forEachIndexed { idx, rawLine ->
                            val nextStart = sortedEnhanced.getOrNull(idx + 1)?.lineTimestamp
                            val line = normalizeWordTimings(rawLine, nextStart)
                            val plain = formatEnhancedPlainText(line)
                            if (plain.isEmpty()) return@forEachIndexed
                            if (line.background && isNotEmpty() && last() is MochyLyricEntry.WordLine) {
                                val prev = removeAt(lastIndex) as MochyLyricEntry.WordLine
                                val updatedBg = prev.backgroundLines + (line to plain)
                                add(prev.copy(backgroundLines = updatedBg))
                            } else {
                                add(MochyLyricEntry.WordLine(line, plain, emptyList(), "w_${idx}_${line.lineTimestamp}"))
                            }
                            val nextMain = sortedEnhanced.drop(idx + 1).firstOrNull { !it.background }
                            val curEntryEnd = (lastOrNull() as? MochyLyricEntry.WordLine)?.endTimeMs
                                ?: line.lineEndtime.takeIf { it > line.lineTimestamp }
                            if (!line.background && nextMain != null && curEntryEnd != null && nextMain.lineTimestamp - curEntryEnd >= MIN_INTERLUDE_GAP_MS) {
                                add(MochyLyricEntry.Interlude(curEntryEnd, nextMain.lineTimestamp, "gap_${idx}_$curEntryEnd"))
                            }
                        }
                    }
                    return@withContext entries to true
                }
            }

            if (rawSynced != null) {
                val lines = runCatching { LyricsParser.parseLyrics(rawSynced) }.getOrDefault(emptyList())
                    .sortedBy { it.timestamp }
                if (lines.isNotEmpty()) {
                    val entries = buildList<MochyLyricEntry> {
                        val firstStart = lines.first().timestamp
                        if (firstStart >= MIN_INTERLUDE_GAP_MS) {
                            add(MochyLyricEntry.Interlude(0L, firstStart, "gap_intro"))
                        }
                        lines.forEachIndexed { idx, line ->
                            if (line.text.isNotBlank()) {
                                add(MochyLyricEntry.SyncedLine(line, "s_${idx}_${line.timestamp}"))
                            }
                            val next = lines.getOrNull(idx + 1)
                            val explicitEnd = line.endTime?.takeIf { it > line.timestamp }
                            if (next != null) {
                                if (explicitEnd != null && next.timestamp - explicitEnd >= MIN_INTERLUDE_GAP_MS) {
                                    add(MochyLyricEntry.Interlude(explicitEnd, next.timestamp, "gap_${idx}_$explicitEnd"))
                                } else if (explicitEnd == null && next.timestamp - line.timestamp >= LONG_UNBOUNDED_GAP_MS) {
                                    val gapStart = line.timestamp + 5_500L
                                    add(MochyLyricEntry.Interlude(gapStart, next.timestamp, "gap_${idx}_$gapStart"))
                                }
                            }
                        }
                    }
                    return@withContext entries to true
                }
            }

            if (rawPlain != null) {
                val plainLines = rawPlain.lines()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .mapIndexed { idx, line -> MochyLyricEntry.PlainLine(line, idx, "p_$idx") }
                return@withContext plainLines to false
            }

            emptyList<MochyLyricEntry>() to false
        }
    }

    val entries = parsedState.first
    val isSynced = parsedState.second

    // High-refresh frame clock with optimistic seek lock so tap-to-seek never snaps back
    val livePositionMs = remember { mutableLongStateOf(positionProvider()) }
    var optimisticSeekTargetMs by remember(lyrics) { mutableStateOf<Long?>(null) }
    var optimisticSeekUntilMs by remember(lyrics) { mutableLongStateOf(0L) }
    // Quantized ~30Hz clock for word-by-word glow so inactive lines never recompose at 60/120fps
    val quantizedWordPosMs by remember {
        derivedStateOf { (livePositionMs.longValue / 33L) * 33L }
    }

    LaunchedEffect(isPlaying, entries) {
        while (true) {
            withFrameMillis { now ->
                val rawPos = positionProvider()
                val seekTarget = optimisticSeekTargetMs
                if (seekTarget != null) {
                    if (now < optimisticSeekUntilMs && abs(rawPos - seekTarget) > 900L) {
                        livePositionMs.longValue = seekTarget
                    } else {
                        optimisticSeekTargetMs = null
                        livePositionMs.longValue = rawPos
                    }
                } else {
                    livePositionMs.longValue = rawPos
                }
            }
            if (!isPlaying) delay(180L)
        }
    }

    val activeIndex by remember(entries, isSynced) {
        derivedStateOf {
            if (!isSynced || entries.isEmpty()) return@derivedStateOf -1
            val pos = livePositionMs.longValue
            var lastStarted = -1
            var bestOngoing = -1
            for (i in entries.indices) {
                val entry = entries[i]
                if (pos >= entry.timestampMs) {
                    lastStarted = i
                    val endMs = entry.endTimeMs
                    if (endMs == null || pos <= endMs + 150L) {
                        bestOngoing = i
                    }
                } else {
                    break
                }
            }
            if (bestOngoing >= 0) bestOngoing else lastStarted
        }
    }

    // Track true user drag (programmatic auto-scroll must NOT unblur or flash surrounding lines!)
    val isUserDragging by listState.interactionSource.collectIsDraggedAsState()
    var userBrowsing by remember { mutableStateOf(false) }
    LaunchedEffect(isUserDragging) {
        if (isUserDragging) {
            userBrowsing = true
        } else if (userBrowsing) {
            delay(2_200L)
            userBrowsing = false
        }
    }

    // Wait for viewport height measurement so initial auto-scroll never clips under top fade mask
    val viewportHeightPx by remember { derivedStateOf { listState.layoutInfo.viewportSize.height } }
    var lastScrolledIndex by remember(lyrics) { mutableStateOf(-2) }
    LaunchedEffect(lyrics) {
        userBrowsing = false
        lastScrolledIndex = -2
        runCatching { listState.scrollToItem(0) }
    }

    // Gentle auto-recenter onto active lyric line at ~26% from top when user isn't browsing
    LaunchedEffect(activeIndex, isSynced, viewportHeightPx) {
        if (!isSynced || userBrowsing || activeIndex < 0 || activeIndex >= entries.size) return@LaunchedEffect
        if (viewportHeightPx <= 0) return@LaunchedEffect
        if (activeIndex == lastScrolledIndex) return@LaunchedEffect
        val targetOffset = -(viewportHeightPx * 0.26f).roundToInt()
        val jumpedFar = lastScrolledIndex >= 0 && abs(activeIndex - lastScrolledIndex) > 6
        lastScrolledIndex = activeIndex
        runCatching {
            if (jumpedFar || abs(activeIndex - listState.firstVisibleItemIndex) > 8) {
                listState.scrollToItem(index = activeIndex, scrollOffset = targetOffset)
            } else {
                listState.animateScrollToItem(index = activeIndex, scrollOffset = targetOffset)
            }
        }
    }

    val horizontalAlign = when (textAlignment) {
        TextAlign.Center -> Alignment.CenterHorizontally
        TextAlign.End -> Alignment.End
        else -> Alignment.Start
    }
    val transformOrigin = when (textAlignment) {
        TextAlign.Center -> TransformOrigin(0.5f, 0.5f)
        TextAlign.End -> TransformOrigin(1f, 0.5f)
        else -> TransformOrigin(0f, 0.5f)
    }

    val baseFontSize = (26f * textSizeMultiplier.coerceIn(0.82f, 1.3f)).sp
    val baseLineHeight = (34f * textSizeMultiplier.coerceIn(0.82f, 1.3f)).sp
    val topFadePx = with(density) { 56.dp.toPx() }
    val bottomFadePx = with(density) { 72.dp.toPx() }

    Box(modifier = modifier.fillMaxSize()) {
        when {
            isLoadingLyrics -> {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    InfinitySpinner(
                        modifier = Modifier.size(30.dp),
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.16f),
                    )
                    Text(
                        text = "Loading lyrics...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.72f),
                    )
                }
            }

            entries.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = "No lyrics found for this track",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White.copy(alpha = 0.88f),
                        textAlign = TextAlign.Center,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        InfinityPillButton(onClick = onRetryLyrics) {
                            Text("Retry", fontWeight = FontWeight.SemiBold)
                        }
                        InfinityPillButton(onClick = onShowLyricsEditor) {
                            Text("Add lyrics", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            else -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(top = 88.dp, bottom = 220.dp, start = 20.dp, end = 20.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(
                            items = entries,
                            key = { _, item -> item.key },
                        ) { index, entry ->
                            val distance = if (activeIndex >= 0) abs(index - activeIndex) else index
                            val state = when {
                                !isSynced -> MochyLineState.DEFAULT
                                activeIndex < 0 -> if (index == 0) MochyLineState.UPCOMING else MochyLineState.UPCOMING
                                index == activeIndex -> MochyLineState.ACTIVE
                                index < activeIndex -> MochyLineState.PAST
                                else -> MochyLineState.UPCOMING
                            }
                            val targetBlurDp = when {
                                !isSynced || userBrowsing || state == MochyLineState.ACTIVE -> 0f
                                activeIndex < 0 && index == 0 -> 0f
                                distance == 1 -> 1.0f
                                distance == 2 -> 1.8f
                                else -> 2.6f
                            }
                            val blurDp by animateFloatAsState(
                                targetValue = targetBlurDp,
                                animationSpec = tween(durationMillis = if (userBrowsing) 120 else 300),
                                label = "mochy_lyric_blur",
                            )
                            val blurPx = with(density) { blurDp.dp.toPx() }
                            val renderEffect = remember(blurPx) { cachedDecalBlur(blurPx) }

                            val targetScale = when (state) {
                                MochyLineState.ACTIVE -> 1.035f
                                MochyLineState.UPCOMING -> 0.99f
                                MochyLineState.PAST -> 0.96f
                                MochyLineState.DEFAULT -> 0.99f
                            }
                            val scale by animateFloatAsState(
                                targetValue = targetScale,
                                animationSpec = spring(dampingRatio = 0.80f, stiffness = 320f),
                                label = "mochy_lyric_scale",
                            )
                            val targetDropDp = if (state == MochyLineState.UPCOMING) 2.dp else 0.dp
                            val dropDp by animateDpAsState(
                                targetValue = targetDropDp,
                                animationSpec = spring(dampingRatio = 0.86f, stiffness = 320f),
                                label = "mochy_lyric_drop",
                            )
                            val targetAlpha = when {
                                userBrowsing -> if (state == MochyLineState.ACTIVE) 1f else 0.82f
                                activeIndex < 0 && index == 0 -> 0.78f
                                state == MochyLineState.ACTIVE -> 1f
                                state == MochyLineState.UPCOMING -> 0.50f
                                state == MochyLineState.PAST -> 0.28f
                                else -> 0.84f
                            }
                        val alpha by animateFloatAsState(
                            targetValue = targetAlpha,
                            animationSpec = tween(durationMillis = 280),
                            label = "mochy_lyric_alpha",
                        )

                        when (entry) {
                            is MochyLyricEntry.Interlude -> {
                                val visible = state == MochyLineState.ACTIVE
                                MochyInterludeDots(
                                    startMs = entry.startMs,
                                    endMs = entry.endMs,
                                    visible = visible,
                                    positionProvider = { livePositionMs.longValue },
                                    horizontalAlign = horizontalAlign,
                                )
                            }

                            is MochyLyricEntry.WordLine -> {
                                val subTranslation = entry.enhanced.translation?.takeIf { showTranslation && it.isNotBlank() }
                                val subRoman = entry.enhanced.romanization?.takeIf { showRomanization && it.isNotBlank() }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp)
                                        .graphicsLayer {
                                            val layout = listState.layoutInfo
                                            val info = layout.visibleItemsInfo.firstOrNull { it.index == index }
                                            val edgeFactor = if (info != null && layout.viewportSize.height > 0) {
                                                val topVis = ((info.offset + info.size * 0.6f) / topFadePx).coerceIn(0f, 1f)
                                                val distBottom = layout.viewportEndOffset - (info.offset + info.size * 0.4f)
                                                val botVis = (distBottom / bottomFadePx).coerceIn(0f, 1f)
                                                smoothstep(topVis) * smoothstep(botVis)
                                            } else {
                                                1f
                                            }
                                            this.alpha = alpha * edgeFactor
                                            scaleX = scale
                                            scaleY = scale
                                            translationY = dropDp.toPx()
                                            this.transformOrigin = transformOrigin
                                            this.renderEffect = renderEffect
                                        }
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            enabled = onLyricsSeek != null,
                                        ) {
                                            performInfinityHaptic(view, InfinityHapticKind.TICK)
                                            userBrowsing = false
                                            lastScrolledIndex = -2
                                            optimisticSeekTargetMs = entry.timestampMs
                                            optimisticSeekUntilMs = android.os.SystemClock.uptimeMillis() + 500L
                                            livePositionMs.longValue = entry.timestampMs
                                            onLyricsSeek?.invoke(entry.timestampMs)
                                        }
                                        .padding(vertical = 4.dp, horizontal = 10.dp),
                                    horizontalAlignment = horizontalAlign,
                                ) {
                                    if (state == MochyLineState.ACTIVE) {
                                        ActiveWordLineText(
                                            enhanced = entry.enhanced,
                                            posMsProvider = { quantizedWordPosMs },
                                            baseFontSize = baseFontSize,
                                            baseLineHeight = baseLineHeight,
                                            textAlignment = textAlignment,
                                            activeColor = activeLyricColor,
                                        )
                                    } else {
                                        Text(
                                            text = entry.plainText,
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontSize = baseFontSize,
                                                lineHeight = baseLineHeight,
                                                letterSpacing = (-0.4).sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = Color.White,
                                            textAlign = textAlignment,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }

                                    if (entry.backgroundLines.isNotEmpty()) {
                                        entry.backgroundLines.forEach { (bgLine, bgPlain) ->
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = bgPlain,
                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                    fontSize = (baseFontSize.value * 0.72f).sp,
                                                    lineHeight = (baseLineHeight.value * 0.72f).sp,
                                                    fontWeight = FontWeight.Medium,
                                                ),
                                                color = Color.White.copy(
                                                    alpha = if (state == MochyLineState.ACTIVE && quantizedWordPosMs >= bgLine.lineTimestamp) 0.74f else 0.44f,
                                                ),
                                                textAlign = textAlignment,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                    }

                                    if (subRoman != null) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = subRoman,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White.copy(alpha = 0.62f),
                                            textAlign = textAlignment,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    if (subTranslation != null) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = subTranslation,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White.copy(alpha = 0.58f),
                                            textAlign = textAlignment,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }

                            is MochyLyricEntry.SyncedLine -> {
                                val subTranslation = entry.line.translation?.takeIf { showTranslation && it.isNotBlank() }
                                val subRoman = entry.line.romanization?.takeIf { showRomanization && it.isNotBlank() }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp)
                                        .graphicsLayer {
                                            val layout = listState.layoutInfo
                                            val info = layout.visibleItemsInfo.firstOrNull { it.index == index }
                                            val edgeFactor = if (info != null && layout.viewportSize.height > 0) {
                                                val topVis = ((info.offset + info.size * 0.6f) / topFadePx).coerceIn(0f, 1f)
                                                val distBottom = layout.viewportEndOffset - (info.offset + info.size * 0.4f)
                                                val botVis = (distBottom / bottomFadePx).coerceIn(0f, 1f)
                                                smoothstep(topVis) * smoothstep(botVis)
                                            } else {
                                                1f
                                            }
                                            this.alpha = alpha * edgeFactor
                                            scaleX = scale
                                            scaleY = scale
                                            translationY = dropDp.toPx()
                                            this.transformOrigin = transformOrigin
                                            this.renderEffect = renderEffect
                                        }
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            enabled = onLyricsSeek != null,
                                        ) {
                                            performInfinityHaptic(view, InfinityHapticKind.TICK)
                                            userBrowsing = false
                                            lastScrolledIndex = -2
                                            optimisticSeekTargetMs = entry.timestampMs
                                            optimisticSeekUntilMs = android.os.SystemClock.uptimeMillis() + 500L
                                            livePositionMs.longValue = entry.timestampMs
                                            onLyricsSeek?.invoke(entry.timestampMs)
                                        }
                                        .padding(vertical = 4.dp, horizontal = 10.dp),
                                    horizontalAlignment = horizontalAlign,
                                ) {
                                    Text(
                                        text = entry.line.text,
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontSize = baseFontSize,
                                            lineHeight = baseLineHeight,
                                            letterSpacing = (-0.4).sp,
                                            fontWeight = FontWeight.Bold,
                                            shadow = if (state == MochyLineState.ACTIVE) {
                                                Shadow(
                                                    color = Color.White.copy(alpha = 0.34f),
                                                    offset = Offset.Zero,
                                                    blurRadius = 16f,
                                                )
                                            } else null,
                                        ),
                                        color = if (state == MochyLineState.ACTIVE) activeLyricColor else Color.White,
                                        textAlign = textAlignment,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    if (subRoman != null) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = subRoman,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White.copy(alpha = 0.62f),
                                            textAlign = textAlignment,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    if (subTranslation != null) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = subTranslation,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White.copy(alpha = 0.58f),
                                            textAlign = textAlignment,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }

                            is MochyLyricEntry.PlainLine -> {
                                Text(
                                    text = entry.text,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = (24f * textSizeMultiplier.coerceIn(0.82f, 1.3f)).sp,
                                        lineHeight = (32f * textSizeMultiplier.coerceIn(0.82f, 1.3f)).sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = Color.White.copy(alpha = 0.84f),
                                    textAlign = textAlignment,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer {
                                            val layout = listState.layoutInfo
                                            val info = layout.visibleItemsInfo.firstOrNull { it.index == index }
                                            val edgeFactor = if (info != null && layout.viewportSize.height > 0) {
                                                val topVis = ((info.offset + info.size * 0.6f) / topFadePx).coerceIn(0f, 1f)
                                                val distBottom = layout.viewportEndOffset - (info.offset + info.size * 0.4f)
                                                val botVis = (distBottom / bottomFadePx).coerceIn(0f, 1f)
                                                smoothstep(topVis) * smoothstep(botVis)
                                            } else {
                                                1f
                                            }
                                            this.alpha = edgeFactor
                                        }
                                        .padding(vertical = 10.dp, horizontal = 10.dp),
                                )
                            }
                        }
                    }
                    }
                    if (edgeFadeColor != Color.Transparent) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .align(Alignment.TopCenter)
                                .background(
                                    Brush.verticalGradient(
                                        0f to edgeFadeColor,
                                        1f to edgeFadeColor.copy(alpha = 0f),
                                    )
                                ),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        0f to edgeFadeColor.copy(alpha = 0f),
                                        1f to edgeFadeColor,
                                    )
                                ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveWordLineText(
    enhanced: EnhancedLyricLine,
    posMsProvider: () -> Long,
    baseFontSize: androidx.compose.ui.unit.TextUnit,
    baseLineHeight: androidx.compose.ui.unit.TextUnit,
    textAlignment: TextAlign,
    activeColor: Color = Color.White,
) {
    val posMs = posMsProvider()
    val annotated = remember(enhanced, posMs, activeColor) {
        buildAnnotatedString {
            enhanced.words.forEachIndexed { wIdx, w ->
                val nextWordStart = enhanced.words.getOrNull(wIdx + 1)?.timestamp
                val effectiveEnd = when {
                    w.endtime > w.timestamp -> w.endtime
                    nextWordStart != null && nextWordStart > w.timestamp -> nextWordStart
                    enhanced.lineEndtime > w.timestamp -> enhanced.lineEndtime
                    else -> w.timestamp + 450L
                }
                val spanLen = (effectiveEnd - w.timestamp).coerceAtLeast(1L).toFloat()
                val wordProgress = ((posMs - w.timestamp).toFloat() / spanLen).coerceIn(0f, 1f)
                val wordAlpha = when {
                    posMs >= effectiveEnd -> 1f
                    posMs < w.timestamp -> 0.36f
                    else -> 0.36f + 0.64f * smoothstep(wordProgress)
                }
                val glowing = posMs in w.timestamp..effectiveEnd
                withStyle(
                    SpanStyle(
                        color = activeColor.copy(alpha = wordAlpha),
                        fontWeight = FontWeight.Bold,
                        shadow = if (glowing) {
                            Shadow(
                                color = activeColor.copy(alpha = 0.52f * wordProgress),
                                offset = Offset.Zero,
                                blurRadius = 18f,
                            )
                        } else null,
                    ),
                ) {
                    append(w.text)
                }
                if (needsSpaceAfter(w, enhanced.words.getOrNull(wIdx + 1))) {
                    append(" ")
                }
            }
        }
    }
    Text(
        text = annotated,
        style = MaterialTheme.typography.headlineMedium.copy(
            fontSize = baseFontSize,
            lineHeight = baseLineHeight,
            letterSpacing = (-0.4).sp,
            fontWeight = FontWeight.Bold,
        ),
        textAlign = textAlignment,
        modifier = Modifier.fillMaxWidth(),
    )
}

/**
 * Mochy-style 3 pulsing glowing dots for instrumental breaks >= 4.0 seconds.
 */
@Composable
private fun MochyInterludeDots(
    startMs: Long,
    endMs: Long,
    visible: Boolean,
    positionProvider: () -> Long,
    horizontalAlign: Alignment.Horizontal,
) {
    if (!visible) return
    val span = (endMs - startMs).coerceAtLeast(1L)
    val fills = remember { Array(3) { mutableFloatStateOf(0f) } }
    val clockMs = remember { mutableLongStateOf(0L) }
    val scaleAnim = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        scaleAnim.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 300f))
    }

    LaunchedEffect(startMs, endMs) {
        while (true) {
            withFrameMillis { frame ->
                clockMs.longValue = frame
                val p = ((positionProvider() - startMs).toFloat() / span).coerceIn(0f, 1f)
                for (i in 0..2) {
                    val sliceStart = i / 3f
                    val fill = smoothstep((p - sliceStart) * 3f / 0.62f)
                    fills[i].floatValue = fill
                }
            }
            delay(32L)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp, horizontal = 6.dp),
        contentAlignment = when (horizontalAlign) {
            Alignment.CenterHorizontally -> Alignment.Center
            Alignment.End -> Alignment.CenterEnd
            else -> Alignment.CenterStart
        },
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.graphicsLayer {
                scaleX = scaleAnim.value
                scaleY = scaleAnim.value
            },
        ) {
            for (i in 0..2) {
                val bob = sin((clockMs.longValue / 2400f) * 2f * PI + i * 0.9f).toFloat() * 2.2f
                val fill = fills[i].floatValue
                Box(
                    modifier = Modifier
                        .size(11.dp)
                        .graphicsLayer {
                            translationY = bob
                            alpha = 0.28f + 0.72f * fill
                            val dotScale = 0.86f + 0.20f * fill
                            scaleX = dotScale
                            scaleY = dotScale
                        }
                        .clip(CircleShape)
                        .background(Color.White, CircleShape),
                )
            }
        }
    }
}

/**
 * Peeking bottom frosted live-lyric text ticker (adapted from Mochy's MiniLyricsTicker).
 */
@Composable
fun MochyMiniLyricsTicker(
    text: String,
    isActiveLyric: Boolean,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (slideInVertically(
                animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
            ) { it / 2 } + fadeIn(animationSpec = tween(220))).togetherWith(
                slideOutVertically(
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
                ) { -it / 2 } + fadeOut(animationSpec = tween(160)),
            )
        },
        label = "mochy_mini_ticker",
        modifier = modifier,
    ) { line ->
        Text(
            text = line,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.5.sp,
                fontWeight = if (isActiveLyric) FontWeight.Bold else FontWeight.Medium,
                letterSpacing = (-0.1).sp,
            ),
            color = if (isActiveLyric) Color.White else Color.White.copy(alpha = 0.72f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
