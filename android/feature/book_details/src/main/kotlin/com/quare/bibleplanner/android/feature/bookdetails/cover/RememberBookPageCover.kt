package com.quare.bibleplanner.android.feature.bookdetails.cover

import androidx.compose.runtime.Composable
import com.quare.bibleplanner.android.designsystem.cover.DeviceCover
import com.quare.bibleplanner.android.designsystem.cover.FinaleNotDrawnEffect
import com.quare.bibleplanner.android.designsystem.cover.compositionsOrNull
import com.quare.bibleplanner.android.designsystem.cover.rememberAreCoversMoving
import com.quare.bibleplanner.android.designsystem.cover.rememberDeviceCover
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiState
import software.quare.loadable.Loadable

/*
 * Why: null is the page without a cover, as it has always been: the covers are off, or this one isn't on the device. It
 * is null while the files are read too, since most of the time a book's first opening turns out to have none yet, and a
 * page that made room for one would take it back. onCoverFail tells of a finale asked for that this page can't draw.
 */
@Composable
internal fun rememberBookPageCover(
    state: BookDetailsUiState,
    onCoverFail: () -> Unit,
): BookPageCover? {
    val success = state as? BookDetailsUiState.Success ?: return null
    val model = success.cover ?: return null
    val cover = rememberDeviceCover(
        bookId = success.id,
        kind = CoverKind.BOOK_HEADER,
    )
    val deviceCover = (cover as? Loadable.Loaded)?.value
    FinaleNotDrawnEffect(
        isNotDrawn = success.isFinalePlaying && deviceCover == DeviceCover.Unreadable,
        onCoverFail = onCoverFail,
    )
    return BookPageCover(
        model = model,
        compositions = deviceCover?.compositionsOrNull ?: return null,
        isMoving = rememberAreCoversMoving(success.areCoverAnimationsEnabled),
    )
}
