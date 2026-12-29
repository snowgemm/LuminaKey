package com.example

import com.example.data.DictionaryPackManager
import com.example.engine.AbbreviationEngine
import com.example.engine.ExpressionMediaCache
import com.example.engine.InlineMicroTools
import com.example.engine.KeyboardLanguage
import com.example.engine.TextTransformTools
import com.example.ime.ImeWindowGuards
import com.example.viewmodel.KeyboardPanelMode
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Bộ kiểm thử đơn vị tổng hợp cho các nâng cấp lõi của LuminaKey:
 * - Bảo vệ vòng đời IME (không chặn xoay/video, không nuốt Back, không nhảy chiều cao, chống rò Autofill)
 * - Động cơ viết tắt đa ngữ cảnh 10 ngôn ngữ
 * - Tiện ích tính tiền VND & chèn ngày giờ tức thì
 * - Bộ phân tích gói từ điển 2 tầng tải về máy
 * - Hệ Biểu cảm (Google Emoji Kitchen 2 chiều, Noto GIF, cầu nối tâm trạng) & Biến đổi chữ tiếng Việt
 */
class LuminaUpgradeVerificationTest {

    @Test
    fun imeWindowGuardsProtectRotationBackAutofillAndPanelStability() {
        // Khi bàn phím đang ẩn -> tuyệt đối không nuốt nút Back và phải xóa gesture exclusion
        assertFalse(ImeWindowGuards.shouldConsumeBackKey(isInputViewShown = false, isWindowVisible = false, panelMode = KeyboardPanelMode.CLIPBOARD))
        assertFalse(ImeWindowGuards.shouldConsumeBackKey(isInputViewShown = true, isWindowVisible = false, panelMode = KeyboardPanelMode.TOOLS_GRID))
        assertTrue(ImeWindowGuards.shouldConsumeBackKey(isInputViewShown = true, isWindowVisible = true, panelMode = KeyboardPanelMode.EMOJI))
        assertFalse(ImeWindowGuards.shouldConsumeBackKey(isInputViewShown = true, isWindowVisible = true, panelMode = KeyboardPanelMode.NONE))

        assertTrue(ImeWindowGuards.shouldClearGestureExclusion(isWindowVisible = false, isPreviewBed = false))
        assertTrue(ImeWindowGuards.shouldClearGestureExclusion(isWindowVisible = true, isPreviewBed = true))
        assertFalse(ImeWindowGuards.shouldClearGestureExclusion(isWindowVisible = true, isPreviewBed = false))

        // Chống rò rỉ Inline Autofill khi người dùng đã chuyển sang ô nhập khác
        assertTrue(ImeWindowGuards.shouldApplyInlineAutofill(requestGeneration = 7L, currentGeneration = 7L))
        assertFalse(ImeWindowGuards.shouldApplyInlineAutofill(requestGeneration = 6L, currentGeneration = 7L))

        // Chặn tọa độ chọn âm từ WebView / game
        assertTrue(ImeWindowGuards.isSelectionValid(0, 0))
        assertTrue(ImeWindowGuards.isSelectionValid(4, 10))
        assertFalse(ImeWindowGuards.isSelectionValid(-1, 5))
        assertFalse(ImeWindowGuards.isSelectionValid(3, -1))

        // Đóng mọi bảng mở rộng khi ẩn bàn phím
        assertTrue(ImeWindowGuards.shouldResetPanelOnFinishInputView(KeyboardPanelMode.TRANSLATE))
        assertFalse(ImeWindowGuards.shouldResetPanelOnFinishInputView(KeyboardPanelMode.NONE))

        // Không ghi clipboard khi bàn phím ẩn hoặc đang ở ô mật khẩu/ẩn danh
        assertTrue(ImeWindowGuards.shouldHandleClipboardCallback(true, true, true, false))
        assertFalse(ImeWindowGuards.shouldHandleClipboardCallback(false, true, true, false))
        assertFalse(ImeWindowGuards.shouldHandleClipboardCallback(true, false, true, false))
        assertFalse(ImeWindowGuards.shouldHandleClipboardCallback(true, true, true, true))

        // Chiều cao panel ổn định 0dp nhảy
        assertEquals(240f, ImeWindowGuards.computeStableFullPanelHeightDp(keepStrip = true, stripHeightDp = 42f, measuredGridHeightDp = 240f), 0.01f)
        assertEquals(282f, ImeWindowGuards.computeStableFullPanelHeightDp(keepStrip = false, stripHeightDp = 42f, measuredGridHeightDp = 240f), 0.01f)
    }

    @Test
    fun abbreviationEngineResolvesVietnameseContextAndTenLanguages() {
        // Đa nghĩa tiếng Việt theo từ liền trước
        val loveCk = AbbreviationEngine.expandCandidates("ck", "yêu", KeyboardLanguage.VI)
        assertEquals("chồng", loveCk.first())

        val transferCk = AbbreviationEngine.expandCandidates("ck", "đã", KeyboardLanguage.VI)
        assertEquals("chuyển khoản", transferCk.first())

        val homeworkBt = AbbreviationEngine.expandCandidates("bt", "làm", KeyboardLanguage.VI)
        assertEquals("bài tập", homeworkBt.first())

        val dontKnowBt = AbbreviationEngine.expandCandidates("bt", "không", KeyboardLanguage.VI)
        assertEquals("biết", dontKnowBt.first())

        val askAddressDc = AbbreviationEngine.expandCandidates("dc", "xin", KeyboardLanguage.VI)
        assertEquals("địa chỉ", askAddressDc.first())

        val okDc = AbbreviationEngine.expandCandidates("dc", "có", KeyboardLanguage.VI)
        assertEquals("được", okDc.first())

        // Tiếng Anh + 8 ngôn ngữ khác
        assertTrue(AbbreviationEngine.expandCandidates("brb", null, KeyboardLanguage.EN).contains("be right back"))
        assertTrue(AbbreviationEngine.expandCandidates("ㄱㅅ", null, KeyboardLanguage.KO).contains("감사합니다"))
        assertTrue(AbbreviationEngine.expandCandidates("nh", null, KeyboardLanguage.ZH).contains("你好"))
        assertTrue(AbbreviationEngine.expandCandidates("おつ", null, KeyboardLanguage.JA).contains("お疲れ様です"))
        assertTrue(AbbreviationEngine.expandCandidates("bjr", null, KeyboardLanguage.FR).contains("bonjour"))
        assertTrue(AbbreviationEngine.expandCandidates("lg", null, KeyboardLanguage.DE).contains("Liebe Grüße"))
        assertTrue(AbbreviationEngine.expandCandidates("xq", null, KeyboardLanguage.ES).contains("porque"))
        assertTrue(AbbreviationEngine.expandCandidates("спс", null, KeyboardLanguage.RU).contains("спасибо"))
        assertTrue(AbbreviationEngine.expandCandidates("555", null, KeyboardLanguage.TH).contains("ฮ่าๆๆ"))

        assertTrue(AbbreviationEngine.totalBuiltInCount() >= 250)
    }

    @Test
    fun inlineMicroToolsCalculatesVndAndResolvesDateTimeTokens() {
        assertEquals("375.000đ", InlineMicroTools.evaluateVndExpression("125k*3="))
        assertEquals("500.000đ", InlineMicroTools.evaluateVndExpression("1.5tr/3="))
        assertEquals("75.000đ", InlineMicroTools.evaluateVndExpression("50k+25k="))
        assertEquals("42", InlineMicroTools.evaluateVndExpression("6*7="))
        assertNull(InlineMicroTools.evaluateVndExpression("10/0="))
        assertNull(InlineMicroTools.evaluateVndExpression("hello"))

        val fixedCal = Calendar.getInstance().apply {
            set(2026, Calendar.MAY, 15, 9, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val nowMs = fixedCal.timeInMillis
        assertEquals("15/05/2026", InlineMicroTools.resolveDateTimeToken("homnay", nowMs))
        assertEquals("16/05/2026", InlineMicroTools.resolveDateTimeToken("ngaymai", nowMs))
        assertEquals("14/05/2026", InlineMicroTools.resolveDateTimeToken("homqua", nowMs))
        assertEquals("09:30", InlineMicroTools.resolveDateTimeToken("baygio", nowMs))
        assertTrue(InlineMicroTools.resolveDateTimeToken("thumay", nowMs).orEmpty().endsWith("15/05/2026"))
    }

    @Test
    fun dictionaryPackManagerParsesCompactPackFormat() {
        val raw = """
            # Gói thử nghiệm
            abbr:kbt=không biết|không bình thường
            bi:xin=chào|lỗi|cảm ơn
            chương trình
            ứng dụng
        """.trimIndent()
        val parsed = DictionaryPackManager.parsePackText(raw)
        assertEquals(listOf("chương trình", "ứng dụng"), parsed.words)
        assertEquals(listOf("không biết", "không bình thường"), parsed.abbreviations["kbt"])
        assertEquals(listOf("chào", "lỗi", "cảm ơn"), parsed.bigrams["xin"])
        assertTrue(DictionaryPackManager.defaultCatalog.size >= 12)
    }

    @Test
    fun expressionMediaCacheAndTextTransformToolsWorkAccurately() {
        val urls = ExpressionMediaCache.buildKitchenCandidateUrls("😂", "🔥", "20201001")
        assertTrue(urls.size >= 2)
        assertTrue(urls[0].contains("u1f602/u1f602_u1f525.png"))
        assertTrue(urls[1].contains("u1f525/u1f525_u1f602.png"))

        val moodPairs = ExpressionMediaCache.moodPairsForWord("cháy")
        assertTrue(moodPairs.isNotEmpty())
        assertEquals("🔥", moodPairs.first().right)

        val gifs = ExpressionMediaCache.searchAnimatedGifs("cười")
        assertTrue(gifs.isNotEmpty())
        assertNotNull(gifs.firstOrNull { it.id == "joy" })

        // Xoay vòng HOA/thường giữ chuẩn chữ đ/Đ và dấu tiếng Việt
        assertEquals("Việt Nam Đẹp", TextTransformTools.cycleVietnameseCase("việt nam đẹp"))
        assertEquals("VIỆT NAM ĐẸP", TextTransformTools.cycleVietnameseCase("Việt Nam Đẹp"))
        assertEquals("việt nam đẹp", TextTransformTools.cycleVietnameseCase("VIỆT NAM ĐẸP"))

        assertEquals("\"xin chào\"", TextTransformTools.wrapText("xin chào", TextTransformTools.WrapPair.QUOTES))
        assertEquals("(abc)", TextTransformTools.wrapText("abc", TextTransformTools.WrapPair.PARENS))
        assertEquals("𝐁𝐨𝐥𝐝", TextTransformTools.styleUnicode("Bold", TextTransformTools.UnicodeStyle.BOLD))
        assertEquals(3 to 12, TextTransformTools.countWordsAndChars("xin chào bạn"))
    }
}
