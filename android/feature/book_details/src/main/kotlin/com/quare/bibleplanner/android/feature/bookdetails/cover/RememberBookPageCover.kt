package com.quare.bibleplanner.android.feature.bookdetails.cover

import androidx.compose.runtime.Composable
import com.quare.bibleplanner.android.designsystem.cover.rememberCoverCompositions
import com.quare.bibleplanner.android.designsystem.cover.rememberIsReducedMotion
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiState
import software.quare.loadable.Loadable

// Why: null is the page without a cover, as it has always been: the covers are off, or this one isn't on the device.
@Composable
internal fun rememberBookPageCover(state: BookDetailsUiState): BookPageCover? {
    val success = state as? BookDetailsUiState.Success ?: return null
    val model = success.cover ?: return null
    val compositions = rememberCoverCompositions(
        bookId = success.id,
        kind = CoverKind.BOOK_HEADER,
    )
    if (compositions is Loadable.Loaded && compositions.value == null) return null
    return BookPageCover(
        model = model,
        compositions = (compositions as? Loadable.Loaded)?.value,
        isMoving = success.areCoverAnimationsEnabled && !rememberIsReducedMotion(),
    )
}
