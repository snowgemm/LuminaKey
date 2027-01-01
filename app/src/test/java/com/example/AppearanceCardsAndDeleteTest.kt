package com.example

import com.example.data.DEFAULT_THEME_ID
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardSettings
import com.example.data.KeyboardVisualStyle
import com.example.data.SavedLook
import com.example.data.ThemeMode
import com.example.ui.KeyboardLook
import com.example.ui.buildLookCards
import com.example.ui.findSelectedLookCardIndex
import com.example.ui.resolveDeleteLookCard
import com.example.ui.theme.ThemeChoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearanceCardsAndDeleteTest {

    @Test
    fun savedPhotoLookDoesNotDuplicateStandalonePhotoCard() {
        val photoPath = "/data/user/0/com.example/files/wallpapers/minecraft.jpg"
        val base = KeyboardLook(KeyboardSettings(), GboardFeaturePrefs())
        val photoLook = base.withPhoto(photoPath)
        val savedPhoto = SavedLook.of("Minecraft", photoLook.s, photoLook.p)

        // Even if the user also has stale custom tint hex in preview look, the photo must NOT appear twice.
        val lookWithStaleCustomTint = KeyboardLook(
            photoLook.s,
            photoLook.p.copy(wallpaperTintHex = "#0B1622")
        )
        val cards = buildLookCards(lookWithStaleCustomTint, listOf(savedPhoto), dark = true, dynamic = null)

        assertFalse(
            "Must not emit duplicate standalone 'photo' card when saved look uses same wallpaper",
            cards.any { it.key == "photo" }
        )
        assertEquals(1, cards.count { it.key == "saved:${savedPhoto.id}" })

        val selected = findSelectedLookCardIndex(cards, lookWithStaleCustomTint)
        assertEquals("saved:${savedPhoto.id}", cards[selected].key)
    }

    @Test
    fun deletingInactiveOwnColorsPreservesActivePhotoTheme() {
        val photoPath = "/data/user/0/com.example/files/wallpapers/portal.jpg"
        val activePhoto = KeyboardLook(
            KeyboardSettings(themeMode = ThemeMode.PRESET.name, selectedPresetId = DEFAULT_THEME_ID),
            GboardFeaturePrefs(
                visualStyle = KeyboardVisualStyle.CUSTOM_WALLPAPER.name,
                wallpaperImagePath = photoPath,
                wallpaperTintHex = "#0B1622",
                customKeyFillHex = "#182433",
                customThemeDarkSurface = true
            )
        )
        val inactiveOwnPreview = activePhoto.withOwnColors()
        assertEquals(ThemeChoice.Photo, activePhoto.choice)
        assertEquals(ThemeChoice.Custom, inactiveOwnPreview.choice)

        val outcome = resolveDeleteLookCard(
            cardKey = "own",
            cardLook = inactiveOwnPreview,
            preview = inactiveOwnPreview,
            active = activePhoto,
            savedLooks = emptyList()
        )

        // Active theme MUST remain Photo with the same wallpaper path, NOT overwritten with c_den!
        val updatedActive = outcome.nextActive!!
        assertEquals(ThemeChoice.Photo, updatedActive.choice)
        assertEquals(photoPath, updatedActive.p.wallpaperImagePath)
        assertEquals("", updatedActive.p.wallpaperTintHex)
        assertEquals("", updatedActive.p.customKeyFillHex)
        // Preview snaps back to the active photo theme cleanly.
        assertEquals(updatedActive, outcome.nextPreview)
        assertNull(outcome.filePathToDelete)
    }

    @Test
    fun deletingActivePhotoFallsBackToDefaultALucNotCDen() {
        val photoPath = "/data/user/0/com.example/files/wallpapers/only_here.jpg"
        val activePhoto = KeyboardLook(KeyboardSettings(), GboardFeaturePrefs()).withPhoto(photoPath)
        assertEquals(ThemeChoice.Photo, activePhoto.choice)

        val outcome = resolveDeleteLookCard(
            cardKey = "photo",
            cardLook = activePhoto,
            preview = activePhoto,
            active = activePhoto,
            savedLooks = emptyList()
        )

        val nextActive = outcome.nextActive!!
        assertEquals(ThemeMode.PRESET.name, nextActive.s.themeMode)
        assertEquals(DEFAULT_THEME_ID, nextActive.s.selectedPresetId)
        assertEquals("", nextActive.p.wallpaperImagePath)
        assertEquals(photoPath, outcome.filePathToDelete)
    }

    @Test
    fun deletingActiveSavedPhotoDoesNotResurrectGhostPhotoCardAndRespectsSharedFileRefCount() {
        val sharedPath = "/data/user/0/com.example/files/wallpapers/shared.jpg"
        val base = KeyboardLook(KeyboardSettings(), GboardFeaturePrefs()).withPhoto(sharedPath)
        val savedA = SavedLook.of("Look A", base.s, base.p)
        val savedB = SavedLook.of("Look B", base.s, base.p)

        // Case 1: Another saved look still references sharedPath -> do NOT delete file from disk.
        val outcomeShared = resolveDeleteLookCard(
            cardKey = "saved:${savedA.id}",
            cardLook = base.withSaved(savedA),
            preview = base.withSaved(savedA),
            active = base.withSaved(savedA),
            savedLooks = listOf(savedA, savedB)
        )
        assertNull(outcomeShared.filePathToDelete)
        assertEquals(DEFAULT_THEME_ID, outcomeShared.nextActive!!.s.selectedPresetId)

        // Case 2: Only savedA references sharedPath -> delete file AND clear path so no ghost "photo" card spawns.
        val outcomeSole = resolveDeleteLookCard(
            cardKey = "saved:${savedA.id}",
            cardLook = base.withSaved(savedA),
            preview = base.withSaved(savedA),
            active = base.withSaved(savedA),
            savedLooks = listOf(savedA)
        )
        assertEquals(sharedPath, outcomeSole.filePathToDelete)
        assertEquals("", outcomeSole.nextActive!!.p.wallpaperImagePath)
        val cardsAfter = buildLookCards(outcomeSole.nextPreview, emptyList(), dark = true, dynamic = null)
        assertTrue(cardsAfter.none { it.key == "photo" })
    }
}
