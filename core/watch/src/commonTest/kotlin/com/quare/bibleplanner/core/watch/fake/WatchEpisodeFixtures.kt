package com.quare.bibleplanner.core.watch.fake

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeCatalogModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.watch.domain.model.WatchEpisodesModel

internal fun watchEpisodes(
    series: List<EpisodeSeriesProgressModel>,
    language: Language = Language.ENGLISH,
    isPro: Boolean = false,
): WatchEpisodesModel = watchEpisodes(
    catalog = EpisodeCatalogModel.Loaded(
        series = series,
        comingSoonBookIds = emptyList(),
        hasFailedSeries = false,
    ),
    language = language,
    isPro = isPro,
)

internal fun failedWatchEpisodes(failure: EpisodeFailureModel): WatchEpisodesModel =
    watchEpisodes(catalog = EpisodeCatalogModel.Failed(failure))

internal fun loadingWatchEpisodes(): WatchEpisodesModel = watchEpisodes(catalog = EpisodeCatalogModel.Loading)

private fun watchEpisodes(
    catalog: EpisodeCatalogModel,
    language: Language = Language.ENGLISH,
    isPro: Boolean = false,
): WatchEpisodesModel = WatchEpisodesModel(
    catalog = catalog,
    language = language,
    isPro = isPro,
)
