package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.feature.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.feature.episodes.domain.model.publishedEpisodeNumbers
import com.quare.bibleplanner.feature.episodes.presentation.model.SeriesProgressSummaryModel

// Why: counts the published episodes heard to the end in any language, so a later episode doesn't lower the percent.
internal class SeriesProgressSummarizer {
    fun calculateSummary(seriesProgress: EpisodeSeriesProgressModel): SeriesProgressSummaryModel = buildSummary(
        seriesProgress = seriesProgress,
        heardEpisodes = emptySet(),
    )

    // Why: the summary once an episode that just ended counts as heard, before its saved progress says so.
    fun calculateSummaryWithHeard(
        seriesProgress: EpisodeSeriesProgressModel,
        episodeNumber: Int,
    ): SeriesProgressSummaryModel = buildSummary(
        seriesProgress = seriesProgress,
        heardEpisodes = setOf(episodeNumber),
    )

    private fun buildSummary(
        seriesProgress: EpisodeSeriesProgressModel,
        heardEpisodes: Set<Int>,
    ): SeriesProgressSummaryModel {
        val publishedNumbers = seriesProgress.publishedEpisodeNumbers
        val listenedCount = (
            seriesProgress
                .progress
                .filter { progress -> progress.isFinished }
                .map { progress -> progress.episode }
                .toSet() + heardEpisodes
        ).intersect(publishedNumbers).size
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
