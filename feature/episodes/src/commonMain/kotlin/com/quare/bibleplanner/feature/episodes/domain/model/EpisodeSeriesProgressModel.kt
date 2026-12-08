package com.quare.bibleplanner.feature.episodes.domain.model

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesModel

data class EpisodeSeriesProgressModel(
    val series: EpisodeSeriesModel,
    val progress: List<EpisodeProgressModel>,
)
