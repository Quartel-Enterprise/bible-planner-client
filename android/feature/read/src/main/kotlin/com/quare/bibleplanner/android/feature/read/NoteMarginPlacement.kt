package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp

// Why: text and notes are one list, so they scroll together, and this is where each goes across it.
internal data class NoteMarginPlacement(
    val state: NoteMarginState,
    val readerPaneWidth: Dp,
    val textStart: Dp,
    val textEnd: Dp,
    val marginStart: Dp,
    val marginWidth: Dp,
)

internal fun Modifier.noteMarginTextPadding(placement: NoteMarginPlacement?): Modifier = if (placement == null) {
    this
} else {
    keepPenFromScrolling().padding(
        start = placement.textStart,
        end = placement.textEnd,
    )
}
