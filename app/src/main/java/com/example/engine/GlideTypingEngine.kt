package com.example.engine

import com.example.data.LanguageMode
import java.util.Locale
import kotlin.math.abs

/**
 * Ultra-fast offline Gboard-style Glide Typing (Swipe-to-Type) path decoder.
 * - Rust-style flat memory layout: precomputed 26x26 key distance LUT, first-key bucket pruning,
 *   primitive IntArray path/skeleton indices, and inline Top-3 tracking (zero Pair/boxing churn).
 * - Preserves double-letter scoring (hello, good, coffee, tốt, thầy) and personal dictionary/bigram boosts.
 */
object GlideTypingEngine {

    private class LexEntry(
        val word: String,
        val wordLower: String,
        val skelIdx: IntArray,
        val isVietnamese: Boolean,
        val priority: Int,
        val startsUpper: Boolean
    ) {
        val firstIdx: Int get() = skelIdx[0]
        val lastIdx: Int get() = skelIdx[skelIdx.size - 1]
    }

    private class LexiconCache(
        val revKey: Long,
        val buckets: Array<Array<LexEntry>>
    )

    @Volatile
    private var cachedLexicon: LexiconCache? = null

    private fun currentLexiconBuckets(): Array<Array<LexEntry>> {
        val revKey = (OfflineLexiconStore.revision.toLong() shl 32) or
            (com.example.data.DictionaryPackManager.revision.toLong() and 0xFFFF_FFFFL)
        val existing = cachedLexicon
        if (existing != null && existing.revKey == revKey) return existing.buckets

        val buckets = Array(FastTextTables.ALPHA_SIZE) { ArrayList<LexEntry>(256) }
        val seenVi = HashSet<String>(4096)
        val seenEn = HashSet<String>(4096)

        fun addEntry(w: String, isVi: Boolean, priority: Int) {
            if (w.isBlank() || w.contains(' ')) return
            val lower = w.lowercase(Locale.ROOT)
            val seen = if (isVi) seenVi else seenEn
            if (!seen.add(lower)) return
            val skel = buildCollapsedAlphaIndices(w, stripDiacritics = isVi) ?: return
            buckets[skel[0]].add(
                LexEntry(
                    word = w,
                    wordLower = lower,
                    skelIdx = skel,
                    isVietnamese = isVi,
                    priority = priority,
                    startsUpper = w.isNotEmpty() && w[0].isUpperCase()
                )
            )
        }

        val viVocab = VietnameseDictionary.vietnameseVocab
        for (idx in viVocab.indices) {
            addEntry(viVocab[idx], isVi = true, priority = 500 - (idx / 4).coerceAtMost(240))
        }
        val enVocab = VietnameseDictionary.englishVocab
        for (idx in enVocab.indices) {
            addEntry(enVocab[idx], isVi = false, priority = 440 - (idx / 4).coerceAtMost(220))
        }

        // Incorporate 144k+ VI & 160k+ EN offline asset lexicon below curated core vocabulary priority
        OfflineLexiconStore.snapshot?.let { snap ->
            val maxVi = snap.viWords.size.coerceAtMost(5000)
            for (idx in 0 until maxVi) {
                addEntry(snap.viWords[idx], isVi = true, priority = (240 - (idx / 25)).coerceAtLeast(35))
            }
            val maxEn = snap.enWords.size.coerceAtMost(4500)
            for (idx in 0 until maxEn) {
                addEntry(snap.enWords[idx], isVi = false, priority = (200 - (idx / 25)).coerceAtLeast(30))
            }
        }

        // Incorporate installed VI/EN dictionary packs
        val packVi = com.example.data.DictionaryPackManager.getExtraWords(KeyboardLanguage.VI)
        for (idx in packVi.indices) {
            addEntry(packVi[idx], isVi = true, priority = (240 - (idx / 12)).coerceAtLeast(40))
        }
        val packEn = com.example.data.DictionaryPackManager.getExtraWords(KeyboardLanguage.EN)
        for (idx in packEn.indices) {
            addEntry(packEn[idx], isVi = false, priority = (220 - (idx / 12)).coerceAtLeast(35))
        }

        val built = Array(FastTextTables.ALPHA_SIZE) { i -> buckets[i].toTypedArray() }
        cachedLexicon = LexiconCache(revKey, built)
        return built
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
        // Collapse repeated keys directly into a primitive IntArray of 0..25 indices (zero Char boxing)
        val rawSize = traversedKeys.size
        if (rawSize < 2) return emptyList()
        val pathIdx = IntArray(rawSize)
        var pathLen = 0
        var lastKeyIdx = -1
        for (i in 0 until rawSize) {
            val idx = FastTextTables.alphaIndex(traversedKeys[i])
            if (idx >= 0 && idx != lastKeyIdx) {
                pathIdx[pathLen++] = idx
                lastKeyIdx = idx
            }
        }
        if (pathLen < 2) return emptyList()

        val firstIdx = pathIdx[0]
        val lastIdx = pathIdx[pathLen - 1]
        val prevLower = previousWord.trim().lowercase(Locale.ROOT)
        val staticNextWords: Set<String> = if (prevLower.isNotEmpty()) {
            val list = VietnameseDictionary.nextWordBigrams[prevLower]
            if (list.isNullOrEmpty()) emptySet()
            else HashSet<String>(list.size * 2).apply {
                for (i in list.indices) add(list[i].lowercase(Locale.ROOT))
            }
        } else {
            emptySet()
        }
        val personalNextMap = if (prevLower.isNotEmpty()) {
            personalBigrams[prevLower].orEmpty()
        } else {
            emptyMap()
        }

        // Inline Top-3 tracker (eliminates Pair allocations and full candidate list sorting)
        var topWord0: String? = null
        var topScore0 = Float.NEGATIVE_INFINITY
        var topWord1: String? = null
        var topScore1 = Float.NEGATIVE_INFINITY
        var topWord2: String? = null
        var topScore2 = Float.NEGATIVE_INFINITY

        fun offerCandidate(word: String, score: Float) {
            // Deduplicate if word already present with lower or higher score
            if (word == topWord0) {
                if (score > topScore0) topScore0 = score
                return
            }
            if (word == topWord1) {
                if (score > topScore1) {
                    topScore1 = score
                    if (topScore1 > topScore0) {
                        val tw = topWord0; val ts = topScore0
                        topWord0 = topWord1; topScore0 = topScore1
                        topWord1 = tw; topScore1 = ts
                    }
                }
                return
            }
            if (word == topWord2) {
                if (score > topScore2) {
                    topScore2 = score
                    if (topScore2 > topScore1) {
                        val tw = topWord1; val ts = topScore1
                        topWord1 = topWord2; topScore1 = topScore2
                        topWord2 = tw; topScore2 = ts
                        if (topScore1 > topScore0) {
                            val tw0 = topWord0; val ts0 = topScore0
                            topWord0 = topWord1; topScore0 = topScore1
                            topWord1 = tw0; topScore1 = ts0
                        }
                    }
                }
                return
            }
            if (score <= topScore2) return
            if (score > topScore0) {
                topWord2 = topWord1; topScore2 = topScore1
                topWord1 = topWord0; topScore1 = topScore0
                topWord0 = word; topScore0 = score
            } else if (score > topScore1) {
                topWord2 = topWord1; topScore2 = topScore1
                topWord1 = word; topScore1 = score
            } else {
                topWord2 = word; topScore2 = score
            }
        }

        // 1. Scan only neighbor buckets within 1.35f of firstIdx (~4-7 buckets instead of all 26)
        val neighborBuckets = FastTextTables.glideStartNeighbors[firstIdx]
        val lexiconBuckets = currentLexiconBuckets()
        for (b in neighborBuckets.indices) {
            val entries = lexiconBuckets[neighborBuckets[b]]
            for (i in entries.indices) {
                val entry = entries[i]
                if (!matchesLanguage(entry.isVietnamese, languageMode)) continue
                val score = scoreEntry(
                    entry = entry,
                    pathIdx = pathIdx,
                    pathLen = pathLen,
                    firstIdx = firstIdx,
                    lastIdx = lastIdx,
                    languageMode = languageMode,
                    capitalizeFirst = capitalizeFirst,
                    learnedWords = learnedWords,
                    staticNextWords = staticNextWords,
                    personalNextMap = personalNextMap
                )
                if (score > Float.NEGATIVE_INFINITY) {
                    offerCandidate(entry.word, score)
                }
            }
        }

        // 2. Evaluate user's personal dictionary entries if present
        if (learnedWords.isNotEmpty()) {
            for ((word, freq) in learnedWords) {
                val skel = buildCollapsedAlphaIndices(word, stripDiacritics = true) ?: continue
                val isVi = hasNonAscii(word) || languageMode != LanguageMode.EN
                if (!matchesLanguage(isVi, languageMode)) continue
                val startDist = FastTextTables.glideDistanceIdx(firstIdx, skel[0])
                if (startDist > 1.35f) continue
                val entry = LexEntry(
                    word = word,
                    wordLower = word.lowercase(Locale.ROOT),
                    skelIdx = skel,
                    isVietnamese = isVi,
                    priority = (360 + freq * 18).coerceAtMost(550),
                    startsUpper = word.isNotEmpty() && word[0].isUpperCase()
                )
                val score = scoreEntry(
                    entry = entry,
                    pathIdx = pathIdx,
                    pathLen = pathLen,
                    firstIdx = firstIdx,
                    lastIdx = lastIdx,
                    languageMode = languageMode,
                    capitalizeFirst = capitalizeFirst,
                    learnedWords = learnedWords,
                    staticNextWords = staticNextWords,
                    personalNextMap = personalNextMap
                )
                if (score > Float.NEGATIVE_INFINITY) {
                    offerCandidate(entry.word, score)
                }
            }
        }

        val finalList = ArrayList<String>(3)
        val w0 = topWord0
        if (w0 != null) {
            finalList.add(formatCap(w0, capitalizeFirst))
            val w1 = topWord1
            if (w1 != null) finalList.add(formatCap(w1, capitalizeFirst))
            val w2 = topWord2
            if (w2 != null) finalList.add(formatCap(w2, capitalizeFirst))
        } else {
            val fallbackChars = CharArray(pathLen) { i -> ('a'.code + pathIdx[i]).toChar() }
            finalList.add(formatCap(String(fallbackChars), capitalizeFirst))
        }
        return finalList
    }

    private fun formatCap(word: String, capitalizeFirst: Boolean): String =
        if (capitalizeFirst) word.replaceFirstChar { it.uppercaseChar() } else word

    private fun matchesLanguage(isVietnamese: Boolean, languageMode: LanguageMode): Boolean = when (languageMode) {
        LanguageMode.VI -> isVietnamese
        LanguageMode.EN -> !isVietnamese
        LanguageMode.VI_EN -> true
    }

    private fun hasNonAscii(s: String): Boolean {
        for (i in 0 until s.length) {
            if (s[i].code > 127) return true
        }
        return false
    }

    private fun scoreEntry(
        entry: LexEntry,
        pathIdx: IntArray,
        pathLen: Int,
        firstIdx: Int,
        lastIdx: Int,
        languageMode: LanguageMode,
        capitalizeFirst: Boolean,
        learnedWords: Map<String, Int>,
        staticNextWords: Set<String>,
        personalNextMap: Map<String, Int>
    ): Float {
        val skel = entry.skelIdx
        val startDist = FastTextTables.glideDistanceIdx(firstIdx, entry.firstIdx)
        val endDist = FastTextTables.glideDistanceIdx(lastIdx, entry.lastIdx)
        if (startDist > 1.35f || endDist > 1.35f) return Float.NEGATIVE_INFINITY

        val seqScore = orderedPathScore(pathIdx, pathLen, skel)
        if (seqScore < 0.55f) return Float.NEGATIVE_INFINITY

        var detourPenalty = 0f
        val skelLen = skel.size
        for (p in 0 until pathLen) {
            val k = pathIdx[p]
            var minDist = Float.MAX_VALUE
            for (s in 0 until skelLen) {
                val d = FastTextTables.glideDistanceIdx(k, skel[s])
                if (d < minDist) {
                    minDist = d
                    if (d <= 2.2f) break // Early exit: within tolerance, no detour penalty
                }
            }
            if (minDist > 2.2f) {
                detourPenalty += 0.35f
            }
        }

        val wordLower = entry.wordLower
        val lengthPenalty = abs(skelLen - pathLen) * 0.045f
        val langBoost = if (languageMode == LanguageMode.VI_EN && entry.isVietnamese) 0.08f else 0f
        val capBoost = if (capitalizeFirst && entry.startsUpper) 0.08f else 0f
        val freqBoost = entry.priority * 0.0005f
        val learnedBoost = if (learnedWords.isNotEmpty()) {
            (learnedWords[wordLower] ?: 0).coerceAtMost(15) * 0.035f
        } else {
            0f
        }
        val bigramBoost = when {
            personalNextMap.isNotEmpty() && personalNextMap.containsKey(wordLower) -> 0.45f
            staticNextWords.isNotEmpty() && wordLower in staticNextWords -> 0.30f
            else -> 0f
        }

        return (1.5f - startDist) * 1.4f +
            (1.5f - endDist) * 1.4f +
            seqScore * 2.8f +
            langBoost +
            capBoost +
            freqBoost +
            learnedBoost +
            bigramBoost -
            lengthPenalty -
            detourPenalty
    }

    private fun orderedPathScore(pathIdx: IntArray, pathLen: Int, skelIdx: IntArray): Float {
        val skelLen = skelIdx.size
        if (skelLen == 0) return 0f
        var cursor = 0
        var matchedWeight = 0f
        for (s in 0 until skelLen) {
            val chIdx = skelIdx[s]
            var bestLocal = 0f
            var bestNext = cursor
            for (i in cursor until pathLen) {
                val dist = FastTextTables.glideDistanceIdx(pathIdx[i], chIdx)
                if (dist == 0f) {
                    bestLocal = 1.0f
                    bestNext = i + 1
                    break
                } else if (dist <= 1.25f && bestLocal < 0.62f) {
                    bestLocal = 0.62f
                    bestNext = i + 1
                }
            }
            matchedWeight += bestLocal
            if (bestLocal > 0f) {
                cursor = if (bestNext >= pathLen) pathLen - 1 else bestNext
            }
        }
        return matchedWeight / skelLen.toFloat()
    }

    /** Builds a deduplicated-adjacent 0..25 alpha-index array for [word], or null if < 2 alpha letters. */
    private fun buildCollapsedAlphaIndices(word: String, stripDiacritics: Boolean): IntArray? {
        val len = word.length
        if (len < 2) return null
        val tmp = IntArray(len)
        var rawCount = 0
        var collapsedCount = 0
        var prev = -1
        for (i in 0 until len) {
            val c = word[i]
            val idx = if (stripDiacritics) {
                FastTextTables.alphaIndex(c)
            } else {
                val code = c.code
                when {
                    code in 'a'.code..'z'.code -> code - 'a'.code
                    code in 'A'.code..'Z'.code -> code - 'A'.code
                    else -> -1
                }
            }
            if (idx >= 0) {
                rawCount++
                if (idx != prev) {
                    tmp[collapsedCount++] = idx
                    prev = idx
                }
            }
        }
        if (rawCount < 2 || collapsedCount == 0) return null
        return tmp.copyOf(collapsedCount)
    }
}
