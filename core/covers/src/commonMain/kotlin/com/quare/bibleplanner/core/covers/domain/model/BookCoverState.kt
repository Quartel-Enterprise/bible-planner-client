package com.quare.bibleplanner.core.covers.domain.model

import com.quare.bibleplanner.core.model.book.BookId

// Why: readShare is the share of the book's chapters already read, from 0 to 1.
data class BookCoverState(
    val bookId: BookId,
    val readShare: Float,
    val finale: BookFinaleState,
)
