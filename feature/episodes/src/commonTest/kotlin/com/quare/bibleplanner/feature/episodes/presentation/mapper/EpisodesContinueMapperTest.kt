package com.quare.bibleplanner.feature.episodes.presentation.mapper

import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSuggestionModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSuggestionReason
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.illustratedEpisode
import com.quare.bibleplanner.core.episodes.testing.languageDetails
import com.quare.bibleplanner.core.episodes.testing.progress
import com.quare.bibleplanner.core.episodes.testing.seriesProgress
import com.quare.bibleplanner.core.episodes.testing.thumbnailUrl
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLocaleModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesContinueUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesProContinuationUiModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class EpisodesContinueMapperTest {
    private val languagePicker = EpisodeLanguagePicker()
    private val mapper = EpisodesContinueMapper(
        languagePicker = languagePicker,
        rowMapper = EpisodeRowMapper(languagePicker),
    )
    private val englishLocale = EpisodeLocaleModel(
        language = Language.ENGLISH,
        bookNames = mapOf(
            BookId.GEN to "Genesis",
            BookId.JHN to "John",
        ),
    )
    private val portugueseLocale = EpisodeLocaleModel(
        language = Language.PORTUGUESE_BRAZIL,
        bookNames = mapOf(
            BookId.GEN to "Gênesis",
            BookId.JHN to "João",
        ),
    )

    @Test
    fun `GIVEN an introduction nobody heard WHEN mapping without Pro THEN offers it free and introduces the tab`() {
        // Given
        val suggestion = suggestion(
            episode = startEpisode(illustratedEpisode(0)),
            reason = EpisodeSuggestionReason.READING_PLAN,
            hasHeardAnything = false,
        )

        // When
        val card = mapper.toUiModel(
            suggestion = suggestion,
            series = emptyList(),
            locale = portugueseLocale,
            isPro = false,
        )

        // Then
        assertEquals(
            EpisodesContinueUiModel(
                bookId = BookId.GEN,
                bookName = "Gênesis",
                episodeNumber = 0,
                title = "Episodio 0",
                thumbnailUrl = thumbnailUrl(
                    episode = 0,
                    language = Language.PORTUGUESE_BRAZIL,
                ),
                progressPercent = 0,
                durationMinutes = 20,
                kind = ContinueEpisodeKind.START,
                reason = EpisodeSuggestionReason.READING_PLAN,
                isTabIntroduced = false,
                isFree = true,
                isLocked = false,
                isFinished = false,
                proContinuation = null,
            ),
            card,
        )
    }

    @Test
    fun `GIVEN an episode heard partway in Portuguese WHEN mapping in English THEN shows it in Portuguese`() {
        // Given
        val episode = illustratedEpisode(1)
        val suggestion = suggestion(
            episode = partwayEpisode(
                episode = episode,
                language = Language.PORTUGUESE_BRAZIL,
            ),
            reason = EpisodeSuggestionReason.CONTINUE,
            hasHeardAnything = true,
        )
        val series = listOf(
            seriesProgress(
                bookId = BookId.GEN,
                episodes = listOf(episode),
                progress = listOf(
                    progress(
                        episode = 1,
                        language = Language.PORTUGUESE_BRAZIL,
                        positionSeconds = 300.0,
                    ),
                ),
            ),
        )

        // When
        val card = mapper.toUiModel(
            suggestion = suggestion,
            series = series,
            locale = englishLocale,
            isPro = true,
        )

        // Then
        assertEquals(
            EpisodesContinueUiModel(
                bookId = BookId.GEN,
                bookName = "Genesis",
                episodeNumber = 1,
                title = "Episodio 1",
                thumbnailUrl = thumbnailUrl(
                    episode = 1,
                    language = Language.PORTUGUESE_BRAZIL,
                ),
                progressPercent = 25,
                durationMinutes = 20,
                kind = ContinueEpisodeKind.CONTINUE,
                reason = EpisodeSuggestionReason.CONTINUE,
                isTabIntroduced = true,
                isFree = false,
                isLocked = false,
                isFinished = false,
                proContinuation = null,
            ),
            card,
        )
    }

    @Test
    fun `GIVEN an episode not recorded in the app language WHEN mapping THEN shows it in English`() {
        // Given
        val suggestion = suggestion(episode = startEpisode(englishEpisode(durationSeconds = 600)))

        // When
        val card = mapper.toUiModel(
            suggestion = suggestion,
            series = emptyList(),
            locale = portugueseLocale,
            isPro = false,
        )

        // Then
        assertEquals("In the beginning", card.title)
        assertEquals(10, card.durationMinutes)
    }

    @Test
    fun `GIVEN an episode no longer in the language it was heard in WHEN mapping THEN uses the app language`() {
        // Given
        val suggestion = suggestion(
            episode = partwayEpisode(
                episode = episode(1),
                language = Language.SPANISH,
            ),
        )

        // When
        val card = mapper.toUiModel(
            suggestion = suggestion,
            series = emptyList(),
            locale = portugueseLocale,
            isPro = true,
        )

        // Then
        assertEquals("Episodio 1", card.title)
    }

    @Test
    fun `GIVEN an episode a second over ten minutes WHEN mapping THEN rounds its length up to eleven`() {
        // Given
        val suggestion = suggestion(episode = startEpisode(englishEpisode(durationSeconds = 601)))

        // When
        val card = mapper.toUiModel(
            suggestion = suggestion,
            series = emptyList(),
            locale = englishLocale,
            isPro = false,
        )

        // Then
        assertEquals(11, card.durationMinutes)
    }

    @Test
    fun `GIVEN an introduction WHEN mapping for a Pro person THEN neither marks it free nor locks it`() {
        // Given
        val suggestion = suggestion(episode = startEpisode(episode(0)))

        // When
        val card = mapper.toUiModel(
            suggestion = suggestion,
            series = emptyList(),
            locale = englishLocale,
            isPro = true,
        )

        // Then
        assertFalse(card.isFree)
        assertFalse(card.isLocked)
    }

    @Test
    fun `GIVEN a Pro episode WHEN mapping without Pro THEN locks it and does not mark it free`() {
        // Given
        val suggestion = suggestion(episode = startEpisode(episode(1)))

        // When
        val card = mapper.toUiModel(
            suggestion = suggestion,
            series = emptyList(),
            locale = englishLocale,
            isPro = false,
        )

        // Then
        assertTrue(card.isLocked)
        assertFalse(card.isFree)
    }

    @Test
    fun `GIVEN an episode to listen again WHEN mapping THEN shows it finished`() {
        // Given
        val suggestion = suggestion(
            episode = ContinueEpisodeModel(
                bookId = BookId.GEN,
                episode = episode(0),
                kind = ContinueEpisodeKind.LISTEN_AGAIN,
                language = null,
            ),
            reason = EpisodeSuggestionReason.LISTEN_AGAIN,
            hasHeardAnything = true,
        )

        // When
        val card = mapper.toUiModel(
            suggestion = suggestion,
            series = emptyList(),
            locale = englishLocale,
            isPro = false,
        )

        // Then
        assertTrue(card.isFinished)
        assertEquals(EpisodeSuggestionReason.LISTEN_AGAIN, card.reason)
    }

    @Test
    fun `GIVEN the same episode heard in another book WHEN mapping THEN shows no progress of that book`() {
        // Given
        val suggestion = suggestion(episode = startEpisode(episode(0)))
        val series = listOf(
            seriesProgress(
                bookId = BookId.JHN,
                episodes = listOf(episode(0)),
                progress = listOf(
                    progress(
                        episode = 0,
                        positionSeconds = 300.0,
                    ),
                ),
            ),
            seriesProgress(
                bookId = BookId.GEN,
                episodes = listOf(episode(0)),
            ),
        )

        // When
        val card = mapper.toUiModel(
            suggestion = suggestion,
            series = series,
            locale = englishLocale,
            isPro = false,
        )

        // Then
        assertEquals(0, card.progressPercent)
    }

    @Test
    fun `GIVEN a Pro continuation not heard yet WHEN mapping in Portuguese THEN names it in Portuguese`() {
        // Given
        val suggestion = suggestion(
            episode = startEpisode(episode(0)),
            proContinuation = ContinueEpisodeModel(
                bookId = BookId.JHN,
                episode = episode(3),
                kind = ContinueEpisodeKind.START,
                language = null,
            ),
        )

        // When
        val card = mapper.toUiModel(
            suggestion = suggestion,
            series = emptyList(),
            locale = portugueseLocale,
            isPro = false,
        )

        // Then
        assertEquals(
            EpisodesProContinuationUiModel(
                bookId = BookId.JHN,
                bookName = "João",
                episodeNumber = 3,
                title = "Episodio 3",
            ),
            card.proContinuation,
        )
    }

    @Test
    fun `GIVEN a Pro continuation heard in English WHEN mapping in Portuguese THEN keeps its English title`() {
        // Given
        val suggestion = suggestion(
            episode = startEpisode(episode(0)),
            proContinuation = partwayEpisode(
                episode = episode(3),
                language = Language.ENGLISH,
            ),
        )

        // When
        val proContinuation = mapper
            .toUiModel(
                suggestion = suggestion,
                series = emptyList(),
                locale = portugueseLocale,
                isPro = false,
            ).proContinuation

        // Then
        assertEquals("Gênesis", proContinuation?.bookName)
        assertEquals("Episode 3", proContinuation?.title)
    }

    @Test
    fun `GIVEN a book with no name in the locale WHEN mapping THEN names it by its id`() {
        // Given
        val suggestion = suggestion(episode = startEpisode(episode(0)))
        val locale = englishLocale.copy(bookNames = emptyMap())

        // When
        val card = mapper.toUiModel(
            suggestion = suggestion,
            series = emptyList(),
            locale = locale,
            isPro = false,
        )

        // Then
        assertEquals("GEN", card.bookName)
    }

    @Test
    fun `GIVEN an episode with no recording WHEN mapping THEN shows it without a title a thumbnail or a length`() {
        // Given
        val suggestion = suggestion(
            episode = startEpisode(
                episode(
                    number = 0,
                    languages = emptyMap(),
                ),
            ),
        )

        // When
        val card = mapper.toUiModel(
            suggestion = suggestion,
            series = emptyList<EpisodeSeriesProgressModel>(),
            locale = englishLocale,
            isPro = false,
        )

        // Then
        assertEquals("", card.title)
        assertNull(card.thumbnailUrl)
        assertEquals(0, card.durationMinutes)
    }

    private fun suggestion(
        episode: ContinueEpisodeModel,
        reason: EpisodeSuggestionReason = EpisodeSuggestionReason.START,
        hasHeardAnything: Boolean = false,
        proContinuation: ContinueEpisodeModel? = null,
    ): EpisodeSuggestionModel = EpisodeSuggestionModel(
        episode = episode,
        reason = reason,
        hasHeardAnything = hasHeardAnything,
        proContinuation = proContinuation,
    )

    private fun startEpisode(episode: EpisodeModel): ContinueEpisodeModel = ContinueEpisodeModel(
        bookId = BookId.GEN,
        episode = episode,
        kind = ContinueEpisodeKind.START,
        language = null,
    )

    private fun partwayEpisode(
        episode: EpisodeModel,
        language: Language,
    ): ContinueEpisodeModel = ContinueEpisodeModel(
        bookId = BookId.GEN,
        episode = episode,
        kind = ContinueEpisodeKind.CONTINUE,
        language = language,
    )

    private fun englishEpisode(durationSeconds: Int): EpisodeModel = episode(
        number = 0,
        languages = mapOf(
            Language.ENGLISH to languageDetails(
                title = "In the beginning",
                durationSeconds = durationSeconds,
            ),
        ),
    )
}
