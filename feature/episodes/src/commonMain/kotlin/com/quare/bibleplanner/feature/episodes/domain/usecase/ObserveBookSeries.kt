package com.quare.bibleplanner.feature.episodes.domain.usecase

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel
import kotlinx.coroutines.flow.Flow

fun interface ObserveBookSeries {
    operator fun invoke(bookId: BookId): Flow<BookSeriesModel>
}
