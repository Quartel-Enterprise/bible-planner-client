package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.data.mapper.BookSlugMapper
import com.quare.bibleplanner.core.model.book.BookId
import kotlin.test.Test
import kotlin.test.assertEquals

internal class GetEpisodeBookSlugUseCaseTest {
    @Test
    fun `GIVEN every book WHEN getting its slug THEN finding the slug gives the book back`() {
        // Given
        val getSlug = GetEpisodeBookSlugUseCase(BookSlugMapper())
        val findBookId = FindEpisodeBookIdUseCase(BookSlugMapper())

        // When
        val books = BookId.entries.map { bookId -> findBookId(getSlug(bookId)) }

        // Then
        assertEquals(BookId.entries, books)
    }
}
