package com.example

import com.example.ui.theme.LuminaThemes
import org.robolectric.RuntimeEnvironment

/** Giải mã sẵn ảnh nền để ảnh chụp không dính lúc đang tải. */
internal fun warmPhotos(vararg widths: Int, ids: List<String> = LuminaThemes.all.map { it.id }) {
    val app = RuntimeEnvironment.getApplication()
    ids.forEach { id -> widths.forEach { width -> LuminaThemes.byId(id).tokens.photo?.decode(app, width) } }
}
