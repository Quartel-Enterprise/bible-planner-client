package com.quare.bibleplanner.core.covers.domain.usecase.impl

import com.quare.bibleplanner.core.covers.domain.model.CoverVerses
import kotlin.test.Test
import kotlin.test.assertEquals

internal class CoverVersesJoinerTest {
    private val joiner = CoverVersesJoiner()

    @Test
    fun `GIVEN no passages WHEN joining THEN gives none`() {
        // Given
        val passages = emptyList<CoverVerses>()

        // When
        val joined = joiner.join(passages)

        // Then
        assertEquals(emptyList(), joined)
    }

    @Test
    fun `GIVEN passages out of order WHEN joining THEN sorts them by chapter and verse`() {
        // Given
        val passages = listOf(verses(4, 17..22), verses(3, 15..17), verses(3, 1..2))

        // When
        val joined = joiner.join(passages)

        // Then
        assertEquals(listOf(verses(3, 1..2), verses(3, 15..17), verses(4, 17..22)), joined)
    }

    @Test
    fun `GIVEN passages that touch WHEN joining THEN makes them one`() {
        // Given
        val passages = listOf(verses(6, 39..40), verses(6, 36..38))

        // When
        val joined = joiner.join(passages)

        // Then
        assertEquals(listOf(verses(6, 36..40)), joined)
    }

    @Test
    fun `GIVEN a passage inside another WHEN joining THEN keeps the longer one`() {
        // Given
        val passages = listOf(verses(6, 1..10), verses(6, 3..5), verses(6, 8..12))

        // When
        val joined = joiner.join(passages)

        // Then
        assertEquals(listOf(verses(6, 1..12)), joined)
    }

    @Test
    fun `GIVEN passages with a verse between them WHEN joining THEN keeps them apart`() {
        // Given
        val passages = listOf(verses(6, 1..3), verses(6, 5..7))

        // When
        val joined = joiner.join(passages)

        // Then
        assertEquals(passages, joined)
    }

    @Test
    fun `GIVEN verses that follow on in another chapter WHEN joining THEN keeps them apart`() {
        // Given
        val passages = listOf(verses(1, 1..3), verses(2, 4..5))

        // When
        val joined = joiner.join(passages)

        // Then
        assertEquals(passages, joined)
    }

    private fun verses(
        chapter: Int,
        range: IntRange,
    ): CoverVerses = CoverVerses(
        chapterNumber = chapter,
        startVerse = range.first,
        endVerse = range.last,
    )
}
