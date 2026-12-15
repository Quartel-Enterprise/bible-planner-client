package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadsModel
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel

internal data class EpisodePlayerInputModel(
    val bookSeries: BookSeriesModel,
    val locale: EpisodeLocaleModel,
    val isPro: Boolean,
    val celebratedEpisodeCount: Int?,
    val downloads: EpisodeDownloadsModel,
)
