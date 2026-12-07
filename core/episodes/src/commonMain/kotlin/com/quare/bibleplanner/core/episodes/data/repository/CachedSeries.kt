package com.quare.bibleplanner.core.episodes.data.repository

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesResultModel

internal data class CachedSeries(
    val result: EpisodeSeriesResultModel,
    val fetchedAtEpochMillis: Long,
)
