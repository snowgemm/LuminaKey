package com.example

import com.example.engine.EmojiCatalog
import com.example.engine.ExpressionAssetStore
import com.example.engine.ExpressionMediaCache
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ExpressionDrawer2027Test {

    @Test
    fun zwjAndSimpleSkinTonePlacementPreservesZwjSequence() {
        val medium = "\uD83C\uDFFD"
        val light = "\uD83C\uDFFB"
        val dark = "\uD83C\uDFFF"

        // Simple emoji with VS16 (✌️ -> ✌🏿)
        assertTrue(EmojiCatalog.supportsSkinTone("✌️"))
        assertEquals("✌$dark", EmojiCatalog.applySkinTone("✌️", dark))

        // ZWJ human emoji (🏃‍♂️ -> 🏃🏽‍♂️)
        assertTrue(EmojiCatalog.supportsSkinTone("🏃‍♂️"))
        assertEquals("🏃$medium\u200D♂️", EmojiCatalog.applySkinTone("🏃‍♂️", medium))

        // ZWJ profession emoji (👩‍💻 -> 👩🏻‍💻)
        assertTrue(EmojiCatalog.supportsSkinTone("👩‍💻"))
        assertEquals("👩$light\u200D💻", EmojiCatalog.applySkinTone("👩‍💻", light))

        // Dual skin-tone variants
        assertTrue(EmojiCatalog.supportsDualSkinTone("🤝"))
        assertTrue(EmojiCatalog.dualSkinToneVariants("🤝").size >= 3)
        assertTrue(EmojiCatalog.dualSkinToneVariants("👫").size >= 3)
    }

    @Test
    fun expressionCatalogExpandedAndContextGifRankingWorks() {
        assertTrue("Expected >= 36 VN GIF templates, got ${EmojiCatalog.gifTemplates.size}", EmojiCatalog.gifTemplates.size >= 36)
        assertTrue("Expected >= 65 VN Meme stickers, got ${EmojiCatalog.stickerTemplates.size}", EmojiCatalog.stickerTemplates.size >= 65)
        assertTrue("Expected >= 100 built-in VN Noto GIFs, got ${ExpressionMediaCache.animatedNotoGifs.size}", ExpressionMediaCache.animatedNotoGifs.size >= 100)

        val ctxCat = ExpressionMediaCache.searchAnimatedGifs(query = "", categoryFilter = "context", contextWord = "mèo")
        assertTrue(ctxCat.isNotEmpty())
        assertTrue(
            "Expected cat GIF ranked first for contextWord='mèo', got ${ctxCat.first().label}",
            ctxCat.first().keywords.contains("meo", ignoreCase = true) || ctxCat.first().label.contains("Mèo", ignoreCase = true)
        )
    }

    @Test
    fun assetStoreReloadsAfterTrimMemoryAndUncapsKitchenPool() {
        val dir = listOf(File("app/src/main/assets/expr"), File("src/main/assets/expr")).firstOrNull { it.isDirectory }
        if (dir == null) return

        assertTrue(ExpressionAssetStore.loadFromDirectoryForTest(dir))
        assertTrue(ExpressionAssetStore.isLoaded)
        val pairs = ExpressionAssetStore.trendingKitchenPairs(shuffleSeed = 3, limit = 80)
        assertTrue("Expected >= 60 verified kitchen pairs, got ${pairs.size}", pairs.size >= 60)
        assertTrue(ExpressionAssetStore.kitchenBaseEmojis(limit = 40).size >= 30)

        val revBefore = ExpressionAssetStore.revision
        ExpressionAssetStore.trimMemory()
        assertFalse(ExpressionAssetStore.isLoaded)
        assertTrue(ExpressionAssetStore.revision > revBefore)

        assertTrue(ExpressionAssetStore.loadFromDirectoryForTest(dir))
        assertTrue(ExpressionAssetStore.isLoaded)
    }
}
