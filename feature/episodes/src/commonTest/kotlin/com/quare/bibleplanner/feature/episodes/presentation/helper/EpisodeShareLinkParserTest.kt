package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeShareLinkModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeShareLinkParseResult
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class EpisodeShareLinkParserTest {
    private lateinit var parser: EpisodeShareLinkParser

    @BeforeTest
    fun setUp() {
        parser = EpisodeShareLinkParser(
            findEpisodeBookId = { slug ->
                mapOf(
                    "genesis" to BookId.GEN,
                    "1-samuel" to BookId.FIRST_SA,
                )[slug.lowercase()]
            },
        )
    }

    @Test
    fun `GIVEN a link with its start and language WHEN parsing it THEN reads the book the episode and both`() {
        // Given
        val url = "https://www.bibleplanner.app/e/1-samuel/12?t=492&lang=pt-BR"

        // When
        val result = parser.parse(url)

        // Then
        assertEquals(
            EpisodeShareLinkParseResult.Valid(
                EpisodeShareLinkModel(
                    bookId = BookId.FIRST_SA,
                    episodeNumber = 12,
                    startSeconds = 492,
                    language = Language.PORTUGUESE_BRAZIL,
                ),
            ),
            result,
        )
    }

    @Test
    fun `GIVEN a link with its scheme and host in capitals WHEN parsing it THEN reads its episode`() {
        // Given
        val url = "HTTPS://WWW.BiblePlanner.app/e/genesis/0"

        // When
        val result = parser.parse(url)

        // Then
        assertEquals(
            EpisodeShareLinkParseResult.Valid(
                EpisodeShareLinkModel(
                    bookId = BookId.GEN,
                    episodeNumber = 0,
                    startSeconds = null,
                    language = null,
                ),
            ),
            result,
        )
    }

    @Test
    fun `GIVEN a link with a trailing slash and no query WHEN parsing it THEN reads its episode alone`() {
        // Given
        val url = "https://www.bibleplanner.app/e/genesis/0/"

        // When
        val result = parser.parse(url)

        // Then
        assertEquals(
            EpisodeShareLinkParseResult.Valid(
                EpisodeShareLinkModel(
                    bookId = BookId.GEN,
                    episodeNumber = 0,
                    startSeconds = null,
                    language = null,
                ),
            ),
            result,
        )
    }

    @Test
    fun `GIVEN a start or language it can not use WHEN parsing the link THEN drops them and keeps the episode`() {
        // Given
        val urls = listOf(
            "https://www.bibleplanner.app/e/genesis/1?t=-3&lang=fr",
            "https://www.bibleplanner.app/e/genesis/1?t=12.5&lang=PT-br",
            "https://www.bibleplanner.app/e/genesis/1?t=999999",
            "https://www.bibleplanner.app/e/genesis/1?t=&lang=#top",
        )

        // When
        val results = urls.map(parser::parse)

        // Then
        val expected = EpisodeShareLinkParseResult.Valid(
            EpisodeShareLinkModel(
                bookId = BookId.GEN,
                episodeNumber = 1,
                startSeconds = null,
                language = null,
            ),
        )
        assertEquals(List(urls.size) { expected }, results)
    }

    @Test
    fun `GIVEN an episode address whose book or number can not be one WHEN parsing it THEN it is invalid`() {
        // Given
        val urls = listOf(
            "https://www.bibleplanner.app/e/",
            "https://www.bibleplanner.app/e/genesis",
            "https://www.bibleplanner.app/e/genesis/01",
            "https://www.bibleplanner.app/e/genesis/-1",
            "https://www.bibleplanner.app/e/genesis/10000",
            "https://www.bibleplanner.app/e/Genesis/1",
            "https://www.bibleplanner.app/e/tobit/1",
            "https://www.bibleplanner.app/e/genesis/1/2",
        )

        // When
        val results = urls.map(parser::parse)

        // Then
        assertEquals(List(urls.size) { EpisodeShareLinkParseResult.Invalid }, results)
    }

    @Test
    fun `GIVEN an address that is no episode link WHEN parsing it THEN says so`() {
        // Given
        val urls = listOf(
            "https://www.bibleplanner.app/",
            "https://www.bibleplanner.app/privacy",
            "https://web.bibleplanner.app/e/genesis/1",
            "http://www.bibleplanner.app/e/genesis/1",
            "bibleplanner://auth-callback#access_token=x",
        )

        // When
        val results = urls.map(parser::parse)

        // Then
        assertEquals(List(urls.size) { EpisodeShareLinkParseResult.NotEpisodeLink }, results)
    }
}
