package com.quare.bibleplanner.android.designsystem.list

import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class ListSectionTopsTest {
    private val sectionTops = ListSectionTops(leadingKeys = listOf("account", "preferences"))

    @BeforeTest
    fun setUp() {
        sectionTops.setTop(
            key = "account",
            top = 0,
        )
        sectionTops.setTop(
            key = "preferences",
            top = 300,
        )
        sectionTops.setTop(
            key = "support",
            top = 100,
        )
    }

    @Test
    fun `GIVEN an offset past a leading section WHEN finding the place THEN it is that section and the rest`() {
        // Given
        val offset = 340

        // When
        val place = sectionTops.findPlace(offset)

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
        val place = sectionTops.findPlace(offset)

        // Then
        assertEquals("account", place?.itemKey)
    }

    @Test
    fun `GIVEN no section placed yet WHEN finding the place THEN there is none`() {
        // Given
        val emptyTops = ListSectionTops(leadingKeys = listOf("account"))

        // When
        val place = emptyTops.findPlace(offset = 10)

        // Then
        assertNull(place)
    }
}
