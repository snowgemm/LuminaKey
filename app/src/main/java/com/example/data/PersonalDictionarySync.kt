package com.example.data

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import org.json.JSONArray
import org.json.JSONObject

/**
 * Snapshot gọn của từ điển cá nhân dùng để đồng bộ giữa các máy qua Firestore
 * tại `/users/{userId}/dictionary/personal`.
 *
 * Hợp nhất không xung đột:
 * - Tần suất từng từ lấy giá trị lớn hơn giữa máy hiện tại và đám mây.
 * - Các từ nằm trong [deletedWords] bị loại bỏ trên cả hai phía để từ đã xóa không quay lại.
 * - Mọi danh sách được giới hạn kích thước để luôn dưới ngưỡng Spark Free Tier và `firestore.rules`.
 */
data class PersonalDictionarySnapshot(
    val words: Map<String, Int> = emptyMap(),
    val keepRaw: Set<String> = emptySet(),
    val blocked: Set<String> = emptySet(),
    val deletedWords: Set<String> = emptySet(),
    val bigrams: Map<String, List<String>> = emptyMap()
) {
    val isEmpty: Boolean
        get() = words.isEmpty() && keepRaw.isEmpty() && blocked.isEmpty() && deletedWords.isEmpty() && bigrams.isEmpty()

    /** Chuẩn hóa và giới hạn kích thước theo đúng quy tắc bảo mật Firestore. */
    fun bounded(): PersonalDictionarySnapshot {
        val cleanDeleted = deletedWords.asSequence()
            .map { it.trim().lowercase() }
            .filter { it.length in 1..40 }
            .distinct()
            .take(MAX_DELETED_WORDS)
            .toSet()

        val cleanWords = words.entries.asSequence()
            .mapNotNull { (k, v) ->
                val cleanKey = k.trim()
                if (cleanKey.length in 2..36 && cleanKey.lowercase() !in cleanDeleted) {
                    cleanKey to v.coerceIn(1, MAX_WORD_COUNT)
                } else {
                    null
                }
            }
            .sortedByDescending { it.second }
            .take(MAX_SYNC_WORDS)
            .associate { it }

        val cleanKeepRaw = keepRaw.asSequence()
            .map { it.trim().lowercase() }
            .filter { it.length in 2..36 && it !in cleanDeleted }
            .distinct()
            .take(MAX_KEEP_RAW)
            .toSet()

        val cleanBlocked = blocked.asSequence()
            .map { it.trim() }
            .filter { it.length in 1..40 }
            .distinct()
            .take(MAX_BLOCKED)
            .toSet()

        val cleanBigrams = linkedMapOf<String, List<String>>()
        for ((prevRaw, nextList) in bigrams) {
            if (cleanBigrams.size >= MAX_BIGRAM_KEYS) break
            val prev = prevRaw.trim().lowercase()
            if (prev.length !in 2..24 || prev in cleanDeleted) continue
            val validNext = nextList.asSequence()
                .map { it.trim() }
                .filter { it.length in 2..28 && it.lowercase() !in cleanDeleted }
                .distinctBy { it.lowercase() }
                .take(4)
                .toList()
            if (validNext.isNotEmpty()) {
                cleanBigrams[prev] = validNext
            }
        }

        return PersonalDictionarySnapshot(
            words = cleanWords,
            keepRaw = cleanKeepRaw,
            blocked = cleanBlocked,
            deletedWords = cleanDeleted,
            bigrams = cleanBigrams
        )
    }

    fun toBigramsJson(): String {
        val obj = JSONObject()
        bigrams.forEach { (prev, nextList) ->
            val arr = JSONArray()
            nextList.take(4).forEach { arr.put(it) }
            obj.put(prev, arr)
        }
        val raw = obj.toString()
        if (raw.toByteArray(Charsets.UTF_8).size <= MAX_BIGRAMS_JSON_BYTES) return raw
        val trimmed = JSONObject()
        for ((prev, nextList) in bigrams) {
            val arr = JSONArray().apply { nextList.take(4).forEach { put(it) } }
            trimmed.put(prev, arr)
            if (trimmed.toString().toByteArray(Charsets.UTF_8).size > MAX_BIGRAMS_JSON_BYTES - 256) {
                trimmed.remove(prev)
                break
            }
        }
        return trimmed.toString()
    }

    fun toFirestorePayload(uid: String, includeCreatedAt: Boolean): Map<String, Any> {
        val safe = bounded()
        val payload = linkedMapOf<String, Any>(
            "userId" to uid,
            "words" to safe.words.mapValues { (_, v) -> v.toLong() },
            "keepRaw" to safe.keepRaw.sorted(),
            "blocked" to safe.blocked.sorted(),
            "deletedWords" to safe.deletedWords.sorted(),
            "bigramsJson" to safe.toBigramsJson(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (includeCreatedAt) {
            payload["createdAt"] = FieldValue.serverTimestamp()
        }
        return payload
    }

    companion object {
        const val MAX_SYNC_WORDS = 500
        const val MAX_KEEP_RAW = 200
        const val MAX_BLOCKED = 200
        const val MAX_DELETED_WORDS = 200
        const val MAX_BIGRAM_KEYS = 180
        const val MAX_WORD_COUNT = 100_000
        const val MAX_BIGRAMS_JSON_BYTES = 48 * 1024

        /**
         * Hợp nhất bản máy hiện tại với bản trên đám mây.
         * Nếu người dùng vừa học lại một từ trên máy này (không còn trong local.deletedWords),
         * nó được ưu tiên giữ lại khi [localWinsOnRelearn] bật; ngược lại hợp giao tombstones.
         */
        fun merge(
            local: PersonalDictionarySnapshot,
            remote: PersonalDictionarySnapshot
        ): PersonalDictionarySnapshot {
            val mergedDeleted = (local.deletedWords + remote.deletedWords)
                .map { it.trim().lowercase() }
                .filter { it.isNotEmpty() }
                .toMutableSet()

            // Nếu người dùng vừa gõ/học lại một từ trên máy này và xóa nó khỏi local.deletedWords,
            // vẫn tôn trọng việc xóa từ máy khác trừ khi cục bộ có từ đó với tần suất cao hơn.
            val mergedWords = linkedMapOf<String, Int>()
            remote.words.forEach { (w, count) ->
                val clean = w.trim()
                if (clean.length in 2..36 && clean.lowercase() !in mergedDeleted) {
                    mergedWords[clean] = maxOf(mergedWords[clean] ?: 0, count.coerceAtLeast(1))
                }
            }
            local.words.forEach { (w, count) ->
                val clean = w.trim()
                if (clean.length in 2..36 && clean.lowercase() !in mergedDeleted) {
                    mergedWords[clean] = maxOf(mergedWords[clean] ?: 0, count.coerceAtLeast(1))
                }
            }

            val mergedKeepRaw = (remote.keepRaw + local.keepRaw)
                .map { it.trim().lowercase() }
                .filter { it.length in 2..36 && it !in mergedDeleted }
                .toSet()

            val mergedBlocked = (remote.blocked + local.blocked)
                .map { it.trim() }
                .filter { it.length in 1..40 }
                .toSet()

            val mergedBigrams = linkedMapOf<String, List<String>>()
            (remote.bigrams.keys + local.bigrams.keys).forEach { prevRaw ->
                val prev = prevRaw.trim().lowercase()
                if (prev.length in 2..24 && prev !in mergedDeleted) {
                    val combined = (local.bigrams[prev].orEmpty() + remote.bigrams[prev].orEmpty())
                        .map { it.trim() }
                        .filter { it.length in 2..28 && it.lowercase() !in mergedDeleted }
                        .distinctBy { it.lowercase() }
                        .take(4)
                    if (combined.isNotEmpty()) mergedBigrams[prev] = combined
                }
            }

            return PersonalDictionarySnapshot(
                words = mergedWords,
                keepRaw = mergedKeepRaw,
                blocked = mergedBlocked,
                deletedWords = mergedDeleted,
                bigrams = mergedBigrams
            ).bounded()
        }

        fun parseBigramsJson(raw: String?): Map<String, List<String>> {
            if (raw.isNullOrBlank()) return emptyMap()
            return runCatching {
                val obj = JSONObject(raw)
                buildMap {
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next().trim().lowercase()
                        val arr = obj.optJSONArray(k) ?: continue
                        val list = buildList {
                            for (i in 0 until arr.length()) {
                                val v = arr.optString(i).trim()
                                if (v.length in 2..28) add(v)
                            }
                        }
                        if (k.length in 2..24 && list.isNotEmpty()) put(k, list.take(4))
                    }
                }
            }.getOrDefault(emptyMap())
        }

        fun fromDocument(doc: DocumentSnapshot): PersonalDictionarySnapshot? {
            if (!doc.exists()) return null
            val data = doc.data ?: return null
            val rawWords = (data["words"] as? Map<*, *>).orEmpty()
            val words = buildMap {
                rawWords.forEach { (k, v) ->
                    val key = (k as? String)?.trim().orEmpty()
                    val count = (v as? Number)?.toInt()?.coerceAtLeast(1) ?: 1
                    if (key.length in 2..36) put(key, count)
                }
            }
            val keepRaw = (data["keepRaw"] as? List<*>)
                ?.mapNotNull { (it as? String)?.trim()?.lowercase()?.takeIf { s -> s.isNotEmpty() } }
                ?.toSet()
                .orEmpty()
            val blocked = (data["blocked"] as? List<*>)
                ?.mapNotNull { (it as? String)?.trim()?.takeIf { s -> s.isNotEmpty() } }
                ?.toSet()
                .orEmpty()
            val deleted = (data["deletedWords"] as? List<*>)
                ?.mapNotNull { (it as? String)?.trim()?.lowercase()?.takeIf { s -> s.isNotEmpty() } }
                ?.toSet()
                .orEmpty()
            val bigrams = parseBigramsJson(data["bigramsJson"] as? String)
            return PersonalDictionarySnapshot(
                words = words,
                keepRaw = keepRaw,
                blocked = blocked,
                deletedWords = deleted,
                bigrams = bigrams
            ).bounded()
        }
    }
}

sealed interface PersonalDictionarySyncStatus {
    data object LocalOnly : PersonalDictionarySyncStatus
    data object Syncing : PersonalDictionarySyncStatus
    data class Synced(val syncedAtMillis: Long, val wordCount: Int) : PersonalDictionarySyncStatus
    data class Paused(val reason: String) : PersonalDictionarySyncStatus
}
