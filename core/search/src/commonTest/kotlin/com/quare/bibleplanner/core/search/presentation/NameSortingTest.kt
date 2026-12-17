package com.quare.bibleplanner.core.search.presentation

import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder
import kotlin.test.Test
import kotlin.test.assertEquals

internal class NameSortingTest {
    private val books = listOf(
        "gen" to "Gênesis",
        "exo" to "Êxodo",
        "act" to "Atos",
        "deu" to "Deuteronômio",
    )

    @Test
    fun `GIVEN no sort order WHEN sorting by name THEN keeps the list order`() {
        // Given
        val sortOrder: NameSortOrder? = null

        // When
        val sorted = books.sortByName(
            sortOrder = sortOrder,
            nameOf = { (_, name) -> name },
        )

        // Then
        assertEquals(books, sorted)
    }

    @Test
    fun `GIVEN accented names WHEN sorting ascending THEN sorts them as if without accents`() {
        // Given
        val sortOrder = NameSortOrder.AlphabeticalAscending

        // When
        val sorted = books.sortByName(
            sortOrder = sortOrder,
            nameOf = { (_, name) -> name },
        )

        // Then
        assertEquals(
            listOf(
                "act",
                "deu",
                "exo",
                "gen",
            ),
            sorted.map { (id, _) -> id },
        )
    }

    @Test
    fun `GIVEN accented names WHEN sorting descending THEN sorts them in reverse as if without accents`() {
        // Given
        val sortOrder = NameSortOrder.AlphabeticalDescending

        // When
        val sorted = books.sortByName(
            sortOrder = sortOrder,
            nameOf = { (_, name) -> name },
        )

        // Then
        assertEquals(
            listOf(
                "gen",
                "exo",
                "deu",
                "act",
            ),
            sorted.map { (id, _) -> id },
        )
    }

    @Test
    fun `GIVEN an empty list WHEN sorting ascending THEN returns an empty list`() {
        // Given
        val empty = emptyList<Pair<String, String>>()

        // When
        val sorted = empty.sortByName(
            sortOrder = NameSortOrder.AlphabeticalAscending,
            nameOf = { (_, name) -> name },
        )

        // Then
        assertEquals(emptyList(), sorted)
    }
}
