package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.episode
import com.quare.bibleplanner.feature.episodes.illustratedEpisode
import com.quare.bibleplanner.feature.episodes.languageDetails
import com.quare.bibleplanner.feature.episodes.series
import com.quare.bibleplanner.feature.episodes.thumbnailUrl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class EpisodeLanguagePickerTest {
    private val picker = EpisodeLanguagePicker()

    @Test
    fun `GIVEN an episode recorded in the app language WHEN picking THEN picks the app language`() {
        // Given
        val episode = episode(1)

        // When
        val language = picker.findLanguageOrNull(
            episode = episode,
            appLanguage = Language.PORTUGUESE_BRAZIL,
        )

        // Then
        assertEquals(Language.PORTUGUESE_BRAZIL, language)
    }

    @Test
    fun `GIVEN an episode not recorded in the app language WHEN picking THEN falls back to English`() {
        // Given
        val episode = episode(1)

        // When
        val language = picker.findLanguageOrNull(
            episode = episode,
            appLanguage = Language.SPANISH,
        )

        // Then
        assertEquals(Language.ENGLISH, language)
    }

    @Test
    fun `GIVEN an episode recorded in neither the app language nor English WHEN picking THEN picks the first one`() {
        // Given
        val episode = episode(
            number = 1,
            languages = mapOf(
                Language.SPANISH to languageDetails(
                    title = "Episodio 1",
                    durationSeconds = 600,
                ),
            ),
        )

        // When
        val language = picker.findLanguageOrNull(
            episode = episode,
            appLanguage = Language.PORTUGUESE_BRAZIL,
        )

        // Then
        assertEquals(Language.SPANISH, language)
    }

    @Test
    fun `GIVEN an episode with no language WHEN picking THEN returns null`() {
        // Given
        val episode = episode(
            number = 1,
            languages = emptyMap(),
        )

        // When
        val language = picker.findLanguageOrNull(
            episode = episode,
            appLanguage = Language.ENGLISH,
        )

        // Then
        assertNull(language)
    }

    @Test
    fun `GIVEN an episode heard in English WHEN picking the playback language in Portuguese THEN keeps English`() {
        // Given
        val episode = episode(1)

        // When
        val language = picker.findPlaybackLanguageOrNull(
            episode = episode,
            preferredLanguage = Language.ENGLISH,
            appLanguage = Language.PORTUGUESE_BRAZIL,
        )

        // Then
        assertEquals(Language.ENGLISH, language)
    }

    @Test
    fun `GIVEN a heard language the episode lost WHEN picking the playback language THEN picks the app language`() {
        // Given
        val episode = episode(1)

        // When
        val language = picker.findPlaybackLanguageOrNull(
            episode = episode,
            preferredLanguage = Language.SPANISH,
            appLanguage = Language.PORTUGUESE_BRAZIL,
        )

        // Then
        assertEquals(Language.PORTUGUESE_BRAZIL, language)
    }

    @Test
    fun `GIVEN an episode not heard yet WHEN picking its playback language THEN picks the app language`() {
        // Given
        val episode = episode(1)

        // When
        val language = picker.findPlaybackLanguageOrNull(
            episode = episode,
            preferredLanguage = null,
            appLanguage = Language.PORTUGUESE_BRAZIL,
        )

        // Then
        assertEquals(Language.PORTUGUESE_BRAZIL, language)
    }

    @Test
    fun `GIVEN a series with an introduction WHEN finding its cover THEN uses the introduction in the app language`() {
        // Given
        val genesis = series(
            bookId = BookId.GEN,
            episodes = listOf(illustratedEpisode(0), illustratedEpisode(1)),
        )

        // When
        val coverUrl = picker.findCoverUrlOrNull(
            series = genesis,
            appLanguage = Language.PORTUGUESE_BRAZIL,
        )

        // Then
        assertEquals(
            thumbnailUrl(
                episode = 0,
                language = Language.PORTUGUESE_BRAZIL,
            ),
            coverUrl,
        )
    }

    @Test
    fun `GIVEN a series with its own cover WHEN finding its cover THEN uses it instead of a thumbnail`() {
        // Given
        val genesis = series(
            bookId = BookId.GEN,
            episodes = listOf(illustratedEpisode(0)),
            coverUrl = "https://media.example/podcasts/genesis/00/v1/cover.webp",
        )

        // When
        val coverUrl = picker.findCoverUrlOrNull(
            series = genesis,
            appLanguage = Language.PORTUGUESE_BRAZIL,
        )

        // Then
        assertEquals("https://media.example/podcasts/genesis/00/v1/cover.webp", coverUrl)
    }

    @Test
    fun `GIVEN a series without an introduction WHEN finding its cover THEN uses its lowest numbered episode`() {
        // Given
        val genesis = series(
            bookId = BookId.GEN,
            episodes = listOf(illustratedEpisode(1), illustratedEpisode(2)),
        )

        // When
        val coverUrl = picker.findCoverUrlOrNull(
            series = genesis,
            appLanguage = Language.ENGLISH,
        )

        // Then
        assertEquals(
            thumbnailUrl(
                episode = 1,
                language = Language.ENGLISH,
            ),
            coverUrl,
        )
    }

    @Test
    fun `GIVEN a first episode not in the app language WHEN finding the cover THEN uses the English thumbnail`() {
        // Given
        val genesis = series(
            bookId = BookId.GEN,
            episodes = listOf(illustratedEpisode(0)),
        )

        // When
        val coverUrl = picker.findCoverUrlOrNull(
            series = genesis,
            appLanguage = Language.SPANISH,
        )

        // Then
        assertEquals(
            thumbnailUrl(
                episode = 0,
                language = Language.ENGLISH,
            ),
            coverUrl,
        )
    }

    @Test
    fun `GIVEN a first episode in neither app language nor English WHEN finding the cover THEN uses its first one`() {
        // Given
        val genesis = series(
            bookId = BookId.GEN,
            episodes = listOf(
                episode(
                    number = 0,
                    languages = mapOf(
                        Language.SPANISH to languageDetails(
                            title = "Episodio 0",
                            durationSeconds = 600,
                            thumbnailUrl = "https://media.example.test/0/es/thumbnail.webp",
                        ),
                    ),
                ),
            ),
        )

        // When
        val coverUrl = picker.findCoverUrlOrNull(
            series = genesis,
            appLanguage = Language.PORTUGUESE_BRAZIL,
        )

        // Then
        assertEquals("https://media.example.test/0/es/thumbnail.webp", coverUrl)
    }

    @Test
    fun `GIVEN a series without episodes WHEN finding its cover THEN returns null`() {
        // Given
        val genesis = series(
            bookId = BookId.GEN,
            episodes = emptyList(),
        )

        // When
        val coverUrl = picker.findCoverUrlOrNull(
            series = genesis,
            appLanguage = Language.ENGLISH,
        )

        // Then
        assertNull(coverUrl)
    }

    @Test
    fun `GIVEN a first episode with no thumbnail in the app language WHEN finding the cover THEN returns null`() {
        // Given
        val genesis = series(
            bookId = BookId.GEN,
            episodes = listOf(
                episode(
                    number = 0,
                    languages = mapOf(
                        Language.ENGLISH to languageDetails(
                            title = "Episode 0",
                            durationSeconds = 600,
                            thumbnailUrl = thumbnailUrl(
                                episode = 0,
                                language = Language.ENGLISH,
                            ),
                        ),
                        Language.PORTUGUESE_BRAZIL to languageDetails(
                            title = "Episodio 0",
                            durationSeconds = 1200,
                        ),
                    ),
                ),
                illustratedEpisode(1),
            ),
        )

        // When
        val coverUrl = picker.findCoverUrlOrNull(
            series = genesis,
            appLanguage = Language.PORTUGUESE_BRAZIL,
        )

        // Then
        assertNull(coverUrl)
    }
}
