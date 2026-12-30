package com.quare.bibleplanner.android.designsystem.list

import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class ListSectionTopsTest {
    private val sectionTops = ListSectionTops()
    private val shownKeys = listOf("account", "preferences", "support")

    @BeforeTest
    fun setUp() {
        sectionTops.setTop(
            key = "account",
            top = 0,
            isLeading = true,
        )
        sectionTops.setTop(
            key = "preferences",
            top = 300,
            isLeading = true,
        )
        sectionTops.setTop(
            key = "support",
            top = 100,
            isLeading = false,
        )
    }

    @Test
    fun `GIVEN an offset past a leading section WHEN finding the place THEN it is that section and the rest`() {
        // Given
        val offset = 340

        // When
        val place = sectionTops.findPlace(
            offset = offset,
            shownKeys = shownKeys,
        )

        // Then
        assertEquals(
            ListPlace(
                itemKey = "preferences",
                offset = 40,
            ),
            place,
        )
    }

    @Test
    fun `GIVEN an offset past a section of the other column WHEN finding the place THEN that column is ignored`() {
        // Given
        val offset = 150

        // When
        val place = sectionTops.findPlace(
            offset = offset,
            shownKeys = shownKeys,
        )

        // Then
        assertEquals("account", place?.itemKey)
    }

    @Test
    fun `GIVEN a section only another layout shows WHEN finding the place THEN it is ignored`() {
        // Given
        val shownKeys = listOf("account", "support")

        // When
        val place = sectionTops.findPlace(
            offset = 340,
            shownKeys = shownKeys,
        )

        // Then
        assertEquals("account", place?.itemKey)
    }

    @Test
    fun `GIVEN a section hidden after it was placed WHEN reading its top THEN there is none`() {
        // Given
        sectionTops.forget("preferences")

        // When
        val top = sectionTops.getTop("preferences")

        // Then
        assertNull(top)
    }

    @Test
    fun `GIVEN no section placed yet WHEN finding the place THEN there is none`() {
        // Given
        val emptyTops = ListSectionTops()

        // When
        val place = emptyTops.findPlace(
            offset = 10,
            shownKeys = shownKeys,
        )

        // Then
        assertNull(place)
    }
}
