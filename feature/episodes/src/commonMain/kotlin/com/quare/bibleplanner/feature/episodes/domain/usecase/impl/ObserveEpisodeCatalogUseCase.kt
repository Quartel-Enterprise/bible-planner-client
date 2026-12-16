package com.quare.bibleplanner.feature.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeCatalogResultModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeProgressRepository
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodesRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.episodes.domain.model.EpisodeCatalogModel
import com.quare.bibleplanner.feature.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.feature.episodes.domain.usecase.ObserveEpisodeCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

internal class ObserveEpisodeCatalogUseCase(
    private val episodesRepository: EpisodesRepository,
    private val progressRepository: EpisodeProgressRepository,
) : ObserveEpisodeCatalog {
    override fun invoke(): Flow<EpisodeCatalogModel> = flow {
        emit(EpisodeCatalogModel.Loading)
        when (val result = episodesRepository.fetchCatalog()) {
            is EpisodeCatalogResultModel.Success -> {
                val publishedBookIds = result.series.map(EpisodeSeriesModel::bookId).toSet()
                emitAll(
                    observeProgress(
                        series = result.series,
                        comingSoonBookIds = BookId.entries.filterNot(publishedBookIds::contains),
                        hasFailedSeries = false,
                    ),
                )
            }

            // Why: without the catalog it's unknown which books are coming, so only the downloaded series are listed.
            is EpisodeCatalogResultModel.Failed -> if (result.offlineSeries.isEmpty()) {
                emit(EpisodeCatalogModel.Failed(result.failure))
            } else {
                emitAll(
                    observeProgress(
                        series = result.offlineSeries,
                        comingSoonBookIds = emptyList(),
                        hasFailedSeries = true,
                    ),
                )
            }
        }
    }

    private fun observeProgress(
        series: List<EpisodeSeriesModel>,
        comingSoonBookIds: List<BookId>,
        hasFailedSeries: Boolean,
    ): Flow<EpisodeCatalogModel> {
        val toLoaded: (List<EpisodeSeriesProgressModel>) -> EpisodeCatalogModel = { seriesProgress ->
            EpisodeCatalogModel.Loaded(
                series = seriesProgress,
                comingSoonBookIds = comingSoonBookIds,
                hasFailedSeries = hasFailedSeries,
            )
        }
        // Why: combine of no flows never emits, and a catalog may have no published series yet.
        if (series.isEmpty()) return flowOf(toLoaded(emptyList()))
        return combine(
            series.map { bookSeries ->
                progressRepository.observeBookProgress(bookSeries.bookId).map { progress ->
                    EpisodeSeriesProgressModel(
                        series = bookSeries,
                        progress = progress,
                    )
                }
            },
        ) { seriesProgress -> toLoaded(seriesProgress.toList()) }
    }
}
