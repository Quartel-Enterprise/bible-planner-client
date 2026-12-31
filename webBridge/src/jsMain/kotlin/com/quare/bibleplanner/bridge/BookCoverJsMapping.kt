package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.covers.presentation.model.BookCoverPresentationModel

// Why: the list of books and the book's page say the same of a cover.
internal fun BookCoverPresentationModel.toJs(): JsBookCover = JsBookCover(
    readShare = readShare.toDouble(),
    isCheckVisible = isCheckVisible,
    isFinaleVisible = isFinaleVisible,
)
