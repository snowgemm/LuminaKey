package com.example

import com.example.data.LanguageMode
import com.example.engine.ChinesePinyinEngine
import com.example.engine.Hangul2BeolsikEngine
import com.example.engine.JapaneseRomajiEngine
import com.example.engine.KeyboardLanguage
import com.example.engine.MultiLangLexiconStore
import com.example.engine.ThaiInputEngine
import com.example.engine.VietnameseDictionary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MultilingualAccuracy2027Test {

    private fun dictDir(): File {
        val candidates = listOf(
            File("src/main/assets/dict"),
            File("app/src/main/assets/dict")
        )
        return candidates.firstOrNull { it.isDirectory }
            ?: error("Could not locate assets/dict directory")
    }

    private fun typeJapanese(romaji: String, katakana: Boolean = false): String {
        var cur = ""
        for (c in romaji) {
            cur = JapaneseRomajiEngine.processChar(cur, c, katakanaMode = katakana)
        }
        return JapaneseRomajiEngine.flushTrailingN(cur, katakanaMode = katakana)
    }

    @Test
    fun englishContractionsAndPronounCapitalizationWork() {
        assertEquals("don't", VietnameseDictionary.suggestAutoCorrection("dont", LanguageMode.EN))
        assertEquals("I'm", VietnameseDictionary.suggestAutoCorrection("im", LanguageMode.EN))
        assertEquals("can't", VietnameseDictionary.suggestAutoCorrection("cant", LanguageMode.EN))
        assertEquals("won't", VietnameseDictionary.suggestAutoCorrection("wont", LanguageMode.EN))
        assertEquals("you're", VietnameseDictionary.suggestAutoCorrection("youre", LanguageMode.EN))
        assertEquals("I", VietnameseDictionary.suggestAutoCorrection("i", LanguageMode.EN))
        assertEquals("don't", VietnameseDictionary.suggestAutoCorrection("dont", LanguageMode.VI_EN))
        assertEquals("không", VietnameseDictionary.suggestAutoCorrection("khoong", LanguageMode.VI_EN))
        assertEquals("được", VietnameseDictionary.suggestAutoCorrection("duowcj", LanguageMode.VI_EN))
        assertEquals("người", VietnameseDictionary.suggestAutoCorrection("nguoiw", LanguageMode.VI_EN))
    }

    @Test
    fun chineseApostropheJianpinAndDpSegmentationWork() {
        assertTrue(MultiLangLexiconStore.loadLanguageFromDirectoryForTest(dictDir(), KeyboardLanguage.ZH))

        // Apostrophe separator: xi'an -> 西安, fan'gan -> 反感
        val xian = ChinesePinyinEngine.getCandidates("xi'an")
        assertTrue("Expected 西安 for xi'an, got $xian", "西安" in xian)
        val fangan = ChinesePinyinEngine.getCandidates("fan'gan")
        assertTrue("Expected 反感 for fan'gan, got $fangan", "反感" in fangan)

        // Jianpin shorthand
        assertTrue("你好" in ChinesePinyinEngine.getCandidates("nh"))
        assertTrue("中国" in ChinesePinyinEngine.getCandidates("zg"))
        assertTrue("谢谢" in ChinesePinyinEngine.getCandidates("xx"))
        assertTrue("为什么" in ChinesePinyinEngine.getCandidates("wsm"))
        assertTrue("不知道" in ChinesePinyinEngine.getCandidates("bzd"))

        // DP multi-syllable sentence segmentation
        val loveYou = ChinesePinyinEngine.getCandidates("woxihuanni")
        assertTrue("Expected 我喜欢你 for woxihuanni, got $loveYou", "我喜欢你" in loveYou)

        // Multi-language bigrams expanded
        assertTrue(MultiLangLexiconStore.lookupBigram(KeyboardLanguage.ZH, "你好").isNotEmpty())
    }

    @Test
    fun japaneseModernRomajiAndBunsetsuKanjiWork() {
        assertTrue(MultiLangLexiconStore.loadLanguageFromDirectoryForTest(dictDir(), KeyboardLanguage.JA))

        assertEquals("うぃ", typeJapanese("wi"))
        assertEquals("うぇ", typeJapanese("we"))
        assertEquals("うぉ", typeJapanese("who"))
        assertEquals("てぃ", typeJapanese("thi"))
        assertEquals("でぃ", typeJapanese("dhi"))
        assertEquals("とぅ", typeJapanese("twu"))
        assertEquals("どぅ", typeJapanese("dwu"))
        assertEquals("つぁ", typeJapanese("tsa"))
        assertEquals("いぇ", typeJapanese("ye"))
        assertEquals("っ", typeJapanese("ltu"))
        assertEquals("ん", typeJapanese("xn"))
        assertEquals("まっちゃ", typeJapanese("matcha"))
        assertEquals("てんぷら", typeJapanese("tempura"))
        assertEquals("しんぶん", typeJapanese("shimbun"))

        // Bunsetsu longest-prefix Kanji split
        val kyouWa = JapaneseRomajiEngine.getKanjiCandidates("きょうは")
        assertTrue("Expected 今日は for きょうは, got $kyouWa", "今日は" in kyouWa)
        val nihongoWo = JapaneseRomajiEngine.getKanjiCandidates("にほんごを")
        assertTrue("Expected 日本語を for にほんごを, got $nihongoWo", "日本語を" in nihongoWo)

        assertTrue(MultiLangLexiconStore.lookupBigram(KeyboardLanguage.JA, "ありがとう").isNotEmpty())
    }

    @Test
    fun koreanMidSyllableJamoAndChoseongShorthandWork() {
        assertTrue(MultiLangLexiconStore.loadLanguageFromDirectoryForTest(dictDir(), KeyboardLanguage.KO))

        // Mid-syllable Jamo prefix match: 안녕ㅎ -> 안녕하세요
        val midSyllable = MultiLangLexiconStore.predictWord(KeyboardLanguage.KO, "안녕ㅎ", limit = 6)
        assertTrue("Expected 안녕하세요 for 안녕ㅎ, got $midSyllable", midSyllable.any { it.startsWith("안녕하") })

        // Choseong shorthand: ㄱㅅ -> 감사 / 감사합니다
        val cho = MultiLangLexiconStore.predictWord(KeyboardLanguage.KO, "ㄱㅅ", limit = 6)
        assertTrue("Expected 감사... for ㄱㅅ, got $cho", cho.any { it.startsWith("감사") })

        assertEquals("ㅇㅏㄴㄴㅕㅇㅎ", Hangul2BeolsikEngine.decomposeToJamo("안녕ㅎ"))
        assertEquals("ㄱㅅㅎㄴㄷ", Hangul2BeolsikEngine.extractChoseong("감사합니다"))
    }

    @Test
    fun frenchGermanSpanishRussianAndThaiEnginesWork() {
        val dir = dictDir()

        // French elisions, ligatures, and 1-edit typo
        assertTrue(MultiLangLexiconStore.loadLanguageFromDirectoryForTest(dir, KeyboardLanguage.FR))
        assertTrue("c'est" in MultiLangLexiconStore.predictWord(KeyboardLanguage.FR, "cest"))
        assertTrue("j'ai" in MultiLangLexiconStore.predictWord(KeyboardLanguage.FR, "jai"))
        assertTrue("d'accord" in MultiLangLexiconStore.predictWord(KeyboardLanguage.FR, "daccord"))
        assertTrue("aujourd'hui" in MultiLangLexiconStore.predictWord(KeyboardLanguage.FR, "aujourdhui"))
        assertTrue("cœur" in MultiLangLexiconStore.predictWord(KeyboardLanguage.FR, "coeur"))
        assertTrue("bonjour" in MultiLangLexiconStore.predictWord(KeyboardLanguage.FR, "bonjor"))

        // German digraph prefix + capitalized nouns
        assertTrue(MultiLangLexiconStore.loadLanguageFromDirectoryForTest(dir, KeyboardLanguage.DE))
        assertTrue("für" in MultiLangLexiconStore.predictWord(KeyboardLanguage.DE, "fuer"))
        assertTrue("Straße" in MultiLangLexiconStore.predictWord(KeyboardLanguage.DE, "strasse"))
        assertTrue(MultiLangLexiconStore.predictWord(KeyboardLanguage.DE, "koenn").any { it.startsWith("könn") })
        assertTrue("Haus" in MultiLangLexiconStore.predictWord(KeyboardLanguage.DE, "haus"))

        // Spanish accents & ñ + 1-edit typo
        assertTrue(MultiLangLexiconStore.loadLanguageFromDirectoryForTest(dir, KeyboardLanguage.ES))
        assertTrue("mañana" in MultiLangLexiconStore.predictWord(KeyboardLanguage.ES, "manana"))
        assertTrue("español" in MultiLangLexiconStore.predictWord(KeyboardLanguage.ES, "espanol"))
        assertTrue("gracias" in MultiLangLexiconStore.predictWord(KeyboardLanguage.ES, "gracas"))

        // Russian е <-> ё normalization + 1-edit typo
        assertTrue(MultiLangLexiconStore.loadLanguageFromDirectoryForTest(dir, KeyboardLanguage.RU))
        assertTrue("ещё" in MultiLangLexiconStore.predictWord(KeyboardLanguage.RU, "еще"))
        assertTrue("всё" in MultiLangLexiconStore.predictWord(KeyboardLanguage.RU, "все"))
        assertTrue("идёт" in MultiLangLexiconStore.predictWord(KeyboardLanguage.RU, "идет"))
        assertTrue("привет" in MultiLangLexiconStore.predictWord(KeyboardLanguage.RU, "привт"))

        // Thai WTT 2.0 tone-stacking guard + trailing suffix matching
        assertTrue(MultiLangLexiconStore.loadLanguageFromDirectoryForTest(dir, KeyboardLanguage.TH))
        // Two tone marks back-to-back replace cleanly instead of stacking
        var th = ""
        th = ThaiInputEngine.processChar(th, 'ก')
        th = ThaiInputEngine.processChar(th, '\u0E48') // mai ek
        th = ThaiInputEngine.processChar(th, '\u0E49') // mai tho replaces mai ek
        assertEquals("ก\u0E49", th)
        // Leading tone mark without base consonant rejected
        assertEquals("", ThaiInputEngine.processChar("", '\u0E48'))

        // Trailing suffix prediction on unspaced Thai sentence: สวัสดีขอบ -> ขอบคุณ
        val (suffixLen, thHits) = MultiLangLexiconStore.predictThaiWithSuffix("สวัสดีขอบ")
        assertEquals(3, suffixLen)
        assertTrue("Expected ขอบคุณ in $thHits", "ขอบคุณ" in thHits)

        // trimMemory & clean reload verification
        MultiLangLexiconStore.trimMemory()
        assertEquals(0, MultiLangLexiconStore.cachedLanguageCount())
        assertTrue(MultiLangLexiconStore.loadLanguageFromDirectoryForTest(dir, KeyboardLanguage.TH))
        assertTrue(MultiLangLexiconStore.loadedEntryCount(KeyboardLanguage.TH) > 10_000)
    }
}
