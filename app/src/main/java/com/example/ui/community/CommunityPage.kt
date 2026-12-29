package com.example.ui.community

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CommunityThemeCategory
import com.example.data.community.CommunityLimits
import com.example.data.community.CommunityStats
import com.example.data.community.DownloadProgress
import com.example.data.community.SharedLook
import com.example.data.community.megabytes
import com.example.ui.components.SecondaryButton
import com.example.ui.components.PrimaryButton
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.LuminaTokens
import com.example.ui.PageNote
import com.example.ui.ThemeTileData
import com.example.ui.ThemeTileGrid
import com.example.viewmodel.CommunityState
import com.example.viewmodel.UseAs

/** Việc người dùng làm được trên trang Cộng đồng. */
internal data class CommunityActions(
    val select: (SharedLook) -> Unit,
    val use: (SharedLook, UseAs) -> Unit,
    val like: (SharedLook) -> Unit = {},
    val report: (SharedLook) -> Unit = {},
    val delete: (SharedLook) -> Unit = {},
    val cancel: () -> Unit = {},
    val retry: () -> Unit = {}
)

internal fun statsLine(stats: CommunityStats): String = listOfNotNull(
    stats.users?.let { "$it người dùng" },
    stats.activeToday?.let { "$it người trong 24 giờ qua" },
    stats.downloads?.let { "$it lượt tải" },
    stats.sharedBytes?.let { "${megabytes(it)} MB đã chia sẻ" }
).joinToString(", ")

internal fun countsLine(item: SharedLook): String = listOfNotNull(
    "${item.theme.downloadsCount} lượt tải",
    "${item.theme.likesCount} lượt thích",
    if (item.sizeBytes > 0) "${megabytes(item.sizeBytes.toLong())} MB" else null
).joinToString(", ")

/** Trang Cộng đồng, chỉ vẽ theo trạng thái nên chụp ảnh được mọi tình huống. */
@Composable
internal fun CommunityPageContent(
    configured: Boolean,
    signedIn: Boolean,
    myUid: String?,
    state: CommunityState,
    builtIn: List<SharedLook>,
    selectedId: String?,
    tokensOf: (SharedLook) -> LuminaTokens,
    actions: CommunityActions,
    isAdmin: Boolean = false
) {
    if (!configured) {
        PageNote(null, "Bản này chưa bật cộng đồng")
        return
    }
    val items = state.items + builtIn
    if (!signedIn) {
        PageNote(null, "Đăng nhập Google ở Trang chủ để xem và chia sẻ giao diện.")
    } else {
        val numbers = statsLine(state.stats)
        if (numbers.isNotEmpty()) PageNote(null, numbers)
        when {
            state.offline -> PageNote(null, "Đang mất mạng nên chưa tải được danh sách. Kéo xuống để thử lại.")
            state.loading && state.items.isEmpty() -> PageNote(null, "Đang tải danh sách…")
            state.loadFailed -> {
                PageNote(null, "Chưa tải được danh sách. Thử lại nhé.")
                SecondaryButton("Thử lại", actions.retry, Modifier.padding(horizontal = 20.dp))
            }
        }
    }
    ThemeTileGrid(items.map { item ->
        ThemeTileData(item.id, item.theme.name, tokensOf(item), item.id == selectedId) { actions.select(item) }
    })
    val current = items.firstOrNull { it.id == selectedId }
    if (current == null) PageNote(null, "Chạm một giao diện để xem thử trên bàn phím bên dưới.")
    else Detail(current, current in builtIn, myUid, isAdmin, state, actions)
}

@Composable
private fun Detail(item: SharedLook, builtIn: Boolean, myUid: String?, isAdmin: Boolean, state: CommunityState, actions: CommunityActions) {
    val tokens = LocalLumina.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp).testTag("community_detail"), Arrangement.spacedBy(8.dp)) {
        Text(item.theme.name, style = MaterialTheme.typography.titleMedium, color = tokens.ink)
        if (item.theme.description.isNotBlank()) Text(item.theme.description, style = MaterialTheme.typography.bodyMedium, color = tokens.ink2)
        val category = CommunityThemeCategory.fromRaw(item.theme.category).displayLabel
        Text(
            if (builtIn) "Có sẵn từ LuminaKey" else "${item.theme.authorName} chia sẻ, kiểu $category",
            style = MaterialTheme.typography.bodySmall, color = tokens.ink2
        )
        if (!builtIn) Text(countsLine(item), style = MaterialTheme.typography.bodySmall, color = tokens.ink2)
        if (item.photoParts > 0 && state.previewPhotos[item.id].isNullOrBlank()) {
            Text("Đang tải ảnh nền xem trước…", style = MaterialTheme.typography.bodySmall, color = tokens.ink2)
        }
        if (item.hidden) Text("Đang bị ẩn vì có ${CommunityLimits.HIDE_AT_REPORTS} người báo cáo.", style = MaterialTheme.typography.bodySmall, color = tokens.ink)

        if (state.downloading == item.id) {
            Downloading(state.progress, actions.cancel)
        } else {
            val idle = state.downloading == null
            PrimaryButton("Dùng cả bộ", { actions.use(item, UseAs.ALL) }, Modifier.fillMaxWidth(), enabled = idle)
            SecondaryButton("Chỉ lấy màu và phím", { actions.use(item, UseAs.COLORS) }, Modifier.fillMaxWidth(), enabled = idle)
            SecondaryButton("Sửa tiếp", { actions.use(item, UseAs.EDIT) }, Modifier.fillMaxWidth(), enabled = idle)
        }
        if (!builtIn) {
            val liked = item.id in state.liked
            SecondaryButton(if (liked) "Bỏ thích" else "Thích", { actions.like(item) }, Modifier.fillMaxWidth())
            if (item.theme.authorUid == myUid || isAdmin) {
                SecondaryButton("Gỡ khỏi cộng đồng", { actions.delete(item) }, Modifier.fillMaxWidth().testTag("community_delete_button"))
            } else {
                SecondaryButton("Báo cáo", { actions.report(item) }, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun Downloading(progress: DownloadProgress?, onCancel: () -> Unit) {
    val tokens = LocalLumina.current
    val text = when {
        progress == null -> "Đang tải…"
        progress.waiting -> "Đang chờ mạng"
        else -> "Đang tải ${progress.percent}%, ${megabytes(progress.done.toLong())} / ${megabytes(progress.total.toLong())} MB"
    }
    Text(text, style = MaterialTheme.typography.bodyMedium, color = tokens.ink)
    LinearProgressIndicator(progress = { (progress?.percent ?: 0) / 100f }, modifier = Modifier.fillMaxWidth())
    SecondaryButton("Hủy tải", onCancel, Modifier.fillMaxWidth())
}
