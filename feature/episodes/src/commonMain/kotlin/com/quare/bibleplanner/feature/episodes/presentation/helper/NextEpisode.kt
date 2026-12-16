package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesModel

// Why: a series may skip numbers (a short book has no introduction), so the next one is the lowest number after it.
internal fun EpisodeSeriesModel.findEpisodeAfterOrNull(episodeNumber: Int): EpisodeModel? = episodes
    .filter { episode -> episode.number > episodeNumber }
    .minByOrNull(EpisodeModel::number)

internal fun EpisodeSeriesModel.findEpisodeBeforeOrNull(episodeNumber: Int): EpisodeModel? = episodes
    .filter { episode -> episode.number < episodeNumber }
    .maxByOrNull(EpisodeModel::number)
