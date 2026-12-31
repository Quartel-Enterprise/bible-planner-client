package com.quare.bibleplanner.windows.bridge.screen.cover

import com.quare.bibleplanner.core.covers.presentation.model.BookCoverPresentationModel

// Why: the list of books and the book's page say the same of a cover.
internal fun BookCoverPresentationModel.toState(): BookCoverState = BookCoverState(
    readShare = readShare,
    isCheckVisible = isCheckVisible,
    isFinaleVisible = isFinaleVisible,
)
