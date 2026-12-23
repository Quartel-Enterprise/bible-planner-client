package com.quare.bibleplanner.core.watch.presentation.episodeplayer

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeCatalogModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.core.episodes.domain.resolver.getStartedProgress
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.watch.domain.model.WatchEpisodesModel

internal fun WatchEpisodesModel.findSeriesOrNull(bookId: BookId): EpisodeSeriesProgressModel? =
    (catalog as? EpisodeCatalogModel.Loaded)
        ?.series
        ?.find { seriesProgress -> seriesProgress.series.bookId == bookId }

internal fun EpisodeSeriesProgressModel.findEpisodeOrNull(episodeNumber: Int): EpisodeModel? =
    series.episodes.find { episode -> episode.number == episodeNumber }

// Why: an episode heard partway goes on in the language it was heard in, where its position was saved.
internal fun EpisodeSeriesProgressModel.findHeardLanguageOrNull(episodeNumber: Int): Language? = getStartedProgress()
    .filter { progress -> progress.episode == episodeNumber }
    .maxByOrNull(EpisodeProgressModel::updatedAtEpochMillis)
    ?.language
