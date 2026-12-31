package com.quare.bibleplanner.core.covers.domain.repository

import com.quare.bibleplanner.core.covers.domain.model.BookCoverVerses
import com.quare.bibleplanner.core.covers.domain.model.CoverAnimation
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.Flow

interface CoverRepository {
    /*
     * Why: null while the device doesn't have the cover, which isn't an error to show. Observing one asks for what is
     * missing: the series' covers or a book's wide one only come this way.
     */
    fun observeCover(
        bookId: BookId,
        kind: CoverKind,
    ): Flow<CoverAnimation?>

    fun observeVerses(bookId: BookId): Flow<BookCoverVerses?>

    // Why: brings the covers of the list of books, or their new version once a day. A failure is logged and tried later.
    suspend fun refresh()
}
