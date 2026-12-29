package com.example

import android.graphics.Paint
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyFill
import com.example.data.KeyFontStyle
import com.example.data.KeyOutline
import com.example.data.KeyboardSettings
import com.example.data.LookPrefs
import com.example.data.Palettes
import com.example.data.PhotoPixels
import com.example.ui.KeyboardLook
import com.example.ui.KeyboardPreview
import com.example.ui.options.GAP_SIZES
import com.example.ui.theme.LuminaThemes
import com.example.ui.theme.LuminaTokens
import com.example.ui.theme.MIN_TEXT_CONTRAST
import com.example.ui.theme.contrast
import com.example.ui.theme.files
import com.example.ui.theme.keyboardBands
import com.example.ui.theme.onBed
import com.example.ui.theme.photoCrop
import com.example.ui.theme.photoShade
import com.example.ui.theme.resolveKeyboardTokens
import com.example.ui.theme.shadeColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 144 kiểu phím, 120 bảng màu và mọi font: vẽ được, và chữ luôn đọc được. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-notnight-mdpi")
class LookRenderTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val app get() = RuntimeEnvironment.getApplication()
    private val plain = KeyboardLook(KeyboardSettings(), GboardFeaturePrefs())

    private val looks144: List<Pair<String, GboardFeaturePrefs>> = KeyOutline.entries.flatMap { shape ->
        KeyFill.entries.flatMap { fill ->
            GAP_SIZES.map { (id, _, gap) ->
                "$shape $fill $id" to GboardFeaturePrefs(
                    keyGapDp = gap.first, keyVerticalGapDp = gap.second, look = LookPrefs(keyOutline = shape.name, keyFill = fill.name)
                )
            }
        }
    }

    private fun readable(name: String, t: LuminaTokens, bed: Color) {
        val key = if (t.keyBackground) t.key.compositeOver(bed) else bed
        val fn = if (t.keyBackground) t.fnKey.compositeOver(bed) else bed
        val panel = t.onBed()
        listOf(
            Triple("chữ trên phím", t.ink, key), Triple("chữ trên phím chức năng", t.fnInk, fn), Triple("hàng số", t.bareInk, bed),
            Triple("gợi ý", t.stripInk, if (t.strip.alpha > 0f) t.strip else bed),
            Triple("Enter", if (t.style.enterBackground) t.onAccent else t.bareInk, if (t.style.enterBackground) t.accent else bed),
            Triple("bảng công cụ", panel.ink, panel.key.compositeOver(bed)), Triple("chữ trong bảng", panel.ink, bed)
        ).forEach { (what, ink, back) ->
            val got = contrast(ink, back)
            assertTrue("$name, $what: %.2f".format(got), got >= MIN_TEXT_CONTRAST - 0.01f)
        }
    }

    /** Nền thật sự thấy sau chữ: màu phẳng, hoặc ảnh đơn sắc đã phủ đúng như lúc vẽ. */
    private fun readableEverywhere(name: String, tokens: LuminaTokens) {
        val photo = tokens.photo ?: return readable(name, tokens, tokens.bed)
        listOf(Color.White, Color(0xFFFFF176), Color.Gray, Color(0xFF2E5B3A), Color.Black).forEach { shade ->
            val pixels = PhotoPixels(8, 8, IntArray(64) { shade.toArgb() })
            val size = Size(360f, 300f)
            listOf(keyboardBands(tokens, size, 190f, false), keyboardBands(tokens, size, 0f, true)).forEachIndexed { i, bands ->
                photoShade(pixels, photoCrop(8, 8, 360f, 300f, 0.5f, 1f), tokens, photo.scrimTop, photo.scrimBottom, bands).forEach { (at, alpha) ->
                    val bed = shadeColor(tokens).copy(alpha = alpha).compositeOver(shade)
                    val panel = tokens.onBed()
                    val pairs = when {
                        i == 1 -> listOf(panel.ink to panel.key.compositeOver(bed), panel.ink to bed)
                        at < (1f - 190f / 300f) || !tokens.keyBackground -> listOf(tokens.bareInk to bed)
                        else -> listOf(tokens.ink to tokens.key.compositeOver(bed), tokens.fnInk to tokens.fnKey.compositeOver(bed))
                    }
                    pairs.forEach { (ink, back) ->
                        val got = contrast(ink, back)
                        assertTrue("$name trên ảnh $shade, bảng ${i == 1}, tại $at: %.2f".format(got), got >= MIN_TEXT_CONTRAST - 0.01f)
                    }
                }
            }
        }
    }

    @Test
    fun everyKeyLookIsReadableOnEveryTheme() {
        assertEquals(144, looks144.size)
        val flats = Palettes.load(app).filterIndexed { i, _ -> i % 17 == 0 }.map { plain.withPalette(it) }
        val photos = LuminaThemes.all.map { plain.withRow(it) }
        (flats + photos).forEach { base ->
            looks144.forEach { (name, prefs) ->
                val worn = base.p.copy(look = base.p.look.copy(keyOutline = prefs.look.keyOutline, keyFill = prefs.look.keyFill))
                readableEverywhere("$name ${base.s.selectedPresetId}", resolveKeyboardTokens(base.s, worn, false))
            }
        }
    }

    @Test
    fun everyPaletteIsReadableAndKeptAsMade() {
        val all = Palettes.load(app)
        assertEquals(120, all.size)
        assertEquals(12, all.map { it.group }.distinct().size)
        all.forEach { palette ->
            val look = plain.withPalette(palette)
            val tokens = resolveKeyboardTokens(look.s, look.p, false)
            readable(palette.id, tokens, tokens.bed)
            fun hex(c: Color) = "#%06X".format(0xFFFFFF and c.toArgb())
            assertEquals(palette.id, listOf(palette.bed, palette.key, palette.accent, palette.ink, palette.onAccent).map { it.uppercase() },
                listOf(tokens.bed, tokens.key, tokens.accent, tokens.ink, tokens.onAccent).map(::hex))
            assertTrue(look.wears(palette))
        }
    }

    /** Màu nào cho phần nào cũng vẫn đọc được, trừ khi người dùng tắt công tắc giữ chữ dễ đọc. */
    @Test
    fun anyColourOnAnyPartStaysReadable() {
        val colours = listOf("#FFFFFF", "#000000", "#808080", "#FFD600", "#1A3FC4", "#C2185B")
        val bases = listOf(plain, plain.withRow(LuminaThemes.byId("b_hong")), plain.withPalette(Palettes.load(app).first()), plain.withPalette(Palettes.load(app).first { it.dark }))
        for (base in bases) for (key in colours) for (fn in colours) for (ink in colours) for (opacity in listOf(-1f, 0f, 0.3f, 0.7f, 1f)) {
            val look = base.p.look.copy(keyHex = key, fnHex = fn, inkHex = ink, stripHex = key, enterHex = fn, onEnterHex = ink, keyOpacity = opacity)
            readableEverywhere("$key $fn $ink $opacity ${base.s.selectedPresetId}", resolveKeyboardTokens(base.s, base.p.copy(look = look), false))
        }
        val raw = plain.p.copy(look = LookPrefs(keyHex = "#FFFFFF", inkHex = "#FFFFFF", keepReadable = false))
        assertEquals(Color.White, resolveKeyboardTokens(plain.s, raw, false).ink)
    }

    @Test
    fun allLooksAndPalettesDrawOnTheRealKeyboard() {
        var look by mutableStateOf(plain)
        rule.setContent { KeyboardPreview(look.s, look.p, 0.dp) }
        val seen = HashSet<Int>()
        val palettes = Palettes.load(app)
        fun draw(next: KeyboardLook): Int {
            look = next
            rule.waitForIdle()
            val shot = screenshot(rule.activity)
            return IntArray(shot.width * shot.height).also { shot.getPixels(it, 0, shot.width, 0, 0, shot.width, shot.height) }.contentHashCode()
        }
        looks144.forEach { (name, prefs) ->
            val base = plain.withPalette(palettes[40])
            val worn = KeyboardLook(base.s, base.p.copy(keyGapDp = prefs.keyGapDp, keyVerticalGapDp = prefs.keyVerticalGapDp, look = base.p.look.copy(keyOutline = prefs.look.keyOutline, keyFill = prefs.look.keyFill)))
            assertTrue("$name trông giống hệt một kiểu khác", seen.add(draw(worn)) || name.startsWith("ROUND TEXT") || " TEXT_ONLY " in name)
        }
        palettes.forEach { draw(plain.withPalette(it)) }
    }

    @Test
    fun everyFontHasEveryVietnameseLetter() {
        val wanted = "ẤẰỄỘỮỲĐấằễộữỳđ" + "àáảãạăắằẳẵặâấầẩẫậèéẻẽẹêếềểễệìíỉĩịòóỏõọôốồổỗộơớờởỡợùúủũụưứừửữựỳýỷỹỵ".let { it + it.uppercase() }
        val paint = Paint()
        var files = 0
        KeyFontStyle.entries.forEach { style ->
            style.files().forEach { file ->
                paint.typeface = ResourcesCompat.getFont(app, file)
                // Chữ thiếu trong font sẽ mượn của font máy, nên đọc thẳng bảng chữ trong tệp.
                val covered = FontCoverage.read(app.resources.openRawResource(file).use { it.readBytes() })
                assertEquals("$style thiếu chữ", emptyList<Char>(), wanted.filter { it.code !in covered }.toList())
                wanted.forEach { assertTrue("$style $it", paint.hasGlyph(it.toString())) }
                files++
            }
        }
        assertEquals(31, KeyFontStyle.entries.count { it.files().isNotEmpty() })
        assertTrue(files >= 55)
    }

    @Test
    fun oldFontNamesFindTheirRealFont() {
        assertEquals(
            listOf(KeyFontStyle.QUICKSAND, KeyFontStyle.COMFORTAA, KeyFontStyle.MANROPE, KeyFontStyle.PLUS_JAKARTA_SANS, KeyFontStyle.PLAYFAIR_DISPLAY, KeyFontStyle.BE_VIETNAM),
            listOf("QUICKSAND", "COMFORTAA", "MANROPE", "PLUS_JAKARTA", "PLAYFAIR", "không có").map { KeyFontStyle.fromRaw(it) }
        )
    }
}

/** Đọc bảng cmap của tệp ttf: các mã chữ mà font tự có hình. */
private object FontCoverage {
    fun read(b: ByteArray): Set<Int> {
        fun u16(at: Int) = (b[at].toInt() and 255 shl 8) or (b[at + 1].toInt() and 255)
        fun u32(at: Int) = (u16(at) shl 16) or u16(at + 2)
        val cmap = (0 until u16(4)).map { 12 + it * 16 }.first { String(b, it, 4) == "cmap" }.let { u32(it + 8) }
        val out = HashSet<Int>()
        (0 until u16(cmap + 2)).map { cmap + u32(cmap + 4 + it * 8 + 4) }.distinct().forEach { t ->
            when (u16(t)) {
                12 -> repeat(u32(t + 12)) { g ->
                    val at = t + 16 + g * 12
                    for (c in u32(at)..u32(at + 4)) if (u32(at + 8) + c - u32(at) != 0) out.add(c)
                }
                4 -> {
                    val n = u16(t + 6) / 2
                    repeat(n) { s ->
                        val end = u16(t + 14 + s * 2)
                        val start = u16(t + 16 + n * 2 + s * 2)
                        val delta = u16(t + 16 + n * 4 + s * 2)
                        val at = t + 16 + n * 6 + s * 2
                        val offset = u16(at)
                        for (c in start..end) if (c != 0xFFFF) {
                            val glyph = if (offset == 0) c + delta else u16(at + offset + (c - start) * 2).let { if (it == 0) 0 else it + delta }
                            if (glyph and 0xFFFF != 0) out.add(c)
                        }
                    }
                }
            }
        }
        return out
    }
}
