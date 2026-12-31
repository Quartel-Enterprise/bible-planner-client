package com.quare.bibleplanner.android.designsystem.cover

import com.quare.bibleplanner.core.covers.presentation.model.BookCoverPresentationModel

// Why: the one rule of the list, the book's page and the finale's sheet, so none of them gives an unseen finale away.
fun BookCoverPresentationModel.toCoverSegment(isFinalePlaying: Boolean): CoverSegment = when {
    isFinalePlaying -> CoverSegment.FINALE
    isFinaleVisible -> CoverSegment.FINISHED
    else -> CoverSegment.LOOP
}

// Why: with nothing to move there is nothing to play again, and before it was seen a tap must not tell it is there.
fun BookCoverPresentationModel.canReplayFinale(
    isMoving: Boolean,
    isFinalePlaying: Boolean,
): Boolean = isMoving && isFinaleVisible && !isFinalePlaying
