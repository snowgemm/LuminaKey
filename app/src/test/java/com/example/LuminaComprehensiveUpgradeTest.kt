package com.example

import com.example.ai.AiAssistAction
import com.example.ai.LuminaAiService
import com.example.data.ClipboardSmartChipType
import com.example.data.ClipboardSmartExtractor
import com.example.data.KeyboardFieldType
import com.example.data.LandscapeLayoutMode
import com.example.data.LanguageMode
import com.example.data.LegalPolicyRepository
import com.example.data.LocalKeyboardMirror
import com.example.engine.EmojiCatalog
import com.example.engine.HostLagCircuitBreaker
import com.example.engine.ImeIpcActor
import com.example.engine.QuantizedInt8LmScorer
import com.example.engine.VietnameseDictionary
import com.example.engine.WebSearchEngine
import com.example.ui.theme.AdaptiveKeyboardMetricsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.zip.GZIPInputStream

/**
 * Comprehensive JVM unit test suite verifying all 7 upgrade tracks:
 * 1. Host-lag isolation (ImeIpcActor alwaysAsync) + emoji suggestion precision (`trống` -> 🥁, `trong` != 🥁)
 * 2. Gboard-grade landscape adaptive keyboard metrics
 * 3. Emoji catalog & exact inline prediction
 * 4. AI fast-model routing
 * 5. Clean Vietnamese lexicon (zero Wikipedia/OCR junk), trigram LM scoring & VN bank OTP extraction with false-positive guards
 * 6. WebSearchEngine SSRF/scheme defense + HTML reader + UTF-16 surrogate-safe clipboard truncation
 * 7. 10-language offline legal policy documents (9 Privacy + 8 Terms each) & copy.md compliance
 */
class LuminaComprehensiveUpgradeTest {

    // ── Step 1: Lag isolation & suggestion accuracy ───────────────────────────

    @Test
    fun `ImeIpcActor alwaysAsync mode initializes without blocking`() {
        val breaker = HostLagCircuitBreaker(clock = { System.nanoTime() })
        val actor = ImeIpcActor(breaker, alwaysAsync = true)
        assertTrue("Expected alwaysAsync=true to isolate IME from slow host apps", actor.isAlwaysAsync)
        actor.shutdown()
    }

    @Test
    fun `VietnameseDictionary suggests drum emoji for trong-sac without false positive on trong`() {
        val withTone = VietnameseDictionary.getSuggestions(
            fullText = "",
            composingWord = "trống",
            shortcuts = emptyList(),
            languageMode = LanguageMode.VI_EN,
            autoSpellCheck = true
        )
        assertTrue("Expected 🥁 for 'trống', got $withTone", withTone.contains("🥁"))

        val withoutTone = VietnameseDictionary.getSuggestions(
            fullText = "",
            composingWord = "trong",
            shortcuts = emptyList(),
            languageMode = LanguageMode.VI_EN,
            autoSpellCheck = true
        )
        assertFalse("Expected NO 🥁 for 'trong', got $withoutTone", withoutTone.contains("🥁"))
    }

    // ── Step 2: Landscape Gboard metrics ──────────────────────────────────────

    @Test
    fun `AdaptiveKeyboardMetricsCalculator keeps landscape phone centered and compact`() {
        val metrics = AdaptiveKeyboardMetricsCalculator.compute(
            widthDp = 840f,
            viewportHeightDp = 390f,
            wantNumberRow = true,
            heightScale = 1.0f,
            rowGapDp = 3f,
            sideMarginDp = 8f,
            cutoutStartDp = 32f,
            cutoutEndDp = 0f,
            bottomPadDp = 4f,
            mode = LandscapeLayoutMode.FULL_WIDTH,
            splitGapDp = 0f
        )
        assertTrue("Content width ${metrics.contentWidthDp} should be <= 610dp on phone", metrics.contentWidthDp <= 610.5f)
        assertTrue("Key height ${metrics.keyHeightDp} should stay within comfortable bounds", metrics.keyHeightDp in 25f..36f)
        assertEquals("Symmetric centering insets expected", metrics.startInsetDp, metrics.endInsetDp, 0.5f)
    }

    // ── Step 3: Emoji inline prediction & search ──────────────────────────────

    @Test
    fun `EmojiCatalog predicts drum for trong-sac and ignores plain trong`() {
        assertEquals("🥁", EmojiCatalog.predictInlineEmoji("trống"))
        assertNull(EmojiCatalog.predictInlineEmoji("trong"))
        val searchHits = EmojiCatalog.search("trống")
        assertTrue("Expected 🥁 in EmojiCatalog.search('trống')", searchHits.contains("🥁"))
    }

    // ── Step 4: AI fast-model routing ─────────────────────────────────────────

    @Test
    fun `LuminaAiService routes short interactive actions to fast model`() {
        val ai = LuminaAiService()
        assertTrue(ai.shouldUseFastModel(AiAssistAction.SPELL_GRAMMAR_CHECK, 80))
        assertTrue(ai.shouldUseFastModel(AiAssistAction.TRANSLATE_BILINGUAL, 120))
        assertTrue(ai.shouldUseFastModel(AiAssistAction.REWRITE_CONCISE, 140))
        assertFalse(ai.shouldUseFastModel(AiAssistAction.ELABORATE, 600))
        assertFalse(ai.shouldUseFastModel(AiAssistAction.SPELL_GRAMMAR_CHECK, 400))
    }

    // ── Step 5: Clean lexicon, trigram context & smart OTP ────────────────────

    @Test
    fun `vi_lexicon asset is cleaned of foreign Wikipedia junk and retains Vietnamese vocabulary`() {
        val assetFile = findRepoFile("app/src/main/assets/dict/vi_lexicon.txt.gz")
        val words = GZIPInputStream(assetFile.inputStream()).bufferedReader(Charsets.UTF_8).use { reader ->
            reader.lineSequence().map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
        }
        assertTrue("Expected >= 80,000 clean Vietnamese entries, found ${words.size}", words.size >= 80_000)
        assertFalse("Foreign junk 'klosterberg' must be removed", "klosterberg" in words)
        assertFalse("Foreign junk 'mccloskey' must be removed", "mccloskey" in words)
        assertFalse("Foreign junk 'schlagsahne' must be removed", "schlagsahne" in words)
        assertTrue("Common Vietnamese word 'trống' must exist", "trống" in words)
        assertTrue("Common Vietnamese word 'cà phê' or 'phở' must exist", "phở" in words || "cà phê" in words)
    }

    @Test
    fun `QuantizedInt8LmScorer gives trigram bonus over bigram alone`() {
        val withTrigram = QuantizedInt8LmScorer.scoreCandidate(
            previousWord = "ơn",
            candidate = "bạn",
            languageMode = LanguageMode.VI_EN,
            previousPrevWord = "cảm"
        )
        val bigramOnly = QuantizedInt8LmScorer.scoreCandidate(
            previousWord = "ơn",
            candidate = "bạn",
            languageMode = LanguageMode.VI_EN,
            previousPrevWord = "randomxyz"
        )
        assertTrue("Expected trigram context ('cảm ơn bạn') to boost score ($withTrigram > $bigramOnly)", withTrigram > bigramOnly)
    }

    @Test
    fun `ClipboardSmartExtractor parses VN bank OTP SMS and rejects false positives`() {
        val vcbSms = "VCB: Ma OTP giao dich cua Quy khach la 482910. Co hieu luc trong 2 phut."
        val vcbChips = ClipboardSmartExtractor.extractSmartChips(vcbSms)
        assertEquals("482910", vcbChips.firstOrNull { it.type == ClipboardSmartChipType.OTP }?.pastePayload)

        val googleOtp = "G-739204 is your Google verification code."
        val googleChips = ClipboardSmartExtractor.extractSmartChips(googleOtp)
        assertEquals("739204", googleChips.firstOrNull { it.type == ClipboardSmartChipType.OTP }?.pastePayload)

        val spacedOtp = "Mã xác thực MoMo của bạn là 482 910, không chia sẻ cho ai."
        val spacedChips = ClipboardSmartExtractor.extractSmartChips(spacedOtp)
        assertEquals("482910", spacedChips.firstOrNull { it.type == ClipboardSmartChipType.OTP }?.pastePayload)

        // False positive guards: bank account number, money amount, calendar year, round number
        val bankTransfer = "Chuyen khoan 500,000 VND den STK 190362849201 tai TCB nam 2026"
        val bankChips = ClipboardSmartExtractor.extractSmartChips(bankTransfer)
        assertTrue("Must NOT extract OTP from money/account/year text: $bankChips", bankChips.none { it.type == ClipboardSmartChipType.OTP })

        val yearOnly = "2026"
        assertTrue("Calendar year 2026 must not trigger OTP", ClipboardSmartExtractor.extractSmartChips(yearOnly).none { it.type == ClipboardSmartChipType.OTP })

        val roundAmount = "10000"
        assertTrue("Round amount 10000 must not trigger OTP", ClipboardSmartExtractor.extractSmartChips(roundAmount).none { it.type == ClipboardSmartChipType.OTP })
    }

    @Test
    fun `ClipboardSmartExtractor prioritizes matching chip type for active editor field`() {
        val mixed = "Lien he support@example.com hoac https://example.com ma OTP 619284"
        val emailFirst = ClipboardSmartExtractor.extractSmartChips(mixed, KeyboardFieldType.EMAIL)
        assertEquals(ClipboardSmartChipType.EMAIL, emailFirst.firstOrNull()?.type)

        val urlFirst = ClipboardSmartExtractor.extractSmartChips(mixed, KeyboardFieldType.URI)
        assertEquals(ClipboardSmartChipType.URL, urlFirst.firstOrNull()?.type)

        val otpFirst = ClipboardSmartExtractor.extractSmartChips(mixed, KeyboardFieldType.NUMBER_PHONE)
        assertEquals(ClipboardSmartChipType.OTP, otpFirst.firstOrNull()?.type)
    }

    // ── Step 6: WebSearchEngine SSRF guard & UTF-16 safe truncation ───────────

    @Test
    fun `WebSearchEngine blocks non-http schemes and private network addresses`() {
        val blockedUrls = listOf(
            "file:///etc/passwd",
            "javascript:alert(1)",
            "content://sms/inbox",
            "http://127.0.0.1/admin",
            "http://localhost:8080/test",
            "http://192.168.1.1/",
            "http://10.0.0.1/internal",
            "http://169.254.169.254/latest/meta-data/",
            "http://[::1]/secret",
            "http://router.local/"
        )
        blockedUrls.forEach { url ->
            val result = WebSearchEngine.validateSafePublicUrl(url, resolveDns = false)
            assertTrue("Expected SSRF/scheme guard to block: $url", result.isFailure)
        }

        val allowed = WebSearchEngine.validateSafePublicUrl("https://vi.wikipedia.org/wiki/Hà_Nội", resolveDns = false)
        assertTrue("Expected public HTTPS URL to pass validation", allowed.isSuccess)
    }

    @Test
    fun `LocalKeyboardMirror safeTruncateUtf16 never splits emoji surrogate pairs`() {
        val prefix = "a".repeat(3999)
        val input = prefix + "🥁" + "tail" // 🥁 is a 2-char UTF-16 surrogate pair at indices 3999..4000
        val truncated = LocalKeyboardMirror.safeTruncateUtf16(input, 4000)
        assertEquals(3999, truncated.length)
        assertFalse("Last char must not be an unpaired high surrogate", Character.isHighSurrogate(truncated.last()))
    }

    // ── Step 7: 10-language offline legal docs & copy compliance ──────────────

    @Test
    fun `LegalPolicyRepository loads all 10 languages with 9 privacy and 8 terms clauses`() {
        val legalDir = findRepoFile("app/src/main/assets/legal")
        val expectedCodes = listOf("vi", "en", "ko", "ja", "zh", "ru", "th", "fr", "de", "es")
        assertEquals(expectedCodes, LegalPolicyRepository.SUPPORTED_LANGUAGES.map { it.code })

        for (code in expectedCodes) {
            val doc = LegalPolicyRepository.loadFromDirectoryForTest(legalDir, code)
            assertEquals(code, doc.languageCode)
            assertEquals(LegalPolicyRepository.CURRENT_LEGAL_POLICY_VERSION, doc.version)
            assertEquals("Expected 5 summary bullets in $code", 5, doc.popupSummaryBullets.size)
            assertEquals("Expected 9 privacy sections in $code", 9, doc.privacySections.size)
            assertEquals("Expected 8 terms sections in $code", 8, doc.termsSections.size)
            assertTrue("Agree button must not be blank in $code", doc.agreeButton.isNotBlank())
            assertTrue("Decline button must not be blank in $code", doc.declineButton.isNotBlank())
        }
    }

    @Test
    fun `LegalPolicyRepository resolves regional locales and falls back to English`() {
        assertEquals("vi", LegalPolicyRepository.resolveLanguageCode("vi-VN"))
        assertEquals("zh", LegalPolicyRepository.resolveLanguageCode("zh-TW"))
        assertEquals("ko", LegalPolicyRepository.resolveLanguageCode("ko_KR"))
        assertEquals("en", LegalPolicyRepository.resolveLanguageCode("pt-BR"))
        assertEquals("en", LegalPolicyRepository.resolveLanguageCode(null))
        assertEquals("en", LegalPolicyRepository.resolveLanguageCode(""))
    }

    @Test
    fun `Vietnamese legal document strictly obeys copy_md banned-word rules`() {
        val legalDir = findRepoFile("app/src/main/assets/legal")
        val viRaw = File(legalDir, "legal_vi.json").readText(Charsets.UTF_8)
        val bannedTokens = listOf(
            "Liquid Glass", "kính lỏng", "pha lê", "quang học", "siêu", "cực",
            "tuyệt đối", "chuẩn Gboard", "chuẩn Laban", "thông minh", "chuyên sâu",
            "Pro", "hệ sinh thái", "lá chắn", "1 chạm", "trải nghiệm", "tối ưu",
            "&", "•", "·", "!", "✨"
        )
        for (token in bannedTokens) {
            assertFalse(
                "legal_vi.json must not contain banned token '$token'",
                viRaw.contains(token, ignoreCase = true)
            )
        }
        assertNotNull(LegalPolicyRepository.parseJson(viRaw))
    }

    private fun findRepoFile(relativePath: String): File {
        val candidates = listOf(
            File(relativePath),
            File("..", relativePath),
            File(relativePath.removePrefix("app/"))
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Could not locate test fixture '$relativePath' from cwd=${File(".").absolutePath}")
    }
}
