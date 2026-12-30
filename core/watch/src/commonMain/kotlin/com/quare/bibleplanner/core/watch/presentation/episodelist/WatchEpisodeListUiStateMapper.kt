package com.quare.bibleplanner.core.watch.presentation.episodelist

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeCatalogModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.calculateMinutes
import com.quare.bibleplanner.core.episodes.domain.model.isLocked
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.episodes.domain.resolver.SeriesProgressSummarizer
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.watch.domain.model.WatchEpisodesModel
import com.quare.bibleplanner.core.watch.presentation.episodes.toUnavailableReason

internal class WatchEpisodeListUiStateMapper(
    private val seriesProgressSummarizer: SeriesProgressSummarizer,
    private val languagePicker: EpisodeLanguagePicker,
) {
    fun map(
        episodes: WatchEpisodesModel,
        playingEpisode: Pair<BookId, Int>?,
    ): WatchEpisodeListUiState = when (val catalog = episodes.catalog) {
        EpisodeCatalogModel.Loading -> WatchEpisodeListUiState.Loading

        is EpisodeCatalogModel.Failed -> WatchEpisodeListUiState.Unavailable(catalog.failure.toUnavailableReason())

        is EpisodeCatalogModel.Loaded -> WatchEpisodeListUiState.Loaded(
            catalog.series.map { seriesProgress ->
                seriesProgress.toSeries(
                    episodes = episodes,
                    playingEpisode = playingEpisode,
                )
            },
        )
    }

    private fun EpisodeSeriesProgressModel.toSeries(
        episodes: WatchEpisodesModel,
        playingEpisode: Pair<BookId, Int>?,
    ): WatchEpisodeSeriesModel {
        val summary = seriesProgressSummarizer.calculateSummary(this)
        val completedNumbers = progress
            .filter(EpisodeProgressModel::isFinished)
            .map(EpisodeProgressModel::episode)
            .toSet()
        return WatchEpisodeSeriesModel(
            bookId = series.bookId,
            coverUrl = languagePicker.findCoverUrlOrNull(
                series = series,
                appLanguage = episodes.language,
            ),
            completedCount = summary.listenedCount,
            episodeCount = summary.episodeCount,
            rows = series.episodes
                .sortedBy(EpisodeModel::number)
                .mapNotNull { episode ->
                    languagePicker
                        .findLanguageOrNull(
                            episode = episode,
                            appLanguage = episodes.language,
                        )?.let(episode.languages::getValue)
                        ?.let { details ->
                            WatchEpisodeRowModel(
                                number = episode.number,
                                title = details.title,
                                minutes = details.calculateMinutes(),
                                status = when {
                                    playingEpisode == series.bookId to episode.number -> WatchEpisodeRowStatus.PLAYING
                                    episode.isLocked(episodes.isPro) -> WatchEpisodeRowStatus.LOCKED
                                    episode.number in completedNumbers -> WatchEpisodeRowStatus.COMPLETED
                                    else -> WatchEpisodeRowStatus.TO_LISTEN
                                },
                            )
                        }
                },
        )
    }
}
