package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.feature.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.feature.episodes.presentation.model.SeriesProgressSummaryModel

// Why: counts the published episodes heard to the end in any language, so a later episode doesn't lower the percent.
internal class SeriesProgressSummarizer {
    fun calculateSummary(seriesProgress: EpisodeSeriesProgressModel): SeriesProgressSummaryModel {
        val publishedNumbers = seriesProgress.series.episodes
            .map { episode -> episode.number }
            .toSet()
        val listenedCount = seriesProgress
            .progress
            .filter { progress -> progress.isFinished && progress.episode in publishedNumbers }
            .map { progress -> progress.episode }
            .toSet()
            .size
        val episodeCount = publishedNumbers.size
        return SeriesProgressSummaryModel(
            listenedCount = listenedCount,
            episodeCount = episodeCount,
            percent = if (episodeCount == 0) 0 else listenedCount * FULL_PERCENT / episodeCount,
            isCompleted = episodeCount > 0 && listenedCount == episodeCount,
        )
    }

    private companion object {
        const val FULL_PERCENT = 100
    }
}
