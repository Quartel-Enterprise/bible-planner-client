package com.quare.bibleplanner.android.feature.bookdetails.cover

import androidx.compose.runtime.Immutable
import com.quare.bibleplanner.android.designsystem.cover.CoverCompositions
import com.quare.bibleplanner.android.designsystem.cover.canReplayFinale
import com.quare.bibleplanner.core.covers.presentation.model.BookCoverPresentationModel

@Immutable
internal data class BookPageCover(
    val model: BookCoverPresentationModel,
    val compositions: CoverCompositions,
    val isMoving: Boolean,
) {
    fun canReplayFinale(isFinalePlaying: Boolean): Boolean = model.canReplayFinale(
        isMoving = isMoving,
        isFinalePlaying = isFinalePlaying,
    )
}
