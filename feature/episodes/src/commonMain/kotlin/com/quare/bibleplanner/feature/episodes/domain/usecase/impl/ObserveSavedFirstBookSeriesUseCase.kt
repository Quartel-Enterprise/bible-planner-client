package com.quare.bibleplanner.feature.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesResultModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeProgressRepository
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodesRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel
import com.quare.bibleplanner.feature.episodes.domain.usecase.ObserveSavedFirstBookSeries
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf

@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveSavedFirstBookSeriesUseCase(
    private val episodesRepository: EpisodesRepository,
    private val progressRepository: EpisodeProgressRepository,
) : ObserveSavedFirstBookSeries {
    override fun invoke(bookId: BookId): Flow<BookSeriesModel> = observeResults(bookId)
        .distinctUntilChanged()
        .flatMapLatest { result ->
            if (result == null) {
                flowOf(BookSeriesModel.Loading)
            } else {
                progressRepository.observeSeriesProgress(
                    bookId = bookId,
                    result = result,
                )
            }
        }

    // Why: null while nothing is known of the series.
    private fun observeResults(bookId: BookId): Flow<EpisodeSeriesResultModel?> = flow {
        val saved = episodesRepository.findSavedSeriesOrNull(bookId)
        emit(saved)
        if (saved == null) {
            emit(episodesRepository.fetchSeries(bookId))
        } else {
            // Why: a refresh that failed (offline) leaves the saved series, newer than the downloads' one.
            val published = episodesRepository.fetchPublishedSeries(bookId)
            if (published !is EpisodeSeriesResultModel.Failed) emit(published)
        }
    }
}
