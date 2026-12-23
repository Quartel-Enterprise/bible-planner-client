package com.quare.bibleplanner.core.watch.presentation.episodeplayer

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeCatalogModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.watch.domain.model.WatchEpisodesModel

internal fun WatchEpisodesModel.findSeriesOrNull(bookId: BookId): EpisodeSeriesProgressModel? =
    (catalog as? EpisodeCatalogModel.Loaded)
        ?.series
        ?.find { seriesProgress -> seriesProgress.series.bookId == bookId }

internal fun EpisodeSeriesProgressModel.findEpisodeOrNull(episodeNumber: Int): EpisodeModel? =
    series.episodes.find { episode -> episode.number == episodeNumber }

internal fun EpisodeSeriesProgressModel.findNextEpisodeOrNull(episodeNumber: Int): EpisodeModel? = series.episodes
    .filter { episode -> episode.number > episodeNumber }
    .minByOrNull(EpisodeModel::number)
