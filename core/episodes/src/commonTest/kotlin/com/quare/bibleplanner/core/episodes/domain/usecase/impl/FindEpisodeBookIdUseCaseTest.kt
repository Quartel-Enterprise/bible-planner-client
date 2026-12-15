package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.data.mapper.BookSlugMapper
import com.quare.bibleplanner.core.model.book.BookId
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class FindEpisodeBookIdUseCaseTest {
    private lateinit var findEpisodeBookId: FindEpisodeBookIdUseCase

    @BeforeTest
    fun setUp() {
        findEpisodeBookId = FindEpisodeBookIdUseCase(BookSlugMapper())
    }

    @Test
    fun `GIVEN the media pipeline slugs WHEN finding their books THEN finds each one`() {
        // Given
        val slugs = listOf("genesis", "1-samuel", "song-of-songs")

        // When
        val books = slugs.map { slug -> findEpisodeBookId(slug) }

        // Then
        assertEquals(listOf(BookId.GEN, BookId.FIRST_SA, BookId.SNG), books)
    }

    @Test
    fun `GIVEN a slug that is no book WHEN finding its book THEN finds none`() {
        // Given
        val slug = "tobit"

        // When
        val book = findEpisodeBookId(slug)

        // Then
        assertNull(book)
    }
}
