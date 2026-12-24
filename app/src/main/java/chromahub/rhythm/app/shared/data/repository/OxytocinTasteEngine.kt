/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.data.repository

import chromahub.rhythm.app.shared.data.model.Song
import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.PI

/**
 * On-device Spotify-inspired listening queue scorer.
 *
 * Ranks candidate next tracks strictly from personal listening signals rather than
 * rigid genre buckets:
 *  - Completion ratio (rewards full listens, penalizes <25% early skips)
 *  - Session co-occurrence (tracks frequently played near [seedSong] in the same session)
 *  - Time-of-day affinity (smooth cosine match against current local hour)
 *  - Recency cooldown (prevents repeating recently heard tracks)
 *  - Subtle artist/album continuity (light boost without clumping one artist)
 *  - Liked boost & gentle deterministic serendipity for unplayed library gems
 */
object OxytocinTasteEngine {

    private const val SESSION_GAP_MS = 30L * 60L * 1000L
    private const val RECENT_COOLDOWN_MS = 2L * 60L * 60L * 1000L
    private const val VERY_RECENT_MS = 25L * 60L * 1000L

    fun rankNextTracks(
        seedSong: Song,
        candidates: List<Song>,
        events: List<PlaybackStatsRepository.PlaybackEvent>,
        favoriteSongIds: Set<String> = emptySet(),
        nowMillis: Long = System.currentTimeMillis(),
        maxCount: Int = 25,
    ): List<Song> {
        if (candidates.isEmpty()) return emptyList()
        val pool = candidates.filter { it.id != seedSong.id }.distinctBy { it.id }
        if (pool.isEmpty()) return emptyList()
        if (events.isEmpty() && favoriteSongIds.isEmpty()) {
            // Cold start: blend subtle continuity with varied order
            return pool.sortedByDescending { song ->
                val artistMatch = if (song.artist.equals(seedSong.artist, ignoreCase = true)) 0.35 else 0.0
                val jitter = stableJitter(seedSong.id, song.id, nowMillis / (1000L * 60L * 20L)) * 1.1
                artistMatch + jitter
            }.take(maxCount)
        }

        val songById = pool.associateBy { it.id } + (seedSong.id to seedSong)
        val sortedEvents = events.sortedBy { it.startMillis() }

        // Per-song stats: playCount, completionSum, skipCount, lastPlayedMs, hourVectors
        val playCount = HashMap<String, Int>()
        val completionSum = HashMap<String, Double>()
        val skipCount = HashMap<String, Int>()
        val lastPlayedMs = HashMap<String, Long>()
        val hourCosSum = HashMap<String, Double>()
        val hourSinSum = HashMap<String, Double>()
        val coOccurrence = HashMap<String, Double>()

        val zone = ZoneId.systemDefault()
        val nowHour = Instant.ofEpochMilli(nowMillis).atZone(zone).hour.toDouble()
        val nowAngle = (nowHour / 24.0) * 2.0 * PI
        val nowCos = cos(nowAngle)
        val nowSin = kotlin.math.sin(nowAngle)

        // Build sessions and compute signals
        val session = ArrayList<PlaybackStatsRepository.PlaybackEvent>()
        fun flushSession() {
            if (session.size < 2) {
                session.clear()
                return
            }
            for (i in session.indices) {
                if (session[i].songId == seedSong.id) {
                    val start = (i - 3).coerceAtLeast(0)
                    val end = (i + 3).coerceAtMost(session.lastIndex)
                    for (j in start..end) {
                        if (j == i) continue
                        val otherId = session[j].songId
                        if (otherId == seedSong.id) continue
                        val distWeight = 1.0 / abs(j - i).toDouble()
                        coOccurrence[otherId] = (coOccurrence[otherId] ?: 0.0) + distWeight
                    }
                }
            }
            session.clear()
        }

        var prevEnd = 0L
        for (ev in sortedEvents) {
            val id = ev.songId
            if (id.isBlank()) continue
            val start = ev.startMillis()
            val end = ev.endMillis()
            if (session.isNotEmpty() && start - prevEnd > SESSION_GAP_MS) {
                flushSession()
            }
            session.add(ev)
            prevEnd = maxOf(prevEnd, end)

            playCount[id] = (playCount[id] ?: 0) + 1
            if (end > (lastPlayedMs[id] ?: 0L)) {
                lastPlayedMs[id] = end
            }

            val knownDur = songById[id]?.duration ?: 0L
            val ratio = if (knownDur > 15_000L) {
                (ev.durationMs.toDouble() / knownDur.toDouble()).coerceIn(0.0, 1.15)
            } else {
                // Fallback heuristic if song is no longer in pool
                (ev.durationMs.toDouble() / 180_000.0).coerceIn(0.0, 1.0)
            }
            completionSum[id] = (completionSum[id] ?: 0.0) + ratio
            if (ratio < 0.25 && ev.durationMs < 45_000L) {
                skipCount[id] = (skipCount[id] ?: 0) + 1
            }

            val hour = Instant.ofEpochMilli(start).atZone(zone).hour.toDouble()
            val angle = (hour / 24.0) * 2.0 * PI
            hourCosSum[id] = (hourCosSum[id] ?: 0.0) + cos(angle)
            hourSinSum[id] = (hourSinSum[id] ?: 0.0) + kotlin.math.sin(angle)
        }
        flushSession()

        val timeBucket = nowMillis / (1000L * 60L * 25L)

        // Score every candidate
        val scored = pool.map { song ->
            val id = song.id
            val plays = playCount[id] ?: 0
            val avgCompletion = if (plays > 0) (completionSum[id] ?: 0.0) / plays else 0.55
            val skips = skipCount[id] ?: 0
            val skipRatio = if (plays > 0) skips.toDouble() / plays else 0.0

            // 1. Engagement affinity (full listens lift, early skips drop)
            val completionScore = (avgCompletion - 0.38) * 1.45
            val skipPenalty = skipRatio * 1.35
            val playStrength = ln((plays + 1).toDouble()) * 0.28

            // 2. Session co-occurrence with seed song
            val coScore = ln(1.0 + (coOccurrence[id] ?: 0.0)) * 1.25

            // 3. Time-of-day match (cosine similarity of unit mean vector)
            val todScore = if (plays > 0) {
                val c = (hourCosSum[id] ?: 0.0) / plays
                val s = (hourSinSum[id] ?: 0.0) / plays
                ((c * nowCos + s * nowSin) * 0.42).coerceIn(-0.25, 0.42)
            } else 0.05

            // 4. Recency cooldown
            val lastMs = lastPlayedMs[id] ?: 0L
            val ageMs = if (lastMs > 0L) (nowMillis - lastMs).coerceAtLeast(0L) else Long.MAX_VALUE
            val recencyAdjustment = when {
                ageMs < VERY_RECENT_MS -> -2.2
                ageMs < RECENT_COOLDOWN_MS -> -0.95
                lastMs == 0L -> 0.22 // Gentle discovery nudge for unplayed tracks
                ageMs > 7L * 24L * 3600_000L -> 0.35 // Forgotten favorite warmth
                else -> 0.1
            }

            // 5. Light artist/album continuity (never rigid, prevents monoculture)
            val sameArtist = if (seedSong.artist.isNotBlank() && song.artist.equals(seedSong.artist, ignoreCase = true)) 0.28 else 0.0
            val sameAlbum = if (seedSong.album.isNotBlank() && song.album.equals(seedSong.album, ignoreCase = true)) 0.16 else 0.0

            // 6. Liked boost
            val likedBoost = if (favoriteSongIds.contains(id)) 0.55 else 0.0

            // 7. Controlled serendipity
            val serendipity = stableJitter(seedSong.id, id, timeBucket) * 0.52

            val total = completionScore - skipPenalty + playStrength + coScore + todScore +
                recencyAdjustment + sameArtist + sameAlbum + likedBoost + serendipity
            song to total
        }.sortedByDescending { it.second }

        // Prevent consecutive same-artist clumping for a natural radio/Spotify flow
        val result = ArrayList<Song>(minOf(maxCount, scored.size))
        val remaining = scored.map { it.first }.toMutableList()
        var lastArtist = seedSong.artist.lowercase()

        while (result.size < maxCount && remaining.isNotEmpty()) {
            val pickIdx = if (remaining.size > 1 && remaining.first().artist.lowercase() == lastArtist) {
                val alt = remaining.take(5).indexOfFirst { !it.artist.equals(lastArtist, ignoreCase = true) }
                if (alt >= 0) alt else 0
            } else {
                0
            }
            val chosen = remaining.removeAt(pickIdx)
            result.add(chosen)
            lastArtist = chosen.artist.lowercase()
        }

        return result
    }

    private fun stableJitter(seedId: String, candidateId: String, bucket: Long): Double {
        var h = seedId.hashCode().toLong() * 31L + candidateId.hashCode().toLong()
        h = h xor (bucket * -7046029254386353131L)
        h = (h xor (h ushr 30)) * -4658895280553007687L
        h = (h xor (h ushr 27)) * -7723592293110705685L
        h = h xor (h ushr 31)
        val norm = (h and 0xFFFFL).toDouble() / 65535.0
        return norm
    }
}
