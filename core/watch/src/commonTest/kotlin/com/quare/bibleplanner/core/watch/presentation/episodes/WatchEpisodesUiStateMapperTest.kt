package com.quare.bibleplanner.core.watch.presentation.episodes

import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.domain.resolver.ContinueEpisodeSelector
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.progress
import com.quare.bibleplanner.core.episodes.testing.seriesProgress
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.watch.domain.model.WatchEpisodesModel
import com.quare.bibleplanner.core.watch.fake.failedWatchEpisodes
import com.quare.bibleplanner.core.watch.fake.loadingWatchEpisodes
import com.quare.bibleplanner.core.watch.fake.watchEpisodes
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Genesis has episodes 0 and 1, each of 10 minutes in English ("Episode 1") and 20 in Portuguese ("Episodio 1").
 */
internal class WatchEpisodesUiStateMapperTest {
    private val mapper = WatchEpisodesUiStateMapper(
        continueEpisodeSelector = ContinueEpisodeSelector(),
        languagePicker = EpisodeLanguagePicker(),
    )

    @Test
    fun `GIVEN a catalog loading WHEN mapping THEN shows it loading`() {
        // Given
        val episodes = loadingWatchEpisodes()

        // When
        val state = mapper.map(episodes)

        // Then
        assertEquals(WatchEpisodesUiState.Loading, state)
    }

    @Test
    fun `GIVEN no connection WHEN mapping THEN says so`() {
        // Given
        val episodes = failedWatchEpisodes(EpisodeFailureModel.NO_CONNECTION)

        // When
        val state = mapper.map(episodes)

        // Then
        assertEquals(WatchEpisodesUiState.Unavailable(WatchEpisodesUnavailableReason.NO_CONNECTION), state)
    }

    @Test
    fun `GIVEN a catalog that failed for another reason WHEN mapping THEN shows it unavailable`() {
        // Given
        val episodes = failedWatchEpisodes(EpisodeFailureModel.APP_CHECK_REJECTED)

        // When
        val state = mapper.map(episodes)

        // Then
        assertEquals(WatchEpisodesUiState.Unavailable(WatchEpisodesUnavailableReason.UNAVAILABLE), state)
    }

    @Test
    fun `GIVEN no published series WHEN mapping THEN there is nothing to listen to`() {
        // Given
        val episodes = watchEpisodes(series = emptyList())

        // When
        val state = mapper.map(episodes)

        // Then
        assertEquals(WatchEpisodesUiState.NothingPublished, state)
    }

    @Test
    fun `GIVEN a first episode recorded in no language WHEN mapping THEN offers the next one that is`() {
        // Given
        val episodes = watchEpisodes(
            series = listOf(
                seriesProgress(
                    bookId = BookId.GEN,
                    episodes = listOf(
                        episode(
                            number = 0,
                            languages = emptyMap(),
                        ),
                        episode(1),
                    ),
                    progress = emptyList(),
                ),
            ),
        )

        // When
        val state = mapper.map(episodes)

        // Then
        assertEquals(
            WatchEpisodesUiState.Loaded(
                bookId = BookId.GEN,
                episodeNumber = 1,
                title = "Episode 1",
                minutes = 10,
                kind = ContinueEpisodeKind.START,
            ),
            state,
        )
    }

    @Test
    fun `GIVEN nothing heard yet WHEN mapping THEN starts the first episode in the app language`() {
        // Given
        val episodes = genesisEpisodes(
            progress = emptyList(),
            language = Language.PORTUGUESE_BRAZIL,
        )

        // When
        val state = mapper.map(episodes)

        // Then
        assertEquals(
            WatchEpisodesUiState.Loaded(
                bookId = BookId.GEN,
                episodeNumber = 0,
                title = "Episodio 0",
                minutes = 20,
                kind = ContinueEpisodeKind.START,
            ),
            state,
        )
    }

    @Test
    fun `GIVEN an episode heard partway WHEN mapping THEN goes on with it`() {
        // Given
        val episodes = genesisEpisodes(
            progress = listOf(
                progress(
                    episode = 1,
                    positionSeconds = 60.0,
                ),
            ),
        )

        // When
        val state = mapper.map(episodes)

        // Then
        assertEquals(
            WatchEpisodesUiState.Loaded(
                bookId = BookId.GEN,
                episodeNumber = 1,
                title = "Episode 1",
                minutes = 10,
                kind = ContinueEpisodeKind.CONTINUE,
            ),
            state,
        )
    }

    @Test
    fun `GIVEN an episode heard partway in another language WHEN mapping THEN its title is in the app language`() {
        // Given
        val episodes = genesisEpisodes(
            progress = listOf(
                progress(
                    episode = 1,
                    language = Language.PORTUGUESE_BRAZIL,
                    positionSeconds = 60.0,
                ),
            ),
        )

        // When
        val state = mapper.map(episodes)

        // Then
        assertEquals("Episode 1", (state as WatchEpisodesUiState.Loaded).title)
    }

    @Test
    fun `GIVEN every episode heard WHEN mapping THEN offers the first one again`() {
        // Given
        val episodes = genesisEpisodes(
            progress = listOf(0, 1).map { number ->
                progress(
                    episode = number,
                    positionSeconds = 600.0,
                    isFinished = true,
                )
            },
        )

        // When
        val state = mapper.map(episodes)

        // Then
        assertEquals(
            WatchEpisodesUiState.Loaded(
                bookId = BookId.GEN,
                episodeNumber = 0,
                title = "Episode 0",
                minutes = 10,
                kind = ContinueEpisodeKind.LISTEN_AGAIN,
            ),
            state,
        )
    }

    private fun genesisEpisodes(
        progress: List<EpisodeProgressModel>,
        language: Language = Language.ENGLISH,
    ): WatchEpisodesModel = watchEpisodes(
        series = listOf(
            seriesProgress(
                bookId = BookId.GEN,
                episodes = listOf(episode(0), episode(1)),
                progress = progress,
            ),
        ),
        language = language,
    )
}
