package com.quare.bibleplanner.feature.books.presentation.model

import com.quare.bibleplanner.core.books.presentation.model.BookReferenceNoticeModel
import com.quare.bibleplanner.core.model.book.BookId

// Why: bookIds are the books the reference names, which the list below the passages shows instead of a name search.
internal data class BookReferenceResultModel(
    val passages: List<BookPassageModel>,
    val notice: BookReferenceNoticeModel?,
    val bookIds: Set<BookId>,
)
