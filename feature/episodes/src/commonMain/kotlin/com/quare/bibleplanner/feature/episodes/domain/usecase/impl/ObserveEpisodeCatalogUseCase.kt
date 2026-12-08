package com.quare.bibleplanner.feature.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesResultModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeProgressRepository
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodesRepository
import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveEpisodeBookIds
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.episodes.domain.model.EpisodeCatalogModel
import com.quare.bibleplanner.feature.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.feature.episodes.domain.usecase.ObserveEpisodeCatalog
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

internal class ObserveEpisodeCatalogUseCase(
    private val observeEpisodeBookIds: ObserveEpisodeBookIds,
    private val episodesRepository: EpisodesRepository,
    private val progressRepository: EpisodeProgressRepository,
) : ObserveEpisodeCatalog {
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun invoke(): Flow<EpisodeCatalogModel> = observeEpisodeBookIds().flatMapLatest { bookIds ->
        flow {
            emit(EpisodeCatalogModel.Loading)
            emitCatalog(fetchAll(bookIds))
        }
    }

    private suspend fun fetchAll(bookIds: List<BookId>): List<EpisodeSeriesResultModel> = coroutineScope {
        bookIds.map { bookId -> async { episodesRepository.fetchSeries(bookId) } }.awaitAll()
    }

    /*
     * Why: a book whose series isn't published yet is left out; the tab fails only when no series could be loaded, and
     * one that failed beside others that loaded is reported, so it can be tried again.
     */
    private suspend fun FlowCollector<EpisodeCatalogModel>.emitCatalog(results: List<EpisodeSeriesResultModel>) {
        val series = results.filterIsInstance<EpisodeSeriesResultModel.Success>().map { result -> result.series }
        val hasFailedSeries = results.any { result -> result is EpisodeSeriesResultModel.Failed }
        if (series.isNotEmpty()) {
            emitAll(
                observeProgress(
                    series = series,
                    hasFailedSeries = hasFailedSeries,
                ),
            )
        } else if (hasFailedSeries) {
            emit(EpisodeCatalogModel.Failed)
        } else {
            emit(
                EpisodeCatalogModel.Loaded(
                    series = emptyList(),
                    hasFailedSeries = false,
                ),
            )
        }
    }

    private fun observeProgress(
        series: List<EpisodeSeriesModel>,
        hasFailedSeries: Boolean,
    ): Flow<EpisodeCatalogModel> = combine(
        series.map { bookSeries ->
            progressRepository.observeBookProgress(bookSeries.bookId).map { progress ->
                EpisodeSeriesProgressModel(
                    series = bookSeries,
                    progress = progress,
                )
            }
        },
    ) { seriesProgress ->
        EpisodeCatalogModel.Loaded(
            series = seriesProgress.toList(),
            hasFailedSeries = hasFailedSeries,
        )
    }
}
