package com.quare.bibleplanner.feature.bookdetails.presentation.model

import com.quare.bibleplanner.core.covers.presentation.model.BookCoverPresentationModel

internal data class BookDetailsCoverModel(
    val cover: BookCoverPresentationModel?,
    val areAnimationsEnabled: Boolean,
    val passages: List<CoverPassageModel>,
)
