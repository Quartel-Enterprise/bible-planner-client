package com.quare.bibleplanner.feature.books.presentation.mapper

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.books.fixture.coverBook
import com.quare.bibleplanner.feature.books.presentation.model.BookCoverPresentationModel
import com.quare.bibleplanner.feature.books.presentation.model.BookPresentationModel
import kotlin.test.Test
import kotlin.test.assertEquals

internal class BookPresentationMapperTest {
    private val mapper = BookPresentationMapper()
    private val names = mapOf(
        BookId.GEN to "Genesis",
        BookId.EXO to "Exodus",
    )

    @Test
    fun `GIVEN books without covers WHEN mapping THEN keeps their order with name progress and favorite`() {
        // Given
        val books = listOf(
            coverBook(
                id = BookId.EXO,
                chaptersReadAt = listOf(10L, null, null),
                isFavorite = true,
            ),
            coverBook(
                id = BookId.GEN,
                chaptersReadAt = listOf(10L, 20L),
            ),
        )

        // When
        val models = mapper.map(
            books = books,
            names = names,
            getCoverOrNull = { null },
        )

        // Then
        assertEquals(
            listOf(
                BookPresentationModel(
                    id = BookId.EXO,
                    name = "Exodus",
                    chapterProgressText = "1 / 3",
                    progress = 1f / 3,
                    percentageText = "33%",
                    isCompleted = false,
                    isFavorite = true,
                    cover = null,
                ),
                BookPresentationModel(
                    id = BookId.GEN,
                    name = "Genesis",
                    chapterProgressText = "2 / 2",
                    progress = 1f,
                    percentageText = "100%",
                    isCompleted = true,
                    isFavorite = false,
                    cover = null,
                ),
            ),
            models,
        )
    }

    @Test
    fun `GIVEN a book with no known name WHEN mapping THEN uses the name of its id`() {
        // Given
        val books = listOf(
            coverBook(
                id = BookId.GEN,
                chaptersReadAt = listOf(null),
            ),
            coverBook(
                id = BookId.RUT,
                chaptersReadAt = listOf(null),
            ),
        )

        // When
        val models = mapper.map(
            books = books,
            names = names,
            getCoverOrNull = { null },
        )

        // Then
        assertEquals(listOf("Genesis", BookId.RUT.name), models.map { it.name })
    }

    @Test
    fun `GIVEN a cover per book WHEN mapping THEN each book has its own`() {
        // Given
        val covers = mapOf(
            BookId.GEN to BookCoverPresentationModel(
                readShare = 1f,
                isCheckVisible = true,
                isFinaleVisible = false,
            ),
            BookId.EXO to BookCoverPresentationModel(
                readShare = 0f,
                isCheckVisible = false,
                isFinaleVisible = false,
            ),
        )
        val books = listOf(
            coverBook(
                id = BookId.GEN,
                chaptersReadAt = listOf(10L),
            ),
            coverBook(
                id = BookId.EXO,
                chaptersReadAt = listOf(null),
            ),
        )

        // When
        val models = mapper.map(
            books = books,
            names = names,
            getCoverOrNull = { book -> covers[book.id] },
        )

        // Then
        assertEquals(covers, models.associate { it.id to it.cover })
    }
}
