package com.quare.bibleplanner.core.covers.domain.usecase

import com.quare.bibleplanner.core.model.book.BookId

// Why: closing the finale's sheet counts as seen too. It does nothing for a book that isn't finished.
fun interface MarkBookFinaleSeen {
    suspend operator fun invoke(bookId: BookId)
}
