package com.example.ui.community

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CuratedCommunityThemes
import com.example.data.community.SharedLook
import com.example.data.currentFirebaseUser
import com.example.ui.DockedPage
import com.example.ui.KeyboardLook
import com.example.ui.KeyboardPreview
import com.example.ui.docked
import com.example.ui.theme.LuminaTokens
import com.example.viewmodel.LuminaViewModel
import com.example.viewmodel.UseAs
import com.example.data.KeyboardSettings
import com.example.data.GboardFeaturePrefs

/** Giao diện được chia sẻ, mặc lên [base]. Bản đăng từ app cũ chỉ có màu và kiểu phím. */
internal fun KeyboardLook.withShared(item: SharedLook, photoPath: String = ""): KeyboardLook {
    val saved = item.saved(photoPath)
    val next = if (saved != null) withSaved(saved) else withCommunity(item.theme)
    return KeyboardLook(next.applyTo(KeyboardSettings()), next.applyTo(GboardFeaturePrefs()).copy(activeCommunityThemeId = item.id))
}

@Composable
internal fun CommunityDockedPage(
    viewModel: LuminaViewModel,
    look: KeyboardLook,
    tokensOf: (KeyboardLook) -> LuminaTokens,
    onBack: () -> Unit,
    modifier: Modifier,
    onUse: (KeyboardLook, UseAs) -> Unit
) {
    val context = LocalContext.current
    val community = remember(viewModel) { viewModel.community(context) }
    val state by community.state.collectAsStateWithLifecycle()
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var preview by remember { mutableStateOf<KeyboardLook?>(null) }
    val builtIn = remember { CuratedCommunityThemes.featured.map { SharedLook(it) } }
    LaunchedEffect(Unit) { community.refresh() }

    val allItems = state.items + builtIn
    val selectedItem = allItems.firstOrNull { it.id == selected }
    val selectedCachedPhoto = selectedItem?.let { state.previewPhotos[it.id].orEmpty() }.orEmpty()
    val shown = when {
        selectedItem != null -> look.withShared(selectedItem, selectedCachedPhoto)
        preview != null -> preview!!
        else -> look
    }
    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val prefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAppAdmin.collectAsStateWithLifecycle()
    DockedPage(
        "Cộng đồng", onBack, {},
        { KeyboardPreview(shown.applyTo(settings).docked(), shown.applyTo(prefs).docked(), it) },
        modifier, refreshing = state.loading, onRefresh = if (community.configured) community::refresh else null
    ) {
        CommunityPageContent(
            community.configured, currentFirebaseUser() != null, community.uid, state, builtIn, selected,
            tokensOf = { item -> tokensOf(look.withShared(item, state.previewPhotos[item.id].orEmpty())) },
            actions = CommunityActions(
                select = { item ->
                    selected = item.id
                    preview = look.withShared(item, state.previewPhotos[item.id].orEmpty())
                    if (item !in builtIn) community.open(item)
                },
                use = { item, how ->
                    val apply = { path: String ->
                        val shared = look.withShared(item, path)
                        val next = if (how == UseAs.COLORS) look.withColorsAndKeys(shared) else shared
                        preview = next
                        onUse(next, how)
                    }
                    // Chỉ lấy màu và phím thì không cần tải ảnh.
                    if (item in builtIn || how == UseAs.COLORS || item.photoParts == 0) apply("")
                    else community.download(item, apply)
                },
                like = community::toggleLike,
                report = community::report,
                delete = { community.delete(it); selected = null; preview = null },
                cancel = community::cancelDownload,
                retry = community::refresh
            ),
            isAdmin = isAdmin
        )
    }
}
