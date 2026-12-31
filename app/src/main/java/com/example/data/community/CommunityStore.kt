package com.example.data.community

import com.example.data.CommunityTheme
import com.example.data.PlainFailure
import com.google.firebase.Timestamp
import com.google.firebase.firestore.AggregateField
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.util.Date

/** Những gì màn hình cộng đồng cần từ máy chủ. Tách ra để thử được bằng bản giả. */
interface CommunityStore {
    val uid: String?
    suspend fun list(): List<SharedLook>
    suspend fun stats(): CommunityStats
    suspend fun markActive()
    suspend fun liked(id: String): Boolean
    suspend fun publish(theme: CommunityTheme, look: String, photo: ByteArray?): String
    suspend fun photoPart(id: String, index: Int): ByteArray
    suspend fun countDownload(id: String)
    suspend fun setLike(id: String, liked: Boolean)
    suspend fun report(id: String)
    suspend fun delete(item: SharedLook)
}

class FirestoreCommunityStore(
    private val db: FirebaseFirestore,
    private val isAdmin: () -> Boolean,
    private val getLastActiveMs: (String) -> Long,
    private val setLastActiveMs: (String, Long) -> Unit,
    private val currentUid: () -> String?
) : CommunityStore {
    constructor(db: FirebaseFirestore, currentUid: () -> String?) : this(
        db = db,
        isAdmin = { false },
        getLastActiveMs = { 0L },
        setLastActiveMs = { _, _ -> },
        currentUid = currentUid
    )

    override val uid: String? get() = currentUid()
    private val themes get() = db.collection("communityThemes")
    private fun me() = uid ?: throw PlainFailure("Đăng nhập Google để dùng cộng đồng.")
    private fun marker(id: String, kind: String) = themes.document(id).collection(kind).document(me())
    private fun part(id: String, index: Int) = db.collection("communityPhotos").document(id).collection("parts").document("$index")

    @Volatile
    private var cachedList: List<SharedLook>? = null

    @Volatile
    private var cachedListAtMs: Long = 0L

    @Volatile
    private var cachedListUid: String? = null

    private val likedCacheLock = Any()
    private var likedCacheUid: String? = null
    private val likedCache = mutableMapOf<String, Boolean>()

    private fun invalidateListCache() {
        cachedList = null
        cachedListAtMs = 0L
    }

    private fun cachedLikeFor(userId: String, themeId: String): Boolean? = synchronized(likedCacheLock) {
        if (likedCacheUid != userId) {
            likedCache.clear()
            likedCacheUid = userId
            return null
        }
        likedCache[themeId]
    }

    private fun putCachedLike(userId: String, themeId: String, liked: Boolean) = synchronized(likedCacheLock) {
        if (likedCacheUid != userId) {
            likedCache.clear()
            likedCacheUid = userId
        }
        likedCache[themeId] = liked
    }

    override suspend fun list(): List<SharedLook> {
        val mine = uid
        val admin = isAdmin()
        val nowMs = System.currentTimeMillis()
        val cached = cachedList
        if (cached != null && cachedListUid == mine && nowMs - cachedListAtMs < LIST_CACHE_TTL_MS) {
            return cached
        }
        val fresh = themes.orderBy("createdAt", Query.Direction.DESCENDING).limit(CommunityLimits.PAGE)
            .get(Source.SERVER).await()
            .documents.mapNotNull { read(it) }
            .filter { !it.hidden || it.theme.authorUid == mine || admin }
        cachedList = fresh
        cachedListUid = mine
        cachedListAtMs = nowMs
        return fresh
    }

    private fun read(doc: DocumentSnapshot): SharedLook? = runCatching {
        val theme = doc.toObject(CommunityTheme::class.java) ?: return null
        SharedLook(
            theme = theme,
            look = doc.getString("look").orEmpty(),
            photoBytes = (doc.getLong("photoBytes") ?: 0L).toInt().coerceIn(0, CommunityLimits.PHOTO_BYTES),
            photoParts = (doc.getLong("photoParts") ?: 0L).toInt().coerceIn(0, CommunityLimits.MAX_PARTS),
            sizeBytes = (doc.getLong("sizeBytes") ?: 0L).toInt().coerceAtLeast(0),
            reports = doc.getLong("reportsCount") ?: 0L
        )
    }.getOrNull()

    private suspend fun <T> readable(block: suspend () -> T): T? = try {
        withTimeout(TIMEOUT) { block() }
    } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
        null
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    override suspend fun stats(): CommunityStats = coroutineScope {
        val admin = isAdmin()
        val users = db.collection("communityUsers")
        val since = Timestamp(Date(System.currentTimeMillis() - DAY))
        val usersDeferred = if (admin) {
            async { readable { users.count().get(AggregateSource.SERVER).await().count } }
        } else null
        val activeDeferred = if (admin) {
            async { readable { users.whereGreaterThan("lastActive", since).count().get(AggregateSource.SERVER).await().count } }
        } else null
        // Gộp tổng lượt tải và tổng dung lượng vào 1 truy vấn aggregate duy nhất để giảm nửa số lượt đọc.
        val downloadsField = AggregateField.sum("downloadsCount")
        val sizeBytesField = AggregateField.sum("sizeBytes")
        val themeSumsDeferred = async {
            readable {
                val snap = themes.aggregate(downloadsField, sizeBytesField)
                    .get(AggregateSource.SERVER).await()
                snap.getLong(downloadsField) to snap.getLong(sizeBytesField)
            }
        }
        val sums = themeSumsDeferred.await()
        CommunityStats(
            users = usersDeferred?.await(),
            activeToday = activeDeferred?.await(),
            downloads = sums?.first,
            sharedBytes = sums?.second
        )
    }

    /** Ghi "đang dùng" nhiều nhất một lần mỗi ngày (kiểm tra cache cục bộ trước để tránh đọc thừa). */
    override suspend fun markActive() {
        val userId = me()
        val nowMs = System.currentTimeMillis()
        if (nowMs - getLastActiveMs(userId) < ACTIVE_EVERY) return
        val doc = db.collection("communityUsers").document(userId)
        val seen = doc.get(Source.SERVER).await()
        val now = FieldValue.serverTimestamp()
        if (!seen.exists()) {
            doc.set(mapOf("joinedAt" to now, "lastActive" to now)).await()
            setLastActiveMs(userId, nowMs)
        } else {
            val serverLastMs = seen.getTimestamp("lastActive")?.toDate()?.time ?: 0L
            if (nowMs - serverLastMs > ACTIVE_EVERY) {
                doc.update("lastActive", now).await()
                setLastActiveMs(userId, nowMs)
            } else {
                setLastActiveMs(userId, serverLastMs)
            }
        }
    }

    override suspend fun liked(id: String): Boolean {
        val userId = me()
        cachedLikeFor(userId, id)?.let { return it }
        val isLiked = marker(id, "likes").get(Source.SERVER).await().exists()
        putCachedLike(userId, id, isLiked)
        return isLiked
    }

    override suspend fun publish(theme: CommunityTheme, look: String, photo: ByteArray?): String {
        val author = me()
        val doc = themes.document()
        val parts = photo?.let { bytes -> (0 until bytes.size step CommunityLimits.PART_BYTES).map { bytes.copyOfRange(it, minOf(it + CommunityLimits.PART_BYTES, bytes.size)) } }.orEmpty()
        val now = FieldValue.serverTimestamp()
        val batch = db.batch()
        batch.set(
            doc, mapOf(
                "authorUid" to author, "authorName" to theme.authorName, "name" to theme.name, "description" to theme.description,
                "category" to theme.category, "accentHex" to theme.accentHex, "tintHex" to theme.tintHex,
                "keyFillHex" to theme.keyFillHex, "keyTextHex" to theme.keyTextHex, "glassOpacity" to theme.glassOpacity,
                "glassBlurDp" to theme.glassBlurDp, "darkSurface" to theme.darkSurface, "keyShapeStyle" to theme.keyShapeStyle,
                "keyMaterialStyle" to theme.keyMaterialStyle, "keyFontStyle" to theme.keyFontStyle,
                "wallpaperPresetId" to theme.wallpaperPresetId, "likesCount" to 0L, "downloadsCount" to 0L,
                "createdAt" to now, "updatedAt" to now,
                "look" to look, "photoBytes" to (photo?.size ?: 0), "photoParts" to parts.size,
                "sizeBytes" to look.toByteArray().size + (photo?.size ?: 0), "reportsCount" to 0L
            )
        )
        parts.forEachIndexed { i, bytes -> batch.set(part(doc.id, i), mapOf("data" to Blob.fromBytes(bytes))) }
        withTimeout(PUBLISH_TIMEOUT) { batch.commit().await() }
        invalidateListCache()
        return doc.id
    }

    /** Ảnh giao diện cộng đồng là bất biến: ưu tiên cache đĩa Firestore trước khi tải từ mạng. */
    override suspend fun photoPart(id: String, index: Int): ByteArray {
        val docRef = part(id, index)
        val cachedBytes = runCatching { docRef.get(Source.CACHE).await().getBlob("data")?.toBytes() }.getOrNull()
        if (cachedBytes != null) return cachedBytes
        return docRef.get(Source.SERVER).await().getBlob("data")?.toBytes()
            ?: throw PlainFailure("Giao diện này đã bị gỡ.")
    }

    /** Mỗi người tính một lượt: đã có dấu thì thôi. */
    override suspend fun countDownload(id: String) {
        val mark = marker(id, "downloads")
        if (mark.get(Source.SERVER).await().exists()) return
        db.batch()
            .set(mark, mapOf("at" to FieldValue.serverTimestamp()))
            .update(themes.document(id), "downloadsCount", FieldValue.increment(1))
            .commit().await()
    }

    override suspend fun setLike(id: String, liked: Boolean) {
        val userId = me()
        val mark = marker(id, "likes")
        if (mark.get(Source.SERVER).await().exists() == liked) {
            putCachedLike(userId, id, liked)
            return
        }
        val batch = db.batch()
        if (liked) batch.set(mark, mapOf("at" to FieldValue.serverTimestamp())) else batch.delete(mark)
        batch.update(themes.document(id), "likesCount", FieldValue.increment(if (liked) 1L else -1L))
        withTimeout(TIMEOUT) { batch.commit().await() }
        putCachedLike(userId, id, liked)
        invalidateListCache()
    }

    override suspend fun report(id: String) {
        val mark = marker(id, "reports")
        if (mark.get(Source.SERVER).await().exists()) return
        val batch = db.batch()
            .set(mark, mapOf("at" to FieldValue.serverTimestamp()))
            .update(themes.document(id), "reportsCount", FieldValue.increment(1))
        withTimeout(TIMEOUT) { batch.commit().await() }
        invalidateListCache()
    }

    override suspend fun delete(item: SharedLook) {
        val batch = db.batch()
        repeat(item.photoParts) { batch.delete(part(item.id, it)) }
        batch.delete(themes.document(item.id))
        withTimeout(TIMEOUT) { batch.commit().await() }
        invalidateListCache()
    }

    private companion object {
        const val TIMEOUT = 15_000L
        const val PUBLISH_TIMEOUT = 60_000L
        const val DAY = 24 * 60 * 60 * 1000L
        const val ACTIVE_EVERY = 21 * 60 * 60 * 1000L
        const val LIST_CACHE_TTL_MS = 3L * 60L * 1000L
    }
}
