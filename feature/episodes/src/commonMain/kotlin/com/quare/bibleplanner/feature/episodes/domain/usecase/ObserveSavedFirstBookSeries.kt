package com.quare.bibleplanner.feature.episodes.domain.usecase

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel
import kotlinx.coroutines.flow.Flow

/*
 * Why: the series as the device last knew it at once, then the published one. For the card that sums a series up,
 * whose button starts the episode it names (its audio and the access to it always come from the server); a screen that
 * lists the episodes, or plays one of them, waits for the published ones with ObserveBookSeries.
 */
fun interface ObserveSavedFirstBookSeries {
    operator fun invoke(bookId: BookId): Flow<BookSeriesModel>
}
