package com.quare.bibleplanner.core.episodes.domain.model

// Why: a series may skip numbers (a short book has no introduction), so the next one is the lowest number after it.
fun EpisodeSeriesModel.findEpisodeAfterOrNull(episodeNumber: Int): EpisodeModel? = episodes
    .filter { episode -> episode.number > episodeNumber }
    .minByOrNull(EpisodeModel::number)

fun EpisodeSeriesModel.findEpisodeBeforeOrNull(episodeNumber: Int): EpisodeModel? = episodes
    .filter { episode -> episode.number < episodeNumber }
    .maxByOrNull(EpisodeModel::number)
