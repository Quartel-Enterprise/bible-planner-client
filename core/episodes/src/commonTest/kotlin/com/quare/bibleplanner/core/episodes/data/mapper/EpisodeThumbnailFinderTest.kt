package com.quare.bibleplanner.core.episodes.data.mapper

import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.illustratedEpisode
import com.quare.bibleplanner.core.episodes.testing.series
import com.quare.bibleplanner.core.episodes.testing.thumbnailUrl
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class EpisodeThumbnailFinderTest {
    // Episodes 1 and 2 have a picture in English and Portuguese, each with its own address; episode 3 has none.
    private val genesis = series(
        bookId = BookId.GEN,
        episodes = listOf(
            illustratedEpisode(1),
            illustratedEpisode(2),
            episode(number = 3),
        ),
    )

    @Test
    fun `GIVEN a listed episode WHEN finding its thumbnail THEN answers the one listed for its language`() {
        // Given
        val number = 2
        val language = Language.PORTUGUESE_BRAZIL

        // When
        val url = genesis.findThumbnailUrlOrNull(
            episode = number,
            language = language,
        )

        // Then
        assertEquals(
            thumbnailUrl(
                episode = number,
                language = language,
            ),
            url,
        )
    }

    @Test
    fun `GIVEN an episode missing from the series WHEN finding its thumbnail THEN answers null`() {
        // Given
        val missingNumber = 7

        // When
        val url = genesis.findThumbnailUrlOrNull(
            episode = missingNumber,
            language = Language.ENGLISH,
        )

        // Then
        assertNull(url)
    }

    @Test
    fun `GIVEN a language missing from the episode WHEN finding its thumbnail THEN answers null`() {
        // Given
        val missingLanguage = Language.SPANISH

        // When
        val url = genesis.findThumbnailUrlOrNull(
            episode = 1,
            language = missingLanguage,
        )

        // Then
        assertNull(url)
    }

    @Test
    fun `GIVEN an episode listed without a picture WHEN finding its thumbnail THEN answers null`() {
        // Given
        val unillustratedNumber = 3

        // When
        val url = genesis.findThumbnailUrlOrNull(
            episode = unillustratedNumber,
            language = Language.ENGLISH,
        )

        // Then
        assertNull(url)
    }
}
