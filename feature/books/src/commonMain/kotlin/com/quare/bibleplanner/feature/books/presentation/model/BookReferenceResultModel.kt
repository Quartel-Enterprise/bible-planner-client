package com.quare.bibleplanner.feature.books.presentation.model

import com.quare.bibleplanner.core.books.presentation.model.BookReferenceNoticeModel

internal data class BookReferenceResultModel(
    val passages: List<BookPassageModel>,
    val notice: BookReferenceNoticeModel?,
)
