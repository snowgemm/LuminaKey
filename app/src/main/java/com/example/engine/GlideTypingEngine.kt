package com.example.engine

import com.example.data.LanguageMode
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Ultra-fast offline Gboard-style Glide Typing (Swipe-to-Type) path decoder.
 * - Fixes double-letter word scoring (hello, good, coffee, tốt, thầy) by collapsing
 *   consecutive identical characters in target skeletons before sequence alignment.
 * - Incorporates user Personal Dictionary and Personal/Static Bigram context for smarter ranking.
 */
object GlideTypingEngine {

    private data class KeyCoord(val row: Float, val col: Float)

    private val KEY_COORDS: Map<Char, KeyCoord> = mapOf(
        'q' to KeyCoord(0f, 0f), 'w' to KeyCoord(0f, 1f), 'e' to KeyCoord(0f, 2f),
        'r' to KeyCoord(0f, 3f), 't' to KeyCoord(0f, 4f), 'y' to KeyCoord(0f, 5f),
        'u' to KeyCoord(0f, 6f), 'i' to KeyCoord(0f, 7f), 'o' to KeyCoord(0f, 8f),
        'p' to KeyCoord(0f, 9f),
        'a' to KeyCoord(1f, 0.35f), 's' to KeyCoord(1f, 1.35f), 'd' to KeyCoord(1f, 2.35f),
        'f' to KeyCoord(1f, 3.35f), 'g' to KeyCoord(1f, 4.35f), 'h' to KeyCoord(1f, 5.35f),
        'j' to KeyCoord(1f, 6.35f), 'k' to KeyCoord(1f, 7.35f), 'l' to KeyCoord(1f, 8.35f),
        'z' to KeyCoord(2f, 1.15f), 'x' to KeyCoord(2f, 2.15f), 'c' to KeyCoord(2f, 3.15f),
        'v' to KeyCoord(2f, 4.15f), 'b' to KeyCoord(2f, 5.15f), 'n' to KeyCoord(2f, 6.15f),
        'm' to KeyCoord(2f, 7.15f)
    )

    private data class LexEntry(
        val word: String,
        val skeleton: String,
        val collapsedSkeleton: String,
        val isVietnamese: Boolean,
        val priority: Int
    )

    private val LEXICON: List<LexEntry> by lazy {
        val viEntries = VietnameseDictionary.vietnameseVocab.mapIndexedNotNull { idx, w ->
            val skel = VietnameseDictionary.stripDiacritics(w).lowercase().filter { it in 'a'..'z' }
            if (skel.length < 2) null
            else LexEntry(
                word = w,
                skeleton = skel,
                collapsedSkeleton = collapseRepeats(skel),
                isVietnamese = true,
                priority = 400 - idx.coerceAtMost(350)
            )
        }
        val enEntries = VietnameseDictionary.englishVocab.mapIndexedNotNull { idx, w ->
            val skel = w.lowercase().filter { it in 'a'..'z' }
            if (skel.length < 2) null
            else LexEntry(
                word = w,
                skeleton = skel,
                collapsedSkeleton = collapseRepeats(skel),
                isVietnamese = false,
                priority = 320 - idx.coerceAtMost(280)
            )
        }
        viEntries + enEntries
    }

    /**
     * Decodes a list of consecutively touched lowercase letters during a glide gesture
     * into up to 3 best-matching candidate words, boosted by user personal dictionary & bigrams.
     */
    fun decode(
        traversedKeys: List<Char>,
        languageMode: LanguageMode,
        capitalizeFirst: Boolean = false,
        previousWord: String = "",
        learnedWords: Map<String, Int> = emptyMap(),
        personalBigrams: Map<String, Map<String, Int>> = emptyMap()
    ): List<String> {
        val collapsed = buildList<Char> {
            traversedKeys.forEach { raw ->
                val c = raw.lowercaseChar()
                if (c in KEY_COORDS && (isEmpty() || last() != c)) {
                    add(c)
                }
            }
        }
        if (collapsed.size < 2) return emptyList()

        val firstKey = collapsed.first()
        val lastKey = collapsed.last()
        val prevLower = previousWord.trim().lowercase()
        val staticNextWords = if (prevLower.isNotEmpty()) {
            VietnameseDictionary.nextWordBigrams[prevLower].orEmpty()
                .mapTo(HashSet()) { it.lowercase() }
        } else {
            emptySet()
        }
        val personalNextMap = if (prevLower.isNotEmpty()) {
            personalBigrams[prevLower].orEmpty()
        } else {
            emptyMap()
        }

        // Merge static lexicon + user's personal dictionary entries
        val dynamicEntries = if (learnedWords.isNotEmpty()) {
            learnedWords.entries.mapNotNull { (word, freq) ->
                val skel = VietnameseDictionary.stripDiacritics(word).lowercase().filter { it in 'a'..'z' }
                if (skel.length < 2) null
                else LexEntry(
                    word = word,
                    skeleton = skel,
                    collapsedSkeleton = collapseRepeats(skel),
                    isVietnamese = word.any { it.code > 127 } || languageMode != LanguageMode.EN,
                    priority = (360 + freq * 18).coerceAtMost(550)
                )
            }
        } else {
            emptyList()
        }

        val combinedPool = if (dynamicEntries.isEmpty()) LEXICON.asSequence() else {
            (LEXICON.asSequence() + dynamicEntries.asSequence())
        }

        val candidates = combinedPool
            .filter { entry ->
                when (languageMode) {
                    LanguageMode.VI -> entry.isVietnamese
                    LanguageMode.EN -> !entry.isVietnamese
                    LanguageMode.VI_EN -> true
                }
            }
            .mapNotNull { entry ->
                val skel = entry.collapsedSkeleton
                val startDist = keyDistance(firstKey, skel.first())
                val endDist = keyDistance(lastKey, skel.last())
                if (startDist > 1.35f || endDist > 1.35f) return@mapNotNull null

                val seqScore = orderedPathScore(collapsed, skel)
                if (seqScore < 0.55f) return@mapNotNull null

                var detourPenalty = 0f
                for (k in collapsed) {
                    var minDist = Float.MAX_VALUE
                    for (s in skel) {
                        val d = keyDistance(k, s)
                        if (d < minDist) minDist = d
                    }
                    if (minDist > 2.2f) {
                        detourPenalty += 0.35f
                    }
                }

                val wordLower = entry.word.lowercase()
                val lengthPenalty = abs(skel.length - collapsed.size) * 0.045f
                val langBoost = if (languageMode == LanguageMode.VI_EN && entry.isVietnamese) 0.08f else 0f
                val capBoost = if (capitalizeFirst && entry.word.firstOrNull()?.isUpperCase() == true) 0.08f else 0f
                val freqBoost = entry.priority * 0.0005f
                val learnedBoost = (learnedWords[wordLower] ?: 0).coerceAtMost(15) * 0.035f
                val bigramBoost = when {
                    personalNextMap.containsKey(wordLower) -> 0.45f
                    wordLower in staticNextWords -> 0.30f
                    else -> 0f
                }

                val totalScore = (1.5f - startDist) * 1.4f +
                    (1.5f - endDist) * 1.4f +
                    seqScore * 2.8f +
                    langBoost +
                    capBoost +
                    freqBoost +
                    learnedBoost +
                    bigramBoost -
                    lengthPenalty -
                    detourPenalty

                entry.word to totalScore
            }
            .sortedByDescending { it.second }
            .map { it.first }
            .distinct()
            .take(3)
            .toList()

        val finalList = if (candidates.isNotEmpty()) {
            candidates
        } else {
            listOf(collapsed.joinToString(""))
        }

        return if (capitalizeFirst) {
            finalList.map { w -> w.replaceFirstChar { it.uppercaseChar() } }
        } else {
            finalList
        }
    }

    private fun collapseRepeats(input: String): String {
        if (input.length <= 1) return input
        val sb = StringBuilder(input.length)
        var prev = '\u0000'
        for (c in input) {
            if (c != prev) {
                sb.append(c)
                prev = c
            }
        }
        return sb.toString()
    }

    private fun orderedPathScore(path: List<Char>, collapsedTarget: String): Float {
        if (collapsedTarget.isEmpty()) return 0f
        var pathIdx = 0
        var matchedWeight = 0f
        for (ch in collapsedTarget) {
            var bestLocal = 0f
            var bestIdx = pathIdx
            for (i in pathIdx until path.size) {
                val dist = keyDistance(path[i], ch)
                if (dist == 0f) {
                    bestLocal = 1.0f
                    bestIdx = i + 1
                    break
                } else if (dist <= 1.25f && bestLocal < 0.62f) {
                    bestLocal = 0.62f
                    bestIdx = i + 1
                }
            }
            matchedWeight += bestLocal
            if (bestLocal > 0f) {
                pathIdx = bestIdx.coerceAtMost(path.size - 1)
            }
        }
        return matchedWeight / collapsedTarget.length.toFloat()
    }

    private fun keyDistance(a: Char, b: Char): Float {
        if (a == b) return 0f
        val ca = KEY_COORDS[a] ?: return 5f
        val cb = KEY_COORDS[b] ?: return 5f
        return hypot(ca.row - cb.row, ca.col - cb.col)
    }
}
