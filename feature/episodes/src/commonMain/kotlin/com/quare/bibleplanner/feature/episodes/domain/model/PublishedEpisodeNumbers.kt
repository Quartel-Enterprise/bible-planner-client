package com.quare.bibleplanner.feature.episodes.domain.model

// Why: progress saved for an episode the series no longer publishes counts for nothing, here and in the percent.
internal val EpisodeSeriesProgressModel.publishedEpisodeNumbers: Set<Int>
    get() = series.episodes.map { episode -> episode.number }.toSet()
