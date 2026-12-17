package com.quare.bibleplanner.core.search.presentation

import com.quare.bibleplanner.core.search.presentation.model.FilterOptionModel
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class FilterSelectionTest {
    private lateinit var filterSelection: FilterSelection<String>

    @BeforeTest
    fun setUp() {
        filterSelection = FilterSelection(
            options = listOf(
                READ,
                UNREAD,
                OLD_TESTAMENT,
                NEW_TESTAMENT,
                DOWNLOADED,
            ),
            exclusiveGroups = listOf(
                setOf(
                    READ,
                    UNREAD,
                ),
                setOf(
                    OLD_TESTAMENT,
                    NEW_TESTAMENT,
                ),
            ),
        )
    }

    @Test
    fun `GIVEN a new selection WHEN reading it THEN no option is on and the menu is hidden`() {
        // When
        val activeTypes = filterSelection.activeTypes

        // Then
        assertEquals(emptySet(), activeTypes)
        assertFalse(filterSelection.isActive)
        assertFalse(filterSelection.isMenuVisible)
    }

    @Test
    fun `GIVEN options on and the menu open WHEN clearing THEN turns every option off and hides the menu`() {
        // Given
        filterSelection.toggle(READ)
        filterSelection.toggle(DOWNLOADED)
        filterSelection.toggleMenu()

        // When
        filterSelection.clear()

        // Then
        assertEquals(emptySet(), filterSelection.activeTypes)
        assertFalse(filterSelection.isActive)
        assertFalse(filterSelection.isMenuVisible)
    }

    @Test
    fun `GIVEN an option off WHEN toggling it THEN turns it on and returns true`() {
        // When
        val isOn = filterSelection.toggle(DOWNLOADED)

        // Then
        assertTrue(isOn)
        assertEquals(setOf(DOWNLOADED), filterSelection.activeTypes)
        assertTrue(DOWNLOADED in filterSelection)
        assertTrue(filterSelection.isActive)
    }

    @Test
    fun `GIVEN an option on WHEN toggling it THEN turns it off and returns false`() {
        // Given
        filterSelection.toggle(DOWNLOADED)

        // When
        val isOn = filterSelection.toggle(DOWNLOADED)

        // Then
        assertFalse(isOn)
        assertFalse(DOWNLOADED in filterSelection)
        assertFalse(filterSelection.isActive)
    }

    @Test
    fun `GIVEN an option of an exclusive group on WHEN toggling another of the group THEN turns the first off`() {
        // Given
        filterSelection.toggle(READ)

        // When
        val isOn = filterSelection.toggle(UNREAD)

        // Then
        assertTrue(isOn)
        assertEquals(setOf(UNREAD), filterSelection.activeTypes)
    }

    @Test
    fun `GIVEN options of other groups on WHEN toggling an option of an exclusive group THEN keeps the others on`() {
        // Given
        filterSelection.toggle(OLD_TESTAMENT)
        filterSelection.toggle(DOWNLOADED)

        // When
        filterSelection.toggle(READ)

        // Then
        assertEquals(
            setOf(
                OLD_TESTAMENT,
                DOWNLOADED,
                READ,
            ),
            filterSelection.activeTypes,
        )
    }

    @Test
    fun `GIVEN one option of each exclusive group on WHEN switching one group THEN the other group keeps its option`() {
        // Given
        filterSelection.toggle(READ)
        filterSelection.toggle(OLD_TESTAMENT)

        // When
        filterSelection.toggle(NEW_TESTAMENT)

        // Then
        assertEquals(
            setOf(
                READ,
                NEW_TESTAMENT,
            ),
            filterSelection.activeTypes,
        )
    }

    @Test
    fun `GIVEN the menu open WHEN toggling an option THEN closes the menu`() {
        // Given
        filterSelection.toggleMenu()

        // When
        filterSelection.toggle(DOWNLOADED)

        // Then
        assertFalse(filterSelection.isMenuVisible)
    }

    @Test
    fun `GIVEN the menu hidden WHEN toggling the menu THEN opens it`() {
        // When
        filterSelection.toggleMenu()

        // Then
        assertTrue(filterSelection.isMenuVisible)
    }

    @Test
    fun `GIVEN the menu open WHEN toggling the menu THEN closes it`() {
        // Given
        filterSelection.toggleMenu()

        // When
        filterSelection.toggleMenu()

        // Then
        assertFalse(filterSelection.isMenuVisible)
    }

    @Test
    fun `GIVEN the menu open WHEN dismissing the menu THEN closes it`() {
        // Given
        filterSelection.toggleMenu()

        // When
        filterSelection.dismissMenu()

        // Then
        assertFalse(filterSelection.isMenuVisible)
    }

    @Test
    fun `GIVEN the menu hidden WHEN dismissing the menu THEN keeps it hidden`() {
        // When
        filterSelection.dismissMenu()

        // Then
        assertFalse(filterSelection.isMenuVisible)
    }

    @Test
    fun `GIVEN some options on WHEN listing the options THEN lists every option in order with its selection`() {
        // Given
        filterSelection.toggle(UNREAD)
        filterSelection.toggle(DOWNLOADED)

        // When
        val options = filterSelection.toOptions()

        // Then
        assertEquals(
            listOf(
                FilterOptionModel(
                    type = READ,
                    isSelected = false,
                ),
                FilterOptionModel(
                    type = UNREAD,
                    isSelected = true,
                ),
                FilterOptionModel(
                    type = OLD_TESTAMENT,
                    isSelected = false,
                ),
                FilterOptionModel(
                    type = NEW_TESTAMENT,
                    isSelected = false,
                ),
                FilterOptionModel(
                    type = DOWNLOADED,
                    isSelected = true,
                ),
            ),
            options,
        )
    }

    private companion object {
        const val READ = "read"
        const val UNREAD = "unread"
        const val OLD_TESTAMENT = "old_testament"
        const val NEW_TESTAMENT = "new_testament"
        const val DOWNLOADED = "downloaded"
    }
}
