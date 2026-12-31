package com.example

import com.example.data.KeyboardFieldType
import com.example.ui.BottomPunctuationResolver
import com.example.ui.EmojiQuickAction
import com.example.ui.EmojiQuickMenuLayout
import com.example.ui.ExpressionBottomBarScrollState
import com.example.ui.ExpressionSectionIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpressionAndBottomRowTest {

    @Test
    fun commaAndPeriodTransformToLessThanAndGreaterThanOnSymbolsPageTwo() {
        val leftPage2 = BottomPunctuationResolver.resolveLeftKey(
            isSymbolsLayer = true,
            symbolSubPage = 1,
            fieldType = KeyboardFieldType.NORMAL
        )
        val rightPage2 = BottomPunctuationResolver.resolveRightKey(
            isSymbolsLayer = true,
            symbolSubPage = 1,
            fieldType = KeyboardFieldType.NORMAL
        )

        assertEquals("<", leftPage2.primaryLabel)
        assertFalse(leftPage2.showEmojiHint)
        assertTrue(leftPage2.quickMenuActions.isEmpty())
        assertTrue("≤" in leftPage2.trayOptions)

        assertEquals(">", rightPage2.primaryLabel)
        assertTrue("≥" in rightPage2.trayOptions)
    }

    @Test
    fun commaKeyExposesEmojiHintAndThreeItemPillOnLettersAndTwoItemPillOnSymbolsPageOne() {
        val letterNormal = BottomPunctuationResolver.resolveLeftKey(
            isSymbolsLayer = false,
            symbolSubPage = 0,
            fieldType = KeyboardFieldType.NORMAL
        )
        assertEquals(",", letterNormal.primaryLabel)
        assertTrue(letterNormal.showEmojiHint)
        assertEquals(EmojiQuickMenuLayout.LETTERS_COMMA_ACTIONS, letterNormal.quickMenuActions)
        assertEquals(EmojiQuickAction.EMOJI, letterNormal.quickMenuActions[letterNormal.quickMenuDefaultIndex])

        val letterEmail = BottomPunctuationResolver.resolveLeftKey(
            isSymbolsLayer = false,
            symbolSubPage = 0,
            fieldType = KeyboardFieldType.EMAIL
        )
        assertEquals("@", letterEmail.primaryLabel)
        assertTrue(letterEmail.showEmojiHint)

        val letterUri = BottomPunctuationResolver.resolveLeftKey(
            isSymbolsLayer = false,
            symbolSubPage = 0,
            fieldType = KeyboardFieldType.URI
        )
        assertEquals("/", letterUri.primaryLabel)

        val symbolsPage1 = BottomPunctuationResolver.resolveLeftKey(
            isSymbolsLayer = true,
            symbolSubPage = 0,
            fieldType = KeyboardFieldType.NORMAL
        )
        assertEquals(",", symbolsPage1.primaryLabel)
        assertFalse(symbolsPage1.showEmojiHint)
        assertEquals(EmojiQuickMenuLayout.SYMBOLS_COMMA_ACTIONS, symbolsPage1.quickMenuActions)
        assertEquals(EmojiQuickAction.SETTINGS, symbolsPage1.quickMenuActions[symbolsPage1.quickMenuDefaultIndex])
    }

    @Test
    fun quickMenuDragDeltaClampsToActionCount() {
        val slotPx = 100f
        assertEquals(
            0,
            EmojiQuickMenuLayout.selectedIndexForDragDelta(
                initialIndex = 1,
                dragDeltaXPx = -120f,
                slotWidthPx = slotPx,
                itemCount = 3
            )
        )
        assertEquals(
            2,
            EmojiQuickMenuLayout.selectedIndexForDragDelta(
                initialIndex = 1,
                dragDeltaXPx = 500f,
                slotWidthPx = slotPx,
                itemCount = 3
            )
        )
        assertEquals(
            1,
            EmojiQuickMenuLayout.selectedIndexForDragDelta(
                initialIndex = 0,
                dragDeltaXPx = 120f,
                slotWidthPx = slotPx,
                itemCount = 2
            )
        )
    }

    @Test
    fun continuousSectionIndexMapsScrollPositionsBidirectionally() {
        val anchors = ExpressionSectionIndex.buildAnchors(
            prefixItemCount = 1,
            sections = listOf(
                Triple("recent", "Gần đây", 16),
                Triple("empty", "Trống", 0),
                Triple("smileys", "Mặt cười", 40),
                Triple("people", "Người", 30)
            )
        )

        assertEquals(3, anchors.size)
        assertEquals(1, ExpressionSectionIndex.headerIndexFor(anchors, "recent"))
        assertEquals(18, ExpressionSectionIndex.headerIndexFor(anchors, "smileys"))
        assertEquals(59, ExpressionSectionIndex.headerIndexFor(anchors, "people"))

        assertEquals("recent", ExpressionSectionIndex.activeSectionId(anchors, 0))
        assertEquals("recent", ExpressionSectionIndex.activeSectionId(anchors, 17))
        assertEquals("smileys", ExpressionSectionIndex.activeSectionId(anchors, 18))
        assertEquals("smileys", ExpressionSectionIndex.activeSectionId(anchors, 58))
        assertEquals("people", ExpressionSectionIndex.activeSectionId(anchors, 59))
        assertEquals("people", ExpressionSectionIndex.activeSectionId(anchors, 999))
    }

    @Test
    fun bottomBarScrollStateHidesOnUpwardScrollAndRevealsOnDownwardOrTop() {
        val state = ExpressionBottomBarScrollState(hideThresholdPx = 60f, showThresholdPx = 24f)
        assertTrue(state.isVisible)

        // Small jitter (< 60px) does not hide
        state.onScrollDelta(deltaY = -30f, isAtTop = false)
        assertTrue(state.isVisible)

        // Continuing upward scroll crosses threshold -> hides
        state.onScrollDelta(deltaY = -35f, isAtTop = false)
        assertFalse(state.isVisible)

        // Tiny downward jitter (< 24px) stays hidden
        state.onScrollDelta(deltaY = 10f, isAtTop = false)
        assertFalse(state.isVisible)

        // Deliberate downward scroll (>= 24px) reveals bar
        state.onScrollDelta(deltaY = 18f, isAtTop = false)
        assertTrue(state.isVisible)

        // Hide again, then hitting top immediately reveals
        state.onScrollDelta(deltaY = -80f, isAtTop = false)
        assertFalse(state.isVisible)
        state.onScrollDelta(deltaY = -5f, isAtTop = true)
        assertTrue(state.isVisible)
    }
}
