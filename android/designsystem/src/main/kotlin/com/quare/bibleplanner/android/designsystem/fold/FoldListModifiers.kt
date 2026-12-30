package com.quare.bibleplanner.android.designsystem.fold

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Why: the lists and the search bars over them share their sides, so both stay aligned.
val foldListSidePadding = 16.dp
private val topBarMaxWidth = 800.dp

// Why: the columns are measured from the screen's edges, and a list may sit inside the screen's side insets.
fun FoldListColumns.toInsideInsets(
    startInset: Dp,
    endInset: Dp,
): FoldListColumns = copy(
    startPadding = (startPadding - startInset).coerceAtLeast(0.dp),
    endPadding = (endPadding - endInset).coerceAtLeast(0.dp),
)

// Why: across a foldable's hinge the search and its buttons stay on the first half, clear of it.
fun Modifier.foldListTopBarWidth(foldColumns: FoldListColumns?): Modifier = if (foldColumns == null) {
    widthIn(max = topBarMaxWidth).fillMaxWidth()
} else {
    padding(start = foldColumns.startPadding - foldListSidePadding).width(foldColumns.columnWidth + foldListSidePadding)
}

// Why: the middle gap is never narrower than a hinge that takes room.
fun FoldListColumns?.toArrangement(columnSpacing: Dp): Arrangement.HorizontalOrVertical =
    Arrangement.spacedBy(maxOf(columnSpacing, this?.gap ?: 0.dp))
