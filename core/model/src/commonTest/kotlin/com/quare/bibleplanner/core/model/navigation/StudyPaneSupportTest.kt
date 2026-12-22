package com.quare.bibleplanner.core.model.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class StudyPaneSupportTest {
    @Test
    fun `GIVEN a window of exactly the minimum size WHEN getting its support THEN the pane is toggleable`() {
        // Given
        val width = 840f
        val height = 480f

        // When
        val support = StudyPaneSupport.getForWindow(
            width = width,
            height = height,
            isSplitByVerticalHinge = false,
            hasMarginPage = false,
        )

        // Then
        assertEquals(StudyPaneSupport.TOGGLEABLE, support)
    }

    @Test
    fun `GIVEN a tall window just under the minimum width WHEN getting its support THEN there is no pane`() {
        // Given
        val width = 839.5f
        val height = 1280f

        // When
        val support = StudyPaneSupport.getForWindow(
            width = width,
            height = height,
            isSplitByVerticalHinge = false,
            hasMarginPage = false,
        )

        // Then
        assertEquals(StudyPaneSupport.UNAVAILABLE, support)
    }

    @Test
    fun `GIVEN a wide window just under the minimum height WHEN getting its support THEN there is no pane`() {
        // Given
        val width = 1280f
        val height = 479.5f

        // When
        val support = StudyPaneSupport.getForWindow(
            width = width,
            height = height,
            isSplitByVerticalHinge = false,
            hasMarginPage = false,
        )

        // Then
        assertEquals(StudyPaneSupport.UNAVAILABLE, support)
    }

    @Test
    fun `GIVEN a phone on its side WHEN getting its support THEN there is no pane`() {
        // Given
        val width = 915f
        val height = 412f

        // When
        val support = StudyPaneSupport.getForWindow(
            width = width,
            height = height,
            isSplitByVerticalHinge = false,
            hasMarginPage = false,
        )

        // Then
        assertEquals(StudyPaneSupport.UNAVAILABLE, support)
    }

    @Test
    fun `GIVEN a tablet in portrait WHEN getting its support THEN there is no pane`() {
        // Given
        val width = 800f
        val height = 1280f

        // When
        val support = StudyPaneSupport.getForWindow(
            width = width,
            height = height,
            isSplitByVerticalHinge = false,
            hasMarginPage = false,
        )

        // Then
        assertEquals(StudyPaneSupport.UNAVAILABLE, support)
    }

    @Test
    fun `GIVEN a small foldable half opened like a book WHEN getting its support THEN the pane always shows`() {
        // Given
        val width = 600f
        val height = 400f

        // When
        val support = StudyPaneSupport.getForWindow(
            width = width,
            height = height,
            isSplitByVerticalHinge = true,
            hasMarginPage = false,
        )

        // Then
        assertEquals(StudyPaneSupport.ALWAYS_SHOWN, support)
    }

    @Test
    fun `GIVEN a large foldable half opened like a book WHEN getting its support THEN the pane always shows`() {
        // Given
        val width = 1000f
        val height = 800f

        // When
        val support = StudyPaneSupport.getForWindow(
            width = width,
            height = height,
            isSplitByVerticalHinge = true,
            hasMarginPage = false,
        )

        // Then
        assertEquals(StudyPaneSupport.ALWAYS_SHOWN, support)
    }

    @Test
    fun `GIVEN a foldable opened like a book with a margin page WHEN getting its support THEN the pane can close`() {
        // Given
        val width = 600f
        val height = 400f

        // When
        val support = StudyPaneSupport.getForWindow(
            width = width,
            height = height,
            isSplitByVerticalHinge = true,
            hasMarginPage = true,
        )

        // Then
        assertEquals(StudyPaneSupport.TOGGLEABLE, support)
    }

    @Test
    fun `GIVEN a toggleable pane kept open WHEN checking whether it shows THEN it does`() {
        // Given
        val support = StudyPaneSupport.TOGGLEABLE

        // When
        val isPaneShown = support.isPaneShown(isPaneOpen = true)

        // Then
        assertTrue(isPaneShown)
    }

    @Test
    fun `GIVEN a toggleable pane kept closed WHEN checking whether it shows THEN it does not`() {
        // Given
        val support = StudyPaneSupport.TOGGLEABLE

        // When
        val isPaneShown = support.isPaneShown(isPaneOpen = false)

        // Then
        assertFalse(isPaneShown)
    }

    @Test
    fun `GIVEN no room for a pane WHEN checking whether one kept open shows THEN it does not`() {
        // Given
        val support = StudyPaneSupport.UNAVAILABLE

        // When
        val isPaneShown = support.isPaneShown(isPaneOpen = true)

        // Then
        assertFalse(isPaneShown)
    }

    @Test
    fun `GIVEN a pane that always shows WHEN checking whether one kept closed shows THEN it does`() {
        // Given
        val support = StudyPaneSupport.ALWAYS_SHOWN

        // When
        val isPaneShown = support.isPaneShown(isPaneOpen = false)

        // Then
        assertTrue(isPaneShown)
    }

    @Test
    fun `GIVEN a wide window with a toggleable pane WHEN selecting verses THEN their panel is beside`() {
        // Given
        val support = StudyPaneSupport.TOGGLEABLE
        val height = 800f

        // When
        val isSelectionBeside = support.isSelectionBeside(
            isWide = true,
            height = height,
        )

        // Then
        assertTrue(isSelectionBeside)
    }

    @Test
    fun `GIVEN a wide foldable split by its hinge WHEN selecting verses THEN their panel is beside`() {
        // Given
        val support = StudyPaneSupport.ALWAYS_SHOWN
        val height = 800f

        // When
        val isSelectionBeside = support.isSelectionBeside(
            isWide = true,
            height = height,
        )

        // Then
        assertTrue(isSelectionBeside)
    }

    @Test
    fun `GIVEN a short wide foldable split by its hinge WHEN selecting verses THEN their panel is beside`() {
        // Given
        val support = StudyPaneSupport.ALWAYS_SHOWN
        val height = 400f

        // When
        val isSelectionBeside = support.isSelectionBeside(
            isWide = true,
            height = height,
        )

        // Then
        assertTrue(isSelectionBeside)
    }

    @Test
    fun `GIVEN a foldable split by its hinge that is not wide WHEN selecting verses THEN their panel is not beside`() {
        // Given
        val support = StudyPaneSupport.ALWAYS_SHOWN
        val height = 800f

        // When
        val isSelectionBeside = support.isSelectionBeside(
            isWide = false,
            height = height,
        )

        // Then
        assertFalse(isSelectionBeside)
    }

    @Test
    fun `GIVEN a tall wide window without room for a pane WHEN selecting verses THEN their panel is not beside`() {
        // Given
        val support = StudyPaneSupport.UNAVAILABLE
        val height = 1280f

        // When
        val isSelectionBeside = support.isSelectionBeside(
            isWide = true,
            height = height,
        )

        // Then
        assertFalse(isSelectionBeside)
    }

    @Test
    fun `GIVEN a phone on its side WHEN selecting verses THEN their panel is beside`() {
        // Given
        val support = StudyPaneSupport.UNAVAILABLE
        val height = 412f

        // When
        val isSelectionBeside = support.isSelectionBeside(
            isWide = true,
            height = height,
        )

        // Then
        assertTrue(isSelectionBeside)
    }

    @Test
    fun `GIVEN a wide window just under the short limit WHEN selecting verses THEN their panel is beside`() {
        // Given
        val support = StudyPaneSupport.UNAVAILABLE
        val height = 479.5f

        // When
        val isSelectionBeside = support.isSelectionBeside(
            isWide = true,
            height = height,
        )

        // Then
        assertTrue(isSelectionBeside)
    }

    @Test
    fun `GIVEN a wide window of exactly the short limit WHEN selecting verses THEN their panel is not beside`() {
        // Given
        val support = StudyPaneSupport.UNAVAILABLE
        val height = 480f

        // When
        val isSelectionBeside = support.isSelectionBeside(
            isWide = true,
            height = height,
        )

        // Then
        assertFalse(isSelectionBeside)
    }

    @Test
    fun `GIVEN a phone held upright WHEN selecting verses THEN their panel is not beside`() {
        // Given
        val support = StudyPaneSupport.UNAVAILABLE
        val height = 915f

        // When
        val isSelectionBeside = support.isSelectionBeside(
            isWide = false,
            height = height,
        )

        // Then
        assertFalse(isSelectionBeside)
    }

    @Test
    fun `GIVEN a short window that is not wide WHEN selecting verses THEN their panel is not beside`() {
        // Given
        val support = StudyPaneSupport.UNAVAILABLE
        val height = 412f

        // When
        val isSelectionBeside = support.isSelectionBeside(
            isWide = false,
            height = height,
        )

        // Then
        assertFalse(isSelectionBeside)
    }
}
