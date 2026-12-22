/*
 * SPDX-FileCopyrightText: 2026 POKO-dev
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.util

import java.text.Normalizer
import kotlin.math.min

/**
 * Smart offline typo-tolerant fuzzy search engine for Infinity Playback.
 *
 * Combines:
 * - NFD diacritic stripping & punctuation/symbol folding (`"beyonce"` -> `"Beyoncé"`, `"1 1"` -> `"1+1"`)
 * - Exact, prefix, word-start, and substring matching
 * - Optimal String Alignment / Damerau-Levenshtein typo & transposition tolerance
 *   (`"flwer huricne"` -> `"Flower In A Hurricane"`, `"tme impala"` -> `"Tame Impala"`)
 * - Ordered subsequence & acronym matching (`"blndng lts"` -> `"Blinding Lights"`, `"fiah"` -> `"Flower In A Hurricane"`)
 * - Consonant-skeleton phonetic fallback (`"kndrk lmr"` -> `"Kendrick Lamar"`)
 * - Multi-token cross-field scoring (`"amerie 1"`, `"sza ctrl"`)
 */
object InfinityFuzzySearchEngine {

    private val DIACRITICS = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val NOISE_PARENS = Regex("\\b(feat|ft|featuring)\\b\\.?\\s*")
    private val NON_ALNUM = Regex("[^a-z0-9\\s]+")
    private val SPACES = Regex("\\s+")
    private val VOWELS = setOf('a', 'e', 'i', 'o', 'u', 'y')

    fun normalize(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val decomposed = Normalizer.normalize(raw, Normalizer.Form.NFD)
        return decomposed
            .replace(DIACRITICS, "")
            .lowercase()
            .replace("$", "s")
            .replace("&", " and ")
            .replace(NOISE_PARENS, " ")
            .replace(NON_ALNUM, " ")
            .replace(SPACES, " ")
            .trim()
    }

    private fun consonantSkeleton(token: String): String {
        if (token.length <= 2) return token
        val sb = StringBuilder(token.length)
        var last = '\u0000'
        for (i in token.indices) {
            val ch = token[i]
            if (i == 0 || ch !in VOWELS) {
                if (ch != last) {
                    sb.append(ch)
                    last = ch
                }
            }
        }
        return sb.toString()
    }

    private fun acronymOf(words: List<String>): String {
        if (words.size < 2) return ""
        val sb = StringBuilder(words.size)
        for (w in words) {
            if (w.isNotEmpty()) sb.append(w[0])
        }
        return sb.toString()
    }

    private fun maxAllowedEdits(len: Int): Int = when {
        len <= 2 -> 0
        len <= 5 -> 1
        len <= 9 -> 2
        else -> 3
    }

    /**
     * Optimal String Alignment (Damerau-Levenshtein) distance with early exit threshold.
     */
    private fun damerauLevenshtein(a: String, b: String, limit: Int): Int {
        val m = a.length
        val n = b.length
        if (kotlin.math.abs(m - n) > limit) return limit + 1
        if (m == 0) return n
        if (n == 0) return m

        var prev2 = IntArray(n + 1)
        var prev = IntArray(n + 1) { it }
        var curr = IntArray(n + 1)

        for (i in 1..m) {
            curr[0] = i
            var rowMin = curr[0]
            val ai = a[i - 1]
            for (j in 1..n) {
                val bj = b[j - 1]
                val cost = if (ai == bj) 0 else 1
                var best = min(min(prev[j] + 1, curr[j - 1] + 1), prev[j - 1] + cost)
                if (i > 1 && j > 1 && ai == b[j - 2] && a[i - 2] == bj) {
                    best = min(best, prev2[j - 2] + 1)
                }
                curr[j] = best
                if (best < rowMin) rowMin = best
            }
            if (rowMin > limit) return limit + 1
            val tmp = prev2
            prev2 = prev
            prev = curr
            curr = tmp
        }
        return prev[n]
    }

    /**
     * Ordered subsequence match score (returns 0 if query chars don't appear in order).
     */
    private fun subsequenceScore(query: String, target: String): Int {
        if (query.length < 2 || query.length > target.length) return 0
        var qi = 0
        var consecutive = 0
        var bonus = 0
        for (ti in target.indices) {
            if (qi < query.length && target[ti] == query[qi]) {
                if (ti == 0 || target[ti - 1] == ' ') bonus += 16
                bonus += consecutive * 6
                consecutive++
                qi++
            } else {
                consecutive = 0
            }
        }
        if (qi != query.length) return 0
        val density = query.length.toFloat() / target.length.toFloat()
        return (180f + density * 220f + bonus.coerceAtMost(140)).toInt()
    }

    private fun scoreTokenAgainstWords(token: String, words: List<String>, fullText: String, fullSkeleton: String): Int {
        if (token.isEmpty()) return 0
        var best = 0
        val tokenSkel = consonantSkeleton(token)
        val allowEdits = maxAllowedEdits(token.length)

        // Direct full-field checks
        if (fullText == token) return 1000
        if (fullText.startsWith(token)) best = maxOf(best, 920)
        if (fullText.contains(token)) best = maxOf(best, 760)

        // Acronym match (e.g. "fiah" -> "flower in a hurricane")
        if (token.length >= 2) {
            val acr = acronymOf(words)
            if (acr.isNotEmpty()) {
                when {
                    acr == token -> best = maxOf(best, 840)
                    acr.startsWith(token) -> best = maxOf(best, 640)
                }
            }
        }

        // Per-word matching (prefix, edit distance, consonant skeleton)
        for (word in words) {
            if (word == token) return 960
            if (word.startsWith(token)) {
                best = maxOf(best, 860 - (word.length - token.length).coerceAtMost(40))
                continue
            }
            if (token.length >= 3 && word.length >= 3) {
                val dist = damerauLevenshtein(token, word, allowEdits)
                if (dist <= allowEdits) {
                    val typoScore = 680 - dist * 135 - kotlin.math.abs(word.length - token.length) * 12
                    best = maxOf(best, typoScore)
                }
                // Prefix typo match for partial typing (e.g. "huric" against "hurricane")
                if (word.length > token.length + 1 && token.length >= 4) {
                    val prefix = word.substring(0, (token.length + 1).coerceAtMost(word.length))
                    val pDist = damerauLevenshtein(token, prefix, 1)
                    if (pDist <= 1) {
                        best = maxOf(best, 610 - pDist * 90)
                    }
                }
                // Consonant-skeleton phonetic match (dropped/wrong vowels)
                if (tokenSkel.length >= 3) {
                    val wSkel = consonantSkeleton(word)
                    if (wSkel == tokenSkel) {
                        best = maxOf(best, 620)
                    } else if (wSkel.startsWith(tokenSkel)) {
                        best = maxOf(best, 520)
                    }
                }
            }
        }

        // Multi-word skeleton fallback (e.g. "blndnglts" or "kndrk")
        if (best == 0 && tokenSkel.length >= 3 && fullSkeleton.contains(tokenSkel)) {
            best = maxOf(best, 440)
        }

        // Ordered subsequence fallback for missing letters
        if (best == 0 && token.length >= 3) {
            best = maxOf(best, subsequenceScore(token, fullText.replace(" ", "")))
        }

        return best
    }

    /**
     * Scores a multi-field candidate (e.g. title [weight 1.2], artist [1.0], album [0.85], genre [0.7]).
     * Returns 0 if the candidate does not match well enough.
     */
    fun scoreFields(query: String, vararg weightedFields: Pair<String?, Float>): Int {
        val normQuery = normalize(query)
        if (normQuery.isEmpty()) return 0
        val tokens = normQuery.split(' ').filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return 0

        val prepared = weightedFields.mapNotNull { (raw, weight) ->
            val n = normalize(raw)
            if (n.isEmpty()) null
            else Triple(n, n.split(' ').filter { it.isNotEmpty() }, weight to consonantSkeleton(n.replace(" ", "")))
        }
        if (prepared.isEmpty()) return 0

        // Fast exact/prefix full-query boost across primary fields
        var exactBonus = 0
        val compactQuery = normQuery.replace(" ", "")
        for ((text, _, meta) in prepared) {
            val weight = meta.first
            when {
                text == normQuery -> exactBonus = maxOf(exactBonus, (420 * weight).toInt())
                text.startsWith(normQuery) -> exactBonus = maxOf(exactBonus, (280 * weight).toInt())
                text.contains(normQuery) -> exactBonus = maxOf(exactBonus, (180 * weight).toInt())
                compactQuery.length >= 4 && subsequenceScore(compactQuery, text.replace(" ", "")) > 0 ->
                    exactBonus = maxOf(exactBonus, (90 * weight).toInt())
            }
        }

        var tokenSum = 0
        var matchedTokens = 0
        for (token in tokens) {
            var bestForToken = 0
            for ((text, words, meta) in prepared) {
                val rawScore = scoreTokenAgainstWords(token, words, text, meta.second)
                if (rawScore > 0) {
                    val weighted = (rawScore * meta.first).toInt()
                    if (weighted > bestForToken) bestForToken = weighted
                }
            }
            if (bestForToken > 0) {
                matchedTokens++
                tokenSum += bestForToken
            }
        }

        // Require all tokens to match for short queries, or >= 65% of tokens for longer queries
        val requiredMatches = when {
            tokens.size <= 2 -> tokens.size
            else -> ((tokens.size * 0.65f) + 0.99f).toInt().coerceAtMost(tokens.size)
        }
        if (matchedTokens < requiredMatches) {
            // Last-chance combined subsequence check across joined fields (handles missing spaces/letters)
            val joined = prepared.joinToString("") { it.first.replace(" ", "") }
            val sub = if (compactQuery.length >= 3) subsequenceScore(compactQuery, joined) else 0
            return if (sub >= 260) sub else 0
        }

        val coverageBonus = if (matchedTokens == tokens.size && tokens.size > 1) 180 else 0
        return (tokenSum / tokens.size) + exactBonus + coverageBonus
    }

    inline fun <T> filterAndRank(
        query: String,
        items: List<T>,
        crossinline scorer: (T, String) -> Int,
    ): List<T> {
        val normQuery = normalize(query)
        if (normQuery.isEmpty()) return emptyList()
        return items
            .mapNotNull { item ->
                val s = scorer(item, normQuery)
                if (s > 0) item to s else null
            }
            .sortedByDescending { it.second }
            .map { it.first }
    }
}
