package com.quare.bibleplanner.android.feature.bookdetails.cover

import androidx.compose.runtime.Immutable
import com.quare.bibleplanner.android.designsystem.cover.CoverCompositions
import com.quare.bibleplanner.core.covers.presentation.model.BookCoverPresentationModel

// Why: compositions is null while the files are read, when the cover's place is kept empty.
@Immutable
internal data class BookPageCover(
    val model: BookCoverPresentationModel,
    val compositions: CoverCompositions?,
    val isMoving: Boolean,
)
