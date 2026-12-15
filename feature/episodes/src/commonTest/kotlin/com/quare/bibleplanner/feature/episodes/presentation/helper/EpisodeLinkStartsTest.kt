package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeStartRequestModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

internal class EpisodeLinkStartsTest {
    private val genesisStart = EpisodeStartRequestModel(
        bookId = BookId.GEN,
        episodeNumber = 1,
        position = 30.seconds,
        language = Language.SPANISH,
    )
    private lateinit var starts: EpisodeLinkStarts

    @Test
    fun `GIVEN a pending start WHEN its episode takes it THEN gets it once`() {
        // Given
        prepareScenario(genesisStart)

        // When
        val first = starts.takeOrNull(
            bookId = BookId.GEN,
            episodeNumber = 1,
        )

        // Then
        assertEquals(genesisStart, first)
        assertNull(
            starts.takeOrNull(
                bookId = BookId.GEN,
                episodeNumber = 1,
            ),
        )
    }

    @Test
    fun `GIVEN a pending start WHEN another episode or book asks THEN gets nothing and the start stays`() {
        // Given
        prepareScenario(genesisStart)

        // When
        val otherEpisode = starts.takeOrNull(
            bookId = BookId.GEN,
            episodeNumber = 2,
        )
        val otherBook = starts.takeOrNull(
            bookId = BookId.EXO,
            episodeNumber = 1,
        )

        // Then
        assertNull(otherEpisode)
        assertNull(otherBook)
        assertEquals(
            genesisStart,
            starts.takeOrNull(
                bookId = BookId.GEN,
                episodeNumber = 1,
            ),
        )
    }

    @Test
    fun `GIVEN a pending start WHEN a later link asks for another THEN only the later one is left`() {
        // Given
        prepareScenario(genesisStart)
        val laterStart = genesisStart.copy(episodeNumber = 2)

        // When
        starts.request(laterStart)

        // Then
        assertNull(
            starts.takeOrNull(
                bookId = BookId.GEN,
                episodeNumber = 1,
            ),
        )
        assertEquals(
            laterStart,
            starts.takeOrNull(
                bookId = BookId.GEN,
                episodeNumber = 2,
            ),
        )
    }

    private fun prepareScenario(pending: EpisodeStartRequestModel) {
        starts = EpisodeLinkStarts()
        starts.request(pending)
    }
}
