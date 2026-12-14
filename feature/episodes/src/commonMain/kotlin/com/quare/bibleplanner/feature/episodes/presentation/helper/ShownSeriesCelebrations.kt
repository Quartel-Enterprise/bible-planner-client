package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/*
 * Why: a celebration closed on one screen counts as celebrated on the others at once, before its synced save lands, so
 * the series screen a closing player uncovers doesn't celebrate it again. A count is dropped once the saved one
 * reaches it. Bound as a single, as every screen reads the same counts.
 */
internal class ShownSeriesCelebrations {
    private val counts = MutableStateFlow<Map<BookId, Int>>(emptyMap())

    fun observe(bookId: BookId): Flow<Int?> = counts
        .map { shown -> shown[bookId] }
        .distinctUntilChanged()

    fun add(
        bookId: BookId,
        episodeCount: Int,
    ) {
        counts.update { shown -> shown + (bookId to maxOf(shown[bookId] ?: 0, episodeCount)) }
    }

    fun dropReached(
        bookId: BookId,
        savedEpisodeCount: Int,
    ) {
        counts.update { shown ->
            if ((shown[bookId] ?: Int.MAX_VALUE) <= savedEpisodeCount) shown - bookId else shown
        }
    }
}
