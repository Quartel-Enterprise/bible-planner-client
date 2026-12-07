package com.quare.bibleplanner.core.episodes.data.repository

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesModel

internal data class CachedSeries(
    val series: EpisodeSeriesModel,
    val fetchedAtEpochMillis: Long,
)
