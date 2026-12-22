package com.quare.bibleplanner.feature.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeProgressRepository
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodesRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel
import com.quare.bibleplanner.feature.episodes.domain.usecase.ObserveBookSeries
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

internal class ObserveBookSeriesUseCase(
    private val episodesRepository: EpisodesRepository,
    private val progressRepository: EpisodeProgressRepository,
) : ObserveBookSeries {
    override fun invoke(bookId: BookId): Flow<BookSeriesModel> = flow {
        emit(BookSeriesModel.Loading)
        emitAll(
            progressRepository.observeSeriesProgress(
                bookId = bookId,
                result = episodesRepository.fetchSeries(bookId),
            ),
        )
    }
}
