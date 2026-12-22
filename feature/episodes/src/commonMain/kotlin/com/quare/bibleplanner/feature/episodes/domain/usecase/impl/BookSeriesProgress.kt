package com.quare.bibleplanner.feature.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesResultModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeProgressRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel
import com.quare.bibleplanner.feature.episodes.domain.model.EpisodeSeriesProgressModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

// Why: a published series follows how much of it was heard; any other answer stands as it is.
internal fun EpisodeProgressRepository.observeSeriesProgress(
    bookId: BookId,
    result: EpisodeSeriesResultModel,
): Flow<BookSeriesModel> = when (result) {
    is EpisodeSeriesResultModel.Success -> observeBookProgress(bookId).map { progress ->
        BookSeriesModel.Loaded(
            EpisodeSeriesProgressModel(
                series = result.series,
                progress = progress,
            ),
        )
    }

    EpisodeSeriesResultModel.NotPublished -> flowOf(BookSeriesModel.NotPublished)

    is EpisodeSeriesResultModel.Failed -> flowOf(BookSeriesModel.Failed(result.failure))
}
