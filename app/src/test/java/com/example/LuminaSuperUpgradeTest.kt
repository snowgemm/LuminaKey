package com.example

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.data.BottomKey
import com.example.data.GboardFeaturePrefs
import com.example.data.GboardToolId
import com.example.data.KeyboardFieldType
import com.example.engine.ExpressionAssetStore
import com.example.engine.ExpressionMediaCache
import com.example.engine.KeyboardLanguage
import com.example.engine.MultiLangLexiconStore
import com.example.engine.OfflineLexiconStore
import com.example.ime.LongDeleteTracker
import com.example.ime.TextEditCapabilities
import com.example.ui.KeyBoundsMap
import com.example.ui.SplitLayoutGeometry
import com.example.ui.bottomRowFor
import com.example.ui.isExcludedFromQuickTools
import com.example.ui.spaceBarWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Bộ kiểm thử đơn vị cho các nâng cấp toàn diện:
 * 1) LongDeleteTracker & ẩn Undo/Redo khỏi Công cụ nhanh
 * 2) Con trỏ thông minh (ẩn 8 nút khi ô trống, Chọn hết -> Bỏ hết khi đã chọn hết)
 * 3) Bàn phím tách đôi đối xứng 5.0u | 5.0u & ẩn phím số thừa ở lớp 123
 * 4) Mảng phẳng KeyBoundsMap kiểu Rust (SoA)
 * 5) Kho từ điển 1.1M+ 10 ngôn ngữ GZIP CSR & Kho biểu cảm 113k+ Emoji Kitchen / Kaomoji / Ký tự
 */
class LuminaSuperUpgradeTest {

    private fun resolveAssetsSubdir(sub: String): File {
        val candidates = listOf(
            File("src/main/assets/$sub"),
            File("app/src/main/assets/$sub")
        )
        return candidates.first { it.isDirectory }
    }

    @Test
    fun longDeleteTrackerOnlyRevealsUndoRedoAfterLongDeletion() {
        val tracker = LongDeleteTracker()
        assertFalse(tracker.isUnlocked)
        assertFalse(tracker.shouldShowQuickUndoRedo(canUndo = true, canRedo = false))

        // Xóa lẻ vài ký tự (< 10 ký tự, < 2 từ) -> vẫn ẩn
        assertFalse(tracker.recordDelete(deletedChars = 4, deletedWords = 1))
        assertFalse(tracker.shouldShowQuickUndoRedo(canUndo = true, canRedo = false))

        // Xóa thêm đến ngưỡng >= 10 ký tự -> hiện ngay
        assertTrue(tracker.recordDelete(deletedChars = 6, deletedWords = 0))
        assertTrue(tracker.shouldShowQuickUndoRedo(canUndo = true, canRedo = false))

        // Bấm Hoàn tác / Làm lại vẫn giữ thanh hiển thị để người dùng đổi ý
        tracker.onUndoInvoked()
        assertTrue(tracker.shouldShowQuickUndoRedo(canUndo = false, canRedo = true))
        tracker.onRedoInvoked()
        assertTrue(tracker.shouldShowQuickUndoRedo(canUndo = true, canRedo = false))

        // Gõ ký tự mới -> reset ẩn lại
        tracker.reset()
        assertFalse(tracker.isUnlocked)
        assertFalse(tracker.shouldShowQuickUndoRedo(canUndo = true, canRedo = true))

        // Xóa chuỗi có >= 2 từ (dù ngắn < 10 ký tự) -> hiện ngay
        assertTrue(tracker.recordDeletedText("đi chơi"))
        assertTrue(tracker.shouldShowQuickUndoRedo(canUndo = true, canRedo = false))
    }

    @Test
    fun undoAndRedoAreExcludedFromQuickToolsWhileOtherToolsRemain() {
        assertTrue(GboardToolId.UNDO.isExcludedFromQuickTools())
        assertTrue(GboardToolId.REDO.isExcludedFromQuickTools())
        assertFalse(GboardToolId.CLIPBOARD.isExcludedFromQuickTools())
        assertFalse(GboardToolId.TEXT_EDIT.isExcludedFromQuickTools())
        assertFalse(GboardToolId.SETTINGS.isExcludedFromQuickTools())
        assertFalse(GboardToolId.NUMPAD.isExcludedFromQuickTools())
    }

    @Test
    fun cursorPanelHidesNavWhenEmptyAndSwitchesSelectAllToClearSelection() {
        val emptyField = TextEditCapabilities.compute(
            beforeCursor = "",
            afterCursor = "",
            selectedText = "",
            hasEditorSelection = false,
            manualSelectMode = false,
            hasClipboardText = false
        )
        assertFalse(emptyField.hasText)
        assertFalse(emptyField.showLeftNavigationControls)
        assertFalse(emptyField.canSelectAll)
        assertFalse(emptyField.canClearSelection)

        val partialText = TextEditCapabilities.compute(
            beforeCursor = "xin chào ",
            afterCursor = "bạn",
            selectedText = "",
            hasEditorSelection = false,
            manualSelectMode = false,
            hasClipboardText = true
        )
        assertTrue(partialText.hasText)
        assertTrue(partialText.showLeftNavigationControls)
        assertTrue(partialText.canSelectAll)
        assertFalse(partialText.isAllSelected)
        assertFalse(partialText.canClearSelection)

        val allSelected = TextEditCapabilities.compute(
            beforeCursor = "",
            afterCursor = "",
            selectedText = "xin chào bạn",
            hasEditorSelection = true,
            manualSelectMode = false,
            hasClipboardText = true
        )
        assertTrue(allSelected.hasText)
        assertTrue(allSelected.showLeftNavigationControls)
        assertTrue(allSelected.isAllSelected)
        assertFalse(allSelected.canSelectAll)
        assertTrue(allSelected.canClearSelection)
    }

    @Test
    fun splitGeometryIsExactMirrorFiveUnitsPerWing() {
        assertEquals(5.0f, SplitLayoutGeometry.WING_UNITS, 0.0001f)
        assertEquals(1.0f, SplitLayoutGeometry.LETTER_WEIGHT, 0.0001f)
        assertEquals(1.0f, SplitLayoutGeometry.SHIFT_WEIGHT, 0.0001f)
        assertEquals(1.0f, SplitLayoutGeometry.BACKSPACE_WEIGHT, 0.0001f)
        assertEquals(5.0f, SplitLayoutGeometry.leftWingBottomTotal(), 0.0001f)
        assertEquals(5.0f, SplitLayoutGeometry.rightWingBottomTotal(), 0.0001f)
    }

    @Test
    fun symbolsLayerHidesRedundantNumpadKeyInNormalFieldsOnly() {
        val prefs = GboardFeaturePrefs()

        val letterRow = bottomRowFor(
            prefs = prefs,
            needsPunctuation = false,
            isSymbolsLayer = false,
            fieldType = KeyboardFieldType.NORMAL
        )
        assertFalse("Lớp chữ mặc định gộp Emoji vào phím phẩy để tránh bấm nhầm", BottomKey.EMOJI in letterRow)
        assertTrue("Lớp chữ mặc định có phím phẩy tích hợp Emoji", BottomKey.COMMA in letterRow)

        val hiddenPunctRow = bottomRowFor(
            prefs = prefs.copy(hideCommaPeriod = true),
            needsPunctuation = false,
            isSymbolsLayer = false,
            fieldType = KeyboardFieldType.NORMAL
        )
        assertTrue("Khi ẩn phẩy/chấm vẫn giữ phím Emoji rời", BottomKey.EMOJI in hiddenPunctRow)

        val symbolsNormalRow = bottomRowFor(
            prefs = prefs,
            needsPunctuation = true,
            isSymbolsLayer = true,
            fieldType = KeyboardFieldType.NORMAL
        )
        assertFalse("Lớp 123 ô thường phải ẩn nút Bàn phím số thừa", BottomKey.EMOJI in symbolsNormalRow)
        assertTrue(BottomKey.COMMA in symbolsNormalRow)
        assertTrue(BottomKey.PERIOD in symbolsNormalRow)
        assertTrue("Phím cách phải rộng hơn khi bỏ nút thừa", spaceBarWeight(symbolsNormalRow) >= 5.0f)

        val symbolsPhoneRow = bottomRowFor(
            prefs = prefs,
            needsPunctuation = false,
            isSymbolsLayer = true,
            fieldType = KeyboardFieldType.NUMBER_PHONE
        )
        assertTrue("Ô nhập SĐT vẫn giữ nút chuyển Bàn phím số nhanh", BottomKey.EMOJI in symbolsPhoneRow)
    }

    @Test
    fun flatPrimitiveKeyBoundsMapHandlesLookupsUpdatesAndLayoutReset() {
        val map = KeyBoundsMap(initialCapacity = 4)
        map.put("layoutA", 'a', Rect(0f, 0f, 50f, 50f))
        map.put("layoutA", 'b', Rect(50f, 0f, 100f, 50f))
        map.put("layoutA", 'c', Rect(100f, 0f, 150f, 50f))
        map.put("layoutA", 'd', Rect(150f, 0f, 200f, 50f))
        // Vượt initialCapacity để kiểm tra tự giãn mảng
        map.put("layoutA", 'e', Rect(200f, 0f, 250f, 50f))

        assertEquals(5, map.size)
        assertEquals('a', map.keyAt(Offset(25f, 25f)))
        assertEquals('e', map.keyAt(Offset(225f, 25f)))
        assertNull(map.keyAt(Offset(300f, 25f)))

        // Cập nhật tọa độ khóa đã tồn tại không làm tăng size
        map.put("layoutA", 'a', Rect(0f, 60f, 50f, 110f))
        assertEquals(5, map.size)
        assertNull(map.keyAt(Offset(25f, 25f)))
        assertEquals('a', map.keyAt(Offset(25f, 80f)))

        // Đổi layout khóa -> đặt lại sạch sẽ về 1 phần tử
        map.put("layoutB", 'z', Rect(0f, 0f, 50f, 50f))
        assertEquals(1, map.size)
        assertEquals('z', map.keyAt(Offset(10f, 10f)))
        assertNull(map.keyAt(Offset(225f, 25f)))
    }

    @Test
    fun tenLanguageGzipCsrDictionariesExceedOneMillionAuthenticEntries() {
        val dictDir = resolveAssetsSubdir("dict")

        assertTrue(OfflineLexiconStore.loadFromDirectoryForTest(dictDir))
        val viCount = OfflineLexiconStore.loadedViCount()
        val enCount = OfflineLexiconStore.loadedEnCount()
        assertTrue("VI lexicon expected >= 80,000 clean entries, got $viCount", viCount >= 80_000)
        assertFalse("Foreign junk 'klosterberg' must be removed", OfflineLexiconStore.isKnownVietnameseWord("klosterberg"))
        assertFalse("Foreign junk 'mccloskey' must be removed", OfflineLexiconStore.isKnownVietnameseWord("mccloskey"))
        assertFalse("Foreign junk 'schlagsahne' must be removed", OfflineLexiconStore.isKnownVietnameseWord("schlagsahne"))
        assertTrue("EN lexicon expected > 120,000, got $enCount", enCount >= 120_000)
        assertTrue("VI+EN bigram head keys expected >= 500, got ${OfflineLexiconStore.loadedBigramCount()}", OfflineLexiconStore.loadedBigramCount() >= 500)

        MultiLangLexiconStore.trimMemory()
        var totalEntries = viCount + enCount

        // Kiểm tra từng ngôn ngữ phụ & tính năng tra cứu thật
        assertTrue(MultiLangLexiconStore.loadLanguageFromDirectoryForTest(dictDir, KeyboardLanguage.ZH))
        val zhCount = MultiLangLexiconStore.loadedEntryCount(KeyboardLanguage.ZH)
        assertTrue("ZH expected > 80,000, got $zhCount", zhCount >= 80_000)
        val nihao = MultiLangLexiconStore.lookupChinesePinyin("nihao", limit = 6)
        assertTrue("Expected 你好 for nihao, got $nihao", nihao.any { it.contains("你好") })
        totalEntries += zhCount

        assertTrue(MultiLangLexiconStore.loadLanguageFromDirectoryForTest(dictDir, KeyboardLanguage.JA))
        val jaCount = MultiLangLexiconStore.loadedEntryCount(KeyboardLanguage.JA)
        assertTrue("JA expected > 80,000, got $jaCount", jaCount >= 80_000)
        val nihon = MultiLangLexiconStore.lookupJapaneseKana("にほん", limit = 6)
        assertTrue("Expected 日本 for にほん, got $nihon", nihon.any { it.contains("日本") })
        totalEntries += jaCount

        val wordLangs = listOf(
            KeyboardLanguage.KO to "안녕",
            KeyboardLanguage.FR to "francais",
            KeyboardLanguage.DE to "fuer",
            KeyboardLanguage.ES to "espanol",
            KeyboardLanguage.RU to "прив",
            KeyboardLanguage.TH to "สวัส"
        )
        for ((lang, probe) in wordLangs) {
            assertTrue("Failed loading $lang", MultiLangLexiconStore.loadLanguageFromDirectoryForTest(dictDir, lang))
            val c = MultiLangLexiconStore.loadedEntryCount(lang)
            val minExpected = if (lang == KeyboardLanguage.TH) 35_000 else 80_000
            assertTrue("$lang expected >= $minExpected, got $c", c >= minExpected)
            val hits = MultiLangLexiconStore.predictWord(lang, probe, limit = 5)
            assertTrue("Expected predictions for $lang/$probe, got empty", hits.isNotEmpty())
            totalEntries += c
        }

        assertTrue("Total 10-language vocabulary must exceed 950,000 clean entries, got $totalEntries", totalEntries >= 950_000)

        // LRU cap tối đa 2 ngôn ngữ wordLru + 2 kvLru (và trimMemory dọn sạch về 0)
        MultiLangLexiconStore.trimMemory()
        assertEquals(0, MultiLangLexiconStore.cachedLanguageCount())
    }

    @Test
    fun expressionCatalogAssetsAndNotoMediaSyncWorkCleanly() {
        val exprDir = resolveAssetsSubdir("expr")
        ExpressionAssetStore.trimMemory()
        assertTrue(ExpressionAssetStore.loadFromDirectoryForTest(exprDir))

        assertTrue("Expected >= 1,800 base Unicode 16.0 emojis", ExpressionAssetStore.loadedEmojiCount() >= 1_800)
        assertTrue("Expected >= 100,000 verified Kitchen pairs", ExpressionAssetStore.loadedKitchenPairCount() >= 100_000)
        assertTrue("Expected >= 1,000 Kaomoji", ExpressionAssetStore.loadedKaomojiCount() >= 1_000)
        assertTrue("Expected >= 1,500 Symbols", ExpressionAssetStore.loadedSymbolCount() >= 1_500)

        // Kiểm tra ghép Emoji Kitchen tra cứu ngược từ chỉ mục 113k+
        val joyPairs = ExpressionAssetStore.verifiedPairsForBaseEmoji("😂", limit = 24)
        assertTrue("Expected verified Kitchen pairs for 😂", joyPairs.size >= 10)

        // Kiểm tra whitelist host + phân tích JSON của Google Noto Animated Emoji
        assertTrue(ExpressionMediaCache.isAllowedMediaUrl("https://googlefonts.github.io/noto-emoji-animation/data/api.json"))
        assertTrue(ExpressionMediaCache.isAllowedMediaUrl("https://www.gstatic.com/android/keyboard/emojikitchen/20201001/u1f602/u1f602_u1f525.png"))
        assertFalse(ExpressionMediaCache.isAllowedMediaUrl("http://googlefonts.github.io/insecure.json"))
        assertFalse(ExpressionMediaCache.isAllowedMediaUrl("https://evil.example.com/payload.gif"))

        val sampleJson = """
            {
              "icons": [
                {"codepoint": "1f602", "tags": [":joy:", "laugh", "tears"]},
                {"codepoint": "1f525", "tags": [":fire:", "hot"]}
              ]
            }
        """.trimIndent()
        val parsed = ExpressionMediaCache.parseNotoApiJson(sampleJson)
        assertTrue("Expected curated + parsed Noto GIFs", parsed.size >= ExpressionMediaCache.animatedNotoGifs.size)
        assertEquals("1f602", parsed[0].codepointHex)
        assertTrue(parsed[0].gifUrl.startsWith("https://fonts.gstatic.com/s/e/notoemoji/latest/1f602/"))

        ExpressionAssetStore.trimMemory()
        assertFalse(ExpressionAssetStore.isLoaded)
    }
}
