package com.example.engine

import com.example.data.LanguageMode
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Adaptive Touch Accuracy & Typing Habit Engine.
 *
 * Combines:
 * 1. Personalized 2D key-center offsets (`PersonalizedSpatialModel`) learned silently on-device
 *    from committed words and `wrongKey -> Backspace -> rightKey` self-corrections.
 * 2. Conservative Dynamic Invisible Hitbox: the inner core of every key ALWAYS emits the exact
 *    visually tapped letter; only outer-edge taps (`|normDx| >= 0.24` or `|normDy| >= 0.28`)
 *    evaluate immediate physical QWERTY neighbors weighted by learned finger bias + next-char
 *    probability from the 17,000+ VI/EN lexicon and user's learned words.
 * 3. Bottom-row spacebar-edge anti-mistap check for `v, b, n, m` taps.
 *
 * Completely bypassed in password, email, URL, and incognito/privacy fields.
 */
object AdaptiveTouchEngine {

    private val TELEX_MODIFIERS = setOf('s', 'f', 'r', 'x', 'j', 'w', 'z', 'a', 'e', 'o', 'd')

    // QWERTY coordinates matching FastTextTables (row 0..2, col 0..9)
    private val QWERTY_ROWS = arrayOf(
        charArrayOf('q', 'w', 'e', 'r', 't', 'y', 'u', 'i', 'o', 'p'),
        charArrayOf('a', 's', 'd', 'f', 'g', 'h', 'j', 'k', 'l'),
        charArrayOf('z', 'x', 'c', 'v', 'b', 'n', 'm')
    )

    private val ROW_X_OFFSET = floatArrayOf(0f, 0.45f, 1.35f)

    data class KeyCoord(val row: Int, val col: Float)

    private val keyCoords: Array<KeyCoord?> = arrayOfNulls<KeyCoord>(FastTextTables.ALPHA_SIZE).apply {
        for (r in QWERTY_ROWS.indices) {
            val rowChars = QWERTY_ROWS[r]
            for (c in rowChars.indices) {
                val idx = FastTextTables.alphaIndex(rowChars[c])
                if (idx >= 0) this[idx] = KeyCoord(r, c + ROW_X_OFFSET[r])
            }
        }
    }

    /**
     * Resolves whether an edge-zone tap on [tappedChar] (normalized offset [normDx], [normDy] in -0.5..+0.5)
     * should stay [tappedChar] or snap to an immediately adjacent QWERTY neighbor.
     */
    fun resolveEdgeTap(
        tappedChar: Char,
        normDx: Float,
        normDy: Float,
        composingWord: String,
        languageMode: LanguageMode,
        spatialModel: PersonalizedSpatialModel,
        learnedWords: Map<String, Int> = emptyMap(),
        isPrivacyOrTechnical: Boolean = false,
        telexActive: Boolean = true
    ): Char {
        if (isPrivacyOrTechnical) return tappedChar
        val lower = tappedChar.lowercaseChar()
        val idx = FastTextTables.alphaIndex(lower)
        if (idx < 0) return tappedChar

        // Core center zone ALWAYS emits the exact visually tapped key.
        val dx = normDx.coerceIn(-0.5f, 0.5f)
        val dy = normDy.coerceIn(-0.5f, 0.5f)
        if (abs(dx) < 0.24f && abs(dy) < 0.28f) return tappedChar

        val baseCoord = keyCoords[idx] ?: return tappedChar
        val touchX = baseCoord.col + dx
        val touchY = baseCoord.row + dy

        val prefixAscii = FastTextTables.stripDiacriticsFast(composingWord.lowercase(Locale.ROOT))
        // Never interfere with short 0-char start unless spatial bias alone strongly favors neighbor,
        // and never override intentional Vietnamese Telex modifier key mid-syllable.
        val protectTelex = telexActive && languageMode != LanguageMode.EN &&
            prefixAscii.isNotEmpty() && lower in TELEX_MODIFIERS

        val includeVi = languageMode != LanguageMode.EN
        val includeEn = languageMode != LanguageMode.VI

        fun scoreCandidate(ch: Char, isOriginal: Boolean): Float {
            val cIdx = FastTextTables.alphaIndex(ch)
            val coord = if (cIdx >= 0) keyCoords[cIdx] else null
            if (coord == null) return -100f

            // Learned personal center for this key
            val off = spatialModel.offsetFor(ch)
            val adjX = coord.col + off.first
            val adjY = coord.row + off.second
            val dist = hypot(touchX - adjX, touchY - adjY)
            if (!isOriginal && dist > 1.02f) return -100f

            // Spatial score: closer to personalized center is much stronger
            var score = -dist * 2.4f

            // Contextual language probability (only when composing >= 1 char)
            if (prefixAscii.isNotEmpty()) {
                val lexScore = OfflineLexiconStore.nextCharContinuationScore(
                    asciiPrefix = prefixAscii,
                    nextChar = ch,
                    includeVi = includeVi,
                    includeEn = includeEn
                )
                score += lexScore * 1.15f

                // Boost if user's personal learned words continue with this letter
                if (learnedWords.isNotEmpty()) {
                    val probe = prefixAscii + ch
                    for ((w, freq) in learnedWords) {
                        val aw = FastTextTables.stripDiacriticsFast(w.lowercase(Locale.ROOT))
                        if (aw.startsWith(probe)) {
                            score += (0.35f + (freq.coerceAtMost(10) * 0.03f))
                            break
                        }
                    }
                }
            }

            // Personal slip habit boost: if user repeatedly backspaced original -> ch
            if (!isOriginal) {
                score += spatialModel.slipBias(lower, ch) * 0.45f
            }
            return score
        }

        val origScore = scoreCandidate(lower, isOriginal = true)
        var bestChar = lower
        var bestScore = origScore

        // Only consider physically immediate neighbors in the direction of the edge tap
        for (i in 0 until FastTextTables.ALPHA_SIZE) {
            if (i == idx) continue
            val candCoord = keyCoords[i] ?: continue
            val rawDist = hypot(candCoord.col - baseCoord.col, (candCoord.row - baseCoord.row).toFloat())
            if (rawDist > 1.35f) continue
            val cand = ('a'.code + i).toChar()
            if (protectTelex && cand !in TELEX_MODIFIERS) {
                // Only override a Telex modifier if original has zero lexicon continuation AND strong spatial bias
                val origLex = OfflineLexiconStore.nextCharContinuationScore(prefixAscii, lower, includeVi, includeEn)
                if (origLex > 0.1f) continue
            }
            val s = scoreCandidate(cand, isOriginal = false)
            if (s > bestScore) {
                bestScore = s
                bestChar = cand
            }
        }

        // Require a decisive margin (+0.52f) before snapping to neighbor so intentional typing is rock-solid.
        val resolvedLower = if (bestChar != lower && bestScore - origScore >= 0.52f) bestChar else lower
        return if (tappedChar.isUpperCase()) resolvedLower.uppercaseChar() else resolvedLower
    }

    /**
     * Detects accidental bottom-sliver taps on `v, b, n, m` right after a complete valid word
     * when the user was aiming for the Spacebar directly underneath.
     */
    fun shouldTreatAsAccidentalSpaceEdge(
        tappedChar: Char,
        normDy: Float,
        composingWord: String,
        languageMode: LanguageMode,
        learnedWords: Map<String, Int> = emptyMap(),
        isPrivacyOrTechnical: Boolean = false
    ): Boolean {
        if (isPrivacyOrTechnical || normDy < 0.41f) return false
        val lower = tappedChar.lowercaseChar()
        if (lower != 'v' && lower != 'b' && lower != 'n' && lower != 'm') return false
        if (composingWord.length < 3) return false

        val compLower = composingWord.lowercase(Locale.ROOT)
        val isCompleteWord = VietnameseDictionary.isKnownVietnameseWord(compLower) ||
            VietnameseDictionary.isEnglishWord(compLower) ||
            learnedWords.containsKey(compLower)
        if (!isCompleteWord) return false

        val asciiPrefix = FastTextTables.stripDiacriticsFast(compLower)
        val continuation = OfflineLexiconStore.nextCharContinuationScore(
            asciiPrefix = asciiPrefix,
            nextChar = lower,
            includeVi = languageMode != LanguageMode.EN,
            includeEn = languageMode != LanguageMode.VI
        )
        return continuation == 0f
    }

    /**
     * Tracks per-word tap samples and rapid `wrongKey -> Backspace -> rightKey` habit corrections.
     */
    class TouchHabitTracker {
        private data class TapSample(val ch: Char, val dx: Float, val dy: Float, val timeMs: Long)

        private val pendingWordSamples = ArrayList<TapSample>(24)
        private var lastDeletedSample: TapSample? = null
        private var lastBackspaceTimeMs: Long = 0L

        fun onCharTapped(ch: Char, normDx: Float, normDy: Float, nowMs: Long, spatialModel: PersonalizedSpatialModel, allowLearn: Boolean) {
            val lower = ch.lowercaseChar()
            if (lower !in 'a'..'z') return

            if (allowLearn) {
                val deleted = lastDeletedSample
                if (deleted != null && nowMs - lastBackspaceTimeMs in 0L..950L && deleted.ch != lower) {
                    val dist = DynamicHitboxDecoder.keyDistance(deleted.ch, lower)
                    if (dist <= 1.55f) {
                        spatialModel.recordCorrectionBias(wrongChar = deleted.ch, rightChar = lower)
                    }
                }
            }
            lastDeletedSample = null
            if (pendingWordSamples.size < 32) {
                pendingWordSamples.add(TapSample(lower, normDx, normDy, nowMs))
            }
        }

        fun onBackspace(nowMs: Long) {
            if (pendingWordSamples.isNotEmpty()) {
                lastDeletedSample = pendingWordSamples.removeAt(pendingWordSamples.lastIndex)
                lastBackspaceTimeMs = nowMs
            } else {
                lastDeletedSample = null
            }
        }

        fun onWordCommitted(spatialModel: PersonalizedSpatialModel, allowLearn: Boolean): Boolean {
            var learnedAny = false
            if (allowLearn && pendingWordSamples.size >= 2) {
                for (i in pendingWordSamples.indices) {
                    val s = pendingWordSamples[i]
                    spatialModel.recordTapOffset(s.ch, s.dx, s.dy)
                    learnedAny = true
                }
            }
            pendingWordSamples.clear()
            lastDeletedSample = null
            return learnedAny
        }

        fun reset() {
            pendingWordSamples.clear()
            lastDeletedSample = null
            lastBackspaceTimeMs = 0L
        }
    }
}
