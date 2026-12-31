package com.quare.bibleplanner.core.covers.presentation.mapper

import com.quare.bibleplanner.core.covers.domain.model.BookCoverState
import com.quare.bibleplanner.core.covers.domain.model.BookFinaleState
import com.quare.bibleplanner.core.covers.presentation.model.BookCoverPresentationModel

fun BookCoverState.toPresentationModel(): BookCoverPresentationModel = BookCoverPresentationModel(
    readShare = readShare,
    isCheckVisible = finale != BookFinaleState.NOT_FINISHED,
    isFinaleVisible = finale == BookFinaleState.SEEN,
)
