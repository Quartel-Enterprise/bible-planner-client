package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesPartModel
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.locale.isPortugueseBrazil
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePartGroupModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePartTitleModel

// Why: the book's introduction, and any episode no part names, open the series before its parts.
internal class EpisodePartGrouper {
    fun buildGroups(
        series: EpisodeSeriesModel,
        appLanguage: Language,
    ): List<EpisodePartGroupModel> {
        // Why: a payload with a repeated episode or overlapping parts still lists each episode once.
        val episodes = series.episodes.distinctBy(EpisodeModel::number).sortedBy(EpisodeModel::number)
        val parts = series.parts.sortedBy(EpisodeSeriesPartModel::firstEpisode)
        val introduction = episodes.filter { episode ->
            episode.number == INTRODUCTION_NUMBER || parts.none { part -> episode.number in part.toRange() }
        }
        val assignedNumbers = mutableSetOf<Int>()
        val partGroups = parts.mapNotNull { part ->
            episodes
                .filter { episode -> episode.number != INTRODUCTION_NUMBER && episode.number in part.toRange() }
                .filter { episode -> assignedNumbers.add(episode.number) }
                .takeIf(List<EpisodeModel>::isNotEmpty)
                ?.let { partEpisodes ->
                    EpisodePartGroupModel(
                        title = part.toTitle(appLanguage),
                        episodes = partEpisodes,
                    )
                }
        }
        val introductionGroup = introduction.takeIf(List<EpisodeModel>::isNotEmpty)?.let { introductionEpisodes ->
            EpisodePartGroupModel(
                title = EpisodePartTitleModel.Introduction,
                episodes = introductionEpisodes,
            )
        }
        return listOfNotNull(introductionGroup) + partGroups
    }

    private fun EpisodeSeriesPartModel.toRange(): IntRange = firstEpisode..lastEpisode

    private fun EpisodeSeriesPartModel.toTitle(appLanguage: Language): EpisodePartTitleModel =
        if (appLanguage.isPortugueseBrazil) {
            EpisodePartTitleModel.Named(title)
        } else {
            EpisodePartTitleModel.Range(
                firstEpisode = firstEpisode,
                lastEpisode = lastEpisode,
            )
        }

    private companion object {
        const val INTRODUCTION_NUMBER = 0
    }
}
