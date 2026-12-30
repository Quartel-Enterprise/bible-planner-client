package com.quare.bibleplanner.android.designsystem.list

import kotlin.test.Test
import kotlin.test.assertEquals

internal class ColumnArrangementTest {
    @Test
    fun `GIVEN five items and two columns WHEN placing them THEN each row holds the next item of each column`() {
        // Given
        val items = createItems(count = 5)

        // When
        val placements = createColumnPlacements(
            items = items,
            columnCount = 2,
        )

        // Then
        assertEquals(listOf(0, 3, 1, 4, 2), placements.map { it.readingIndex })
        assertEquals(listOf(0, 0, 1, 1, 2), placements.map { it.indexInColumn })
        assertEquals(listOf(3, 2, 3, 2, 3), placements.map { it.columnSize })
    }

    @Test
    fun `GIVEN four items and two columns WHEN placing them THEN both columns hold two items`() {
        // Given
        val items = createItems(count = 4)

        // When
        val placements = createColumnPlacements(
            items = items,
            columnCount = 2,
        )

        // Then
        assertEquals(listOf(0, 2, 1, 3), placements.map { it.readingIndex })
        assertEquals(listOf(2, 2, 2, 2), placements.map { it.columnSize })
    }

    @Test
    fun `GIVEN one column WHEN placing the items THEN they keep their order in a single column`() {
        // Given
        val items = createItems(count = 3)

        // When
        val placements = createColumnPlacements(
            items = items,
            columnCount = 1,
        )

        // Then
        assertEquals(items, placements.map { it.item })
        assertEquals(listOf(0, 1, 2), placements.map { it.indexInColumn })
        assertEquals(listOf(3, 3, 3), placements.map { it.columnSize })
    }

    @Test
    fun `GIVEN a single item and two columns WHEN placing it THEN it is alone in the first column`() {
        // Given
        val items = createItems(count = 1)

        // When
        val placements = createColumnPlacements(
            items = items,
            columnCount = 2,
        )

        // Then
        assertEquals(listOf(1), placements.map { it.columnSize })
    }

    @Test
    fun `GIVEN no items WHEN placing them THEN there are no placements`() {
        // Given
        val items = createItems(count = 0)

        // When
        val placements = createColumnPlacements(
            items = items,
            columnCount = 2,
        )

        // Then
        assertEquals(emptyList(), placements)
    }

    @Test
    fun `GIVEN seven items and three columns WHEN placing them THEN no column is more than one item shorter`() {
        // Given
        val items = createItems(count = 7)

        // When
        val placements = createColumnPlacements(
            items = items,
            columnCount = 3,
        )

        // Then
        assertEquals(listOf(0, 3, 5, 1, 4, 6, 2), placements.map { it.readingIndex })
    }

    private fun createItems(count: Int): List<String> = List(count) { index -> "item-$index" }
}
