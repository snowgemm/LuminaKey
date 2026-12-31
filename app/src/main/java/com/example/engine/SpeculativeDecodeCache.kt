package com.example.engine

import com.example.data.LanguageMode

/**
 * Lock-free speculative pre-decode cache bridging background `refreshSuggestions()`
 * (`Dispatchers.Default`) and synchronous Space/Punctuation commits on the Main Thread.
 *
 * While the user is typing a word, `refreshSuggestions()` already runs
 * `OnDeviceDecoderEngine.decode(...)` and `VietnameseInputEngine.suggestAutoCorrection(...)`
 * on a worker thread. Storing that immutable snapshot here lets `handleSpace()` and
 * `handlePunctuation()` hit an O(1) cache instead of blocking the Main Thread with a duplicate
 * dictionary/spatial scan when committing the word.
 */
class SpeculativeDecodeCache {

    data class Key(
        val typedWord: String,
        val previousWord: String?,
        val languageMode: LanguageMode,
        val autocorrectLevel: Int,
        val splitMissingSpace: Boolean,
        val isStartOfSentence: Boolean
    )

    data class Entry(
        val key: Key,
        val decoded: List<DecodedCandidate>,
        val fallbackAutoFix: String?,
        val postFixForPrevWord: String?
    )

    @Volatile
    private var latest: Entry? = null

    fun put(
        typedWord: String,
        previousWord: String?,
        languageMode: LanguageMode,
        autocorrectLevel: Int,
        splitMissingSpace: Boolean,
        isStartOfSentence: Boolean,
        decoded: List<DecodedCandidate>,
        fallbackAutoFix: String?,
        postFixForPrevWord: String?
    ) {
        if (typedWord.isEmpty()) {
            latest = null
            return
        }
        latest = Entry(
            key = Key(
                typedWord = typedWord,
                previousWord = previousWord?.ifEmpty { null },
                languageMode = languageMode,
                autocorrectLevel = autocorrectLevel,
                splitMissingSpace = splitMissingSpace,
                isStartOfSentence = isStartOfSentence
            ),
            decoded = decoded,
            fallbackAutoFix = fallbackAutoFix,
            postFixForPrevWord = postFixForPrevWord
        )
    }

    fun get(
        typedWord: String,
        previousWord: String?,
        languageMode: LanguageMode,
        autocorrectLevel: Int,
        splitMissingSpace: Boolean,
        isStartOfSentence: Boolean
    ): Entry? {
        val snap = latest ?: return null
        val k = snap.key
        val normalizedPrev = previousWord?.ifEmpty { null }
        if (k.typedWord != typedWord ||
            k.previousWord != normalizedPrev ||
            k.languageMode != languageMode ||
            k.autocorrectLevel != autocorrectLevel ||
            k.splitMissingSpace != splitMissingSpace ||
            k.isStartOfSentence != isStartOfSentence
        ) {
            return null
        }
        return snap
    }

    fun invalidate() {
        latest = null
    }
}
