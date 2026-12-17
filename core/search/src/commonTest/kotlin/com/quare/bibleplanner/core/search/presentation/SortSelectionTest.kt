package com.quare.bibleplanner.core.search.presentation

import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class SortSelectionTest {
    private lateinit var sortSelection: SortSelection

    @BeforeTest
    fun setUp() {
        sortSelection = SortSelection()
    }

    @Test
    fun `GIVEN a new selection WHEN reading it THEN keeps the list order and the menu is hidden`() {
        // When
        val sortOrder = sortSelection.sortOrder

        // Then
        assertNull(sortOrder)
        assertFalse(sortSelection.isMenuVisible)
    }

    @Test
    fun `GIVEN no order WHEN selecting an order THEN turns it on and returns it`() {
        // When
        val selected = sortSelection.select(NameSortOrder.AlphabeticalAscending)

        // Then
        assertEquals(NameSortOrder.AlphabeticalAscending, selected)
        assertEquals(NameSortOrder.AlphabeticalAscending, sortSelection.sortOrder)
    }

    @Test
    fun `GIVEN an order on WHEN selecting the same order THEN turns it off and returns null`() {
        // Given
        sortSelection.select(NameSortOrder.AlphabeticalAscending)

        // When
        val selected = sortSelection.select(NameSortOrder.AlphabeticalAscending)

        // Then
        assertNull(selected)
        assertNull(sortSelection.sortOrder)
    }

    @Test
    fun `GIVEN an order on WHEN selecting another order THEN switches to it and returns it`() {
        // Given
        sortSelection.select(NameSortOrder.AlphabeticalAscending)

        // When
        val selected = sortSelection.select(NameSortOrder.AlphabeticalDescending)

        // Then
        assertEquals(NameSortOrder.AlphabeticalDescending, selected)
        assertEquals(NameSortOrder.AlphabeticalDescending, sortSelection.sortOrder)
    }

    @Test
    fun `GIVEN the menu open WHEN selecting an order THEN closes the menu`() {
        // Given
        sortSelection.toggleMenu()

        // When
        sortSelection.select(NameSortOrder.AlphabeticalDescending)

        // Then
        assertFalse(sortSelection.isMenuVisible)
    }

    @Test
    fun `GIVEN the menu hidden WHEN toggling the menu THEN opens it`() {
        // When
        sortSelection.toggleMenu()

        // Then
        assertTrue(sortSelection.isMenuVisible)
    }

    @Test
    fun `GIVEN the menu open WHEN toggling the menu THEN closes it`() {
        // Given
        sortSelection.toggleMenu()

        // When
        sortSelection.toggleMenu()

        // Then
        assertFalse(sortSelection.isMenuVisible)
    }

    @Test
    fun `GIVEN the menu open WHEN dismissing the menu THEN closes it`() {
        // Given
        sortSelection.toggleMenu()

        // When
        sortSelection.dismissMenu()

        // Then
        assertFalse(sortSelection.isMenuVisible)
    }
}
