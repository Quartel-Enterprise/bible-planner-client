package com.quare.bibleplanner.android.feature.read

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min

private val sideMarginMinWidth = 220.dp
private val sideMarginMaxWidth = 400.dp
private val sideMarginOuterPadding = 16.dp

// Why: null where the text leaves no room for a note at its right; the verse's mark then says there is one.
internal fun createSideNoteMargin(
    state: NoteMarginState,
    paneWidth: Dp,
    columnMaxWidth: Dp,
    columnPadding: Dp,
): NoteMarginPlacement? {
    val freeWidth = (paneWidth - columnMaxWidth) / 2
    if (freeWidth < sideMarginMinWidth) return null
    return NoteMarginPlacement(
        state = state,
        readerPaneWidth = paneWidth,
        textStart = freeWidth + columnPadding,
        textEnd = freeWidth + columnPadding,
        marginStart = freeWidth + columnMaxWidth,
        marginWidth = min(freeWidth - sideMarginOuterPadding, sideMarginMaxWidth),
    )
}
