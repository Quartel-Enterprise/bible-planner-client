package com.quare.bibleplanner.android.feature.bookdetails.cover

import androidx.compose.runtime.Composable
import com.quare.bibleplanner.android.designsystem.cover.rememberCoverCompositions
import com.quare.bibleplanner.android.designsystem.cover.rememberIsReducedMotion
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiState
import software.quare.loadable.Loadable

/*
 * Why: null is the page without a cover, as it has always been: the covers are off, or this one isn't on the device. It
 * is null while the files are read too, since most of the time a book's first opening turns out to have none yet, and a
 * page that made room for one would take it back.
 */
@Composable
internal fun rememberBookPageCover(state: BookDetailsUiState): BookPageCover? {
    val success = state as? BookDetailsUiState.Success ?: return null
    val model = success.cover ?: return null
    val compositions = rememberCoverCompositions(
        bookId = success.id,
        kind = CoverKind.BOOK_HEADER,
    )
    return BookPageCover(
        model = model,
        compositions = (compositions as? Loadable.Loaded)?.value ?: return null,
        isMoving = success.areCoverAnimationsEnabled && !rememberIsReducedMotion(),
    )
}
