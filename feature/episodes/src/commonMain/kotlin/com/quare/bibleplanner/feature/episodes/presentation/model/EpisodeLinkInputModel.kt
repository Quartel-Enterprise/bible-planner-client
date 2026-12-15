package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel

internal data class EpisodeLinkInputModel(
    val bookSeries: BookSeriesModel,
    val locale: EpisodeLocaleModel,
    // Why: null until the subscription is known, which only a Pro episode waits for.
    val isPro: Boolean?,
)
