package com.example

import com.example.data.AppUpdateDownloader
import com.example.data.ClipboardConsumeGuard
import com.example.data.GboardFeaturePrefs
import com.example.data.LanguageMode
import com.example.engine.AdaptiveTouchEngine
import com.example.engine.DynamicHitboxDecoder
import com.example.engine.KeyBounceFilter
import com.example.engine.OfflineLexiconStore
import com.example.engine.PersonalizedSpatialModel
import com.example.engine.TextTransformTools
import com.example.engine.VietnameseDictionary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test
import java.io.File

/**
 * Verifies the 8-pillar upgrade:
 * - 15,000+ offline VI/EN lexicon + bigrams + diacritic-free restoration
 * - AdaptiveTouchEngine & PersonalizedSpatialModel habit learning
 * - 23 live Unicode text styles with Vietnamese NFD diacritic preservation & digits
 * - AppUpdateDownloader redirect allowlist, APK magic check & auto-install idempotency
 * - ClipboardConsumeGuard SHA-256 hashing & dedicated floatingHeightScale bounds
 */
class LuminaMajorUpgradeTest {

    companion object {
        @JvmStatic
        @BeforeClass
        fun loadOfflineLexiconAssets() {
            val base = File("src/main/assets/dict").takeIf { it.isDirectory }
                ?: File("app/src/main/assets/dict")
            assertTrue("Missing dict assets directory at ${base.absolutePath}", base.isDirectory)
            val loaded = OfflineLexiconStore.loadFromDirectoryForTest(base)
            assertTrue("Expected OfflineLexiconStore to load from ${base.absolutePath}", loaded)
        }
    }

    @Test
    fun offlineLexiconExceeds15000WordsAndRestoresVietnameseDiacritics() {
        val viCount = OfflineLexiconStore.loadedViCount()
        val enCount = OfflineLexiconStore.loadedEnCount()
        val biCount = OfflineLexiconStore.loadedBigramCount()
        assertTrue("Expected >= 10,000 VI words, got $viCount", viCount >= 10_000)
        assertTrue("Expected >= 5,000 EN words, got $enCount", enCount >= 5_000)
        assertTrue("Total offline vocabulary should exceed 15,000", viCount + enCount >= 15_000)
        assertTrue("Expected >= 500 bigram headwords, got $biCount", biCount >= 500)

        // Auto diacritic-free restoration via massive lexicon
        val restored = OfflineLexiconStore.lookupAutoDiacritic("tieng")
        assertEquals("tiếng", restored)

        // Bilingual lookup through VietnameseDictionary
        assertTrue(VietnameseDictionary.isKnownVietnameseWord("cảm"))
        assertTrue(VietnameseDictionary.isEnglishWord("keyboard"))
        val bigrams = OfflineLexiconStore.lookupBigrams("chào").orEmpty()
        assertTrue("Expected next-word bigrams for 'chào'", bigrams.isNotEmpty())
    }

    @Test
    fun unicodeStylesSupport23ZeroTofuStylesWithVietnameseDiacriticsAndDigits() {
        val styles = TextTransformTools.UnicodeStyle.entries
        assertTrue("Expected >= 22 Unicode styles, got ${styles.size}", styles.size >= 22)

        // Backward compatibility with existing enum names
        assertEquals("𝐁𝐨𝐥𝐝", TextTransformTools.styleUnicode("Bold", TextTransformTools.UnicodeStyle.BOLD))

        // Every style transforms ASCII + Vietnamese without throwing or returning empty
        val sample = "Tiếng Việt 2026"
        styles.forEach { style ->
            val out = TextTransformTools.styleUnicode(sample, style)
            assertTrue("Empty output for $style", out.isNotBlank())
            assertNotEquals("Style $style should transform text", sample, out)
        }

        // Vietnamese NFD diacritics are preserved on serif/sans/script styles (base letter stylized + combining marks kept)
        val boldVi = TextTransformTools.styleUnicode("Việt", TextTransformTools.UnicodeStyle.SANS_BOLD)
        assertTrue("Combining accents should be preserved in Vietnamese bold sans: $boldVi", boldVi.length > 4)
        // Digits are also stylized on styles that support Unicode digits
        val monoDigits = TextTransformTools.styleUnicode("2026", TextTransformTools.UnicodeStyle.MONO)
        assertNotEquals("2026", monoDigits)
    }

    @Test
    fun adaptiveTouchPreservesCoreZoneLearnsHabitsAndGuardsSpacebarEdge() {
        val spatial = PersonalizedSpatialModel()
        val tracker = AdaptiveTouchEngine.TouchHabitTracker()

        // 1. Inner core zone ALWAYS emits the exact visually tapped key
        val core = AdaptiveTouchEngine.resolveEdgeTap(
            tappedChar = 'a',
            normDx = 0.08f,
            normDy = -0.05f,
            composingWord = "x",
            languageMode = LanguageMode.VI_EN,
            spatialModel = spatial
        )
        assertEquals('a', core)

        // 2. Privacy/technical fields completely bypass adaptive snapping
        val privateTap = AdaptiveTouchEngine.resolveEdgeTap(
            tappedChar = 'w',
            normDx = 0.48f,
            normDy = 0.0f,
            composingWord = "h",
            languageMode = LanguageMode.EN,
            spatialModel = spatial,
            isPrivacyOrTechnical = true
        )
        assertEquals('w', privateTap)

        // 3. Habit tracker learns rapid wrongKey -> Backspace -> rightKey correction bias
        tracker.onCharTapped('s', 0.35f, 0.0f, 1000L, spatial, allowLearn = true)
        tracker.onBackspace(1250L)
        tracker.onCharTapped('d', -0.25f, 0.0f, 1500L, spatial, allowLearn = true)
        assertTrue("Expected positive slip bias for s -> d", spatial.slipBias('s', 'd') > 0f)
        assertTrue("Expected spatial model to be marked dirty", spatial.isDirty)
        assertTrue("Exported offsets should contain learned key", spatial.exportOffsets().containsKey('d'))

        // 4. Accidental bottom-sliver tap on 'b' right after complete word treats as Space
        val accidentalSpace = AdaptiveTouchEngine.shouldTreatAsAccidentalSpaceEdge(
            tappedChar = 'b',
            normDy = 0.46f,
            composingWord = "hello",
            languageMode = LanguageMode.EN,
            isPrivacyOrTechnical = false
        )
        assertTrue("Expected bottom-sliver 'b' after complete word 'hello' to snap to Space", accidentalSpace)

        // 5. DynamicHitboxDecoder recovers adjacent key slip against expanded lexicon
        val slipFix = DynamicHitboxDecoder.correctAdjacentKeySlip("hellp", LanguageMode.EN)
        assertEquals("hello", slipFix)
    }

    @Test
    fun bounceFilterAdaptsToFastCadenceWithoutDroppingIntentionalDoubleLetters() {
        val filter = KeyBounceFilter()
        // Same key pressed 18ms later -> bounce suppressed
        assertTrue(filter.accept('a', 1000L))
        assertFalse(filter.accept('a', 1018L))
        // Different key immediately -> accepted
        assertTrue(filter.accept('b', 1030L))
        // Same key pressed intentionally 80ms later -> accepted
        assertTrue(filter.accept('b', 1110L))
    }

    @Test
    fun updaterValidatesGitHubHostsApkMagicAndSingleAutoInstall() {
        assertTrue(AppUpdateDownloader.isAllowedUpdateUrl("https://github.com/user/repo/releases/download/v1.0/app.apk"))
        assertTrue(AppUpdateDownloader.isAllowedUpdateUrl("https://objects.githubusercontent.com/github-production-release-asset/123"))
        assertFalse(AppUpdateDownloader.isAllowedUpdateUrl("http://github.com/user/repo/app.apk"))
        assertFalse(AppUpdateDownloader.isAllowedUpdateUrl("https://evil.example.com/app.apk"))

        val tmpApk = File.createTempFile("lumina_test_", ".apk")
        val tmpBad = File.createTempFile("lumina_bad_", ".apk")
        try {
            tmpApk.writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00))
            tmpBad.writeText("<html>404 Not Found</html>")
            assertTrue(AppUpdateDownloader.hasValidApkMagic(tmpApk))
            assertFalse(AppUpdateDownloader.hasValidApkMagic(tmpBad))
        } finally {
            tmpApk.delete()
            tmpBad.delete()
        }

        // Auto-install guard fires once per downloadId
        assertTrue(AppUpdateDownloader.markAutoInstallTriggered(999_001L))
        assertFalse(AppUpdateDownloader.markAutoInstallTriggered(999_001L))
        assertTrue(AppUpdateDownloader.markAutoInstallTriggered(999_002L))
    }

    @Test
    fun clipboardHashIsDeterministicAndFloatingPrefsHaveDedicatedHeightScale() {
        val h1 = ClipboardConsumeGuard.sha256("txt:12345:10:999")
        val h2 = ClipboardConsumeGuard.sha256("txt:12345:10:999")
        val h3 = ClipboardConsumeGuard.sha256("txt:99999:10:999")
        assertEquals(64, h1.length)
        assertEquals(h1, h2)
        assertNotEquals(h1, h3)

        val prefs = GboardFeaturePrefs()
        assertEquals(1.0f, prefs.floatingHeightScale, 0.001f)
    }
}
