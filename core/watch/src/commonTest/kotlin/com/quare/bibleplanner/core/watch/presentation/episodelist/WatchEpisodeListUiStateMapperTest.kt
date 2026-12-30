package com.quare.bibleplanner.core.watch.presentation.episodelist

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.episodes.domain.resolver.SeriesProgressSummarizer
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.illustratedEpisode
import com.quare.bibleplanner.core.episodes.testing.progress
import com.quare.bibleplanner.core.episodes.testing.seriesProgress
import com.quare.bibleplanner.core.episodes.testing.thumbnailUrl
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.watch.domain.model.WatchEpisodesModel
import com.quare.bibleplanner.core.watch.fake.failedWatchEpisodes
import com.quare.bibleplanner.core.watch.fake.loadingWatchEpisodes
import com.quare.bibleplanner.core.watch.fake.watchEpisodes
import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesUnavailableReason
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Each episode has 10 minutes in English ("Episode 1") and 20 in Portuguese ("Episodio 1").
 */
internal class WatchEpisodeListUiStateMapperTest {
    private val mapper = WatchEpisodeListUiStateMapper(
        seriesProgressSummarizer = SeriesProgressSummarizer(),
        languagePicker = EpisodeLanguagePicker(),
    )

    @Test
    fun `GIVEN a catalog loading WHEN mapping THEN shows it loading`() {
        // Given
        val episodes = loadingWatchEpisodes()

        // When
        val state = mapper.map(
            episodes = episodes,
            playingEpisode = null,
        )

        // Then
        assertEquals(WatchEpisodeListUiState.Loading, state)
    }

    @Test
    fun `GIVEN no connection WHEN mapping THEN says so`() {
        // Given
        val episodes = failedWatchEpisodes(EpisodeFailureModel.NO_CONNECTION)

        // When
        val state = mapper.map(
            episodes = episodes,
            playingEpisode = null,
        )

        // Then
        assertEquals(WatchEpisodeListUiState.Unavailable(WatchEpisodesUnavailableReason.NO_CONNECTION), state)
    }

    @Test
    fun `GIVEN two published series WHEN mapping THEN lists both with how many episodes were completed`() {
        // Given
        val episodes = watchEpisodes(
            series = listOf(
                seriesProgress(
                    bookId = BookId.GEN,
                    episodes = listOf(episode(0), episode(1), episode(2)),
                    progress = listOf(finished(0), finished(1), heardPartway(2)),
                ),
                seriesProgress(
                    bookId = BookId.OBA,
                    episodes = listOf(episode(1)),
                ),
            ),
        )

        // When
        val series = mapToSeries(episodes)

        // Then
        assertEquals(listOf(BookId.GEN, BookId.OBA), series.map(WatchEpisodeSeriesModel::bookId))
        assertEquals(listOf(2, 0), series.map(WatchEpisodeSeriesModel::completedCount))
        assertEquals(listOf(3, 1), series.map(WatchEpisodeSeriesModel::episodeCount))
    }

    @Test
    fun `GIVEN a series without its own cover WHEN mapping THEN takes the first episode cover`() {
        // Given
        val episodes = genesisEpisodes(
            episodes = listOf(illustratedEpisode(0), illustratedEpisode(1)),
            language = Language.PORTUGUESE_BRAZIL,
            isPro = true,
        )

        // When
        val series = mapToSeries(episodes).single()

        // Then
        assertEquals(
            thumbnailUrl(
                episode = 0,
                language = Language.PORTUGUESE_BRAZIL,
            ),
            series.coverUrl,
        )
    }

    @Test
    fun `GIVEN an app in Portuguese WHEN mapping THEN the rows have its titles and minutes in episode order`() {
        // Given
        val episodes = genesisEpisodes(
            episodes = listOf(episode(1), episode(0)),
            language = Language.PORTUGUESE_BRAZIL,
            isPro = true,
        )

        // When
        val rows = mapToSeries(episodes).single().rows

        // Then
        assertEquals(
            listOf(
                WatchEpisodeRowModel(
                    number = 0,
                    title = "Episodio 0",
                    minutes = 20,
                    status = WatchEpisodeRowStatus.TO_LISTEN,
                ),
                WatchEpisodeRowModel(
                    number = 1,
                    title = "Episodio 1",
                    minutes = 20,
                    status = WatchEpisodeRowStatus.TO_LISTEN,
                ),
            ),
            rows,
        )
    }

    @Test
    fun `GIVEN a free account WHEN mapping THEN only episode 0 is open`() {
        // Given
        val episodes = genesisEpisodes(isPro = false)

        // When
        val statuses = mapToStatuses(episodes)

        // Then
        assertEquals(
            listOf(
                WatchEpisodeRowStatus.TO_LISTEN,
                WatchEpisodeRowStatus.LOCKED,
                WatchEpisodeRowStatus.LOCKED,
            ),
            statuses,
        )
    }

    @Test
    fun `GIVEN a Pro account WHEN mapping THEN tells the completed episodes from the ones to listen`() {
        // Given
        val episodes = genesisEpisodes(
            progress = listOf(finished(0), heardPartway(1)),
            isPro = true,
        )

        // When
        val statuses = mapToStatuses(episodes)

        // Then
        assertEquals(
            listOf(
                WatchEpisodeRowStatus.COMPLETED,
                WatchEpisodeRowStatus.TO_LISTEN,
                WatchEpisodeRowStatus.TO_LISTEN,
            ),
            statuses,
        )
    }

    @Test
    fun `GIVEN an episode completed in another language WHEN mapping THEN it is completed`() {
        // Given
        val episodes = genesisEpisodes(
            progress = listOf(finished(0).copy(language = Language.PORTUGUESE_BRAZIL)),
            isPro = true,
        )

        // When
        val statuses = mapToStatuses(episodes)

        // Then
        assertEquals(WatchEpisodeRowStatus.COMPLETED, statuses.first())
    }

    @Test
    fun `GIVEN a completed episode playing again WHEN mapping THEN only its row is playing`() {
        // Given
        val episodes = genesisEpisodes(
            progress = listOf(finished(0), finished(1)),
            isPro = true,
        )

        // When
        val statuses = mapToStatuses(
            episodes = episodes,
            playingEpisode = BookId.GEN to 1,
        )

        // Then
        assertEquals(
            listOf(
                WatchEpisodeRowStatus.COMPLETED,
                WatchEpisodeRowStatus.PLAYING,
                WatchEpisodeRowStatus.TO_LISTEN,
            ),
            statuses,
        )
    }

    @Test
    fun `GIVEN the same episode number playing in another book WHEN mapping THEN no row is playing`() {
        // Given
        val episodes = genesisEpisodes(isPro = true)

        // When
        val statuses = mapToStatuses(
            episodes = episodes,
            playingEpisode = BookId.EXO to 1,
        )

        // Then
        assertEquals(setOf(WatchEpisodeRowStatus.TO_LISTEN), statuses.toSet())
    }

    private fun mapToSeries(
        episodes: WatchEpisodesModel,
        playingEpisode: Pair<BookId, Int>? = null,
    ): List<WatchEpisodeSeriesModel> = (
        mapper.map(
            episodes = episodes,
            playingEpisode = playingEpisode,
        ) as WatchEpisodeListUiState.Loaded
    ).series

    private fun mapToStatuses(
        episodes: WatchEpisodesModel,
        playingEpisode: Pair<BookId, Int>? = null,
    ): List<WatchEpisodeRowStatus> = mapToSeries(
        episodes = episodes,
        playingEpisode = playingEpisode,
    ).single().rows.map(WatchEpisodeRowModel::status)

    private fun genesisEpisodes(
        isPro: Boolean,
        episodes: List<EpisodeModel> = listOf(episode(0), episode(1), episode(2)),
        progress: List<EpisodeProgressModel> = emptyList(),
        language: Language = Language.ENGLISH,
    ): WatchEpisodesModel = watchEpisodes(
        series = listOf(
            seriesProgress(
                bookId = BookId.GEN,
                episodes = episodes,
                progress = progress,
            ),
        ),
        language = language,
        isPro = isPro,
    )

    private fun finished(episode: Int): EpisodeProgressModel = progress(
        episode = episode,
        positionSeconds = 600.0,
        isFinished = true,
    )

    private fun heardPartway(episode: Int): EpisodeProgressModel = progress(
        episode = episode,
        positionSeconds = 60.0,
    )
}
