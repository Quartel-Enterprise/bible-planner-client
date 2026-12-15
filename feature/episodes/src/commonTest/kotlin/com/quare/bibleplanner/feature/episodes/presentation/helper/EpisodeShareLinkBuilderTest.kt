package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeShareLinkModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeShareLinkParseResult
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

internal class EpisodeShareLinkBuilderTest {
    private val slugs = mapOf(
        BookId.GEN to "genesis",
        BookId.FIRST_SA to "1-samuel",
    )
    private lateinit var builder: EpisodeShareLinkBuilder
    private lateinit var parser: EpisodeShareLinkParser

    @BeforeTest
    fun setUp() {
        builder = EpisodeShareLinkBuilder { bookId -> slugs.getValue(bookId) }
        parser = EpisodeShareLinkParser(
            findEpisodeBookId = { slug -> slugs.entries.find { entry -> entry.value == slug }?.key },
        )
    }

    @Test
    fun `GIVEN no position WHEN building THEN links the episode in the language without a start`() {
        // When
        val link = build(
            language = Language.PORTUGUESE_BRAZIL,
            position = null,
        )

        // Then
        assertEquals("https://www.bibleplanner.app/e/genesis/1?lang=pt-BR", link)
    }

    @Test
    fun `GIVEN a position with a fraction WHEN building THEN starts at its whole seconds`() {
        // When
        val link = build(
            language = Language.ENGLISH,
            position = 492.seconds + 900.milliseconds,
        )

        // Then
        assertEquals("https://www.bibleplanner.app/e/genesis/1?t=492&lang=en", link)
    }

    @Test
    fun `GIVEN a position under a second WHEN building THEN leaves the start out`() {
        // When
        val link = build(
            language = Language.SPANISH,
            position = 999.milliseconds,
        )

        // Then
        assertEquals("https://www.bibleplanner.app/e/genesis/1?lang=es", link)
    }

    @Test
    fun `GIVEN a built link WHEN parsing it THEN reads back the same episode start and language`() {
        // Given
        val link = builder.build(
            bookId = BookId.FIRST_SA,
            episodeNumber = 12,
            language = Language.SPANISH,
            position = 75.seconds,
        )

        // When
        val result = parser.parse(link)

        // Then
        assertEquals(
            EpisodeShareLinkParseResult.Valid(
                EpisodeShareLinkModel(
                    bookId = BookId.FIRST_SA,
                    episodeNumber = 12,
                    startSeconds = 75,
                    language = Language.SPANISH,
                ),
            ),
            result,
        )
    }

    private fun build(
        language: Language,
        position: Duration?,
    ): String = builder.build(
        bookId = BookId.GEN,
        episodeNumber = 1,
        language = language,
        position = position,
    )
}
