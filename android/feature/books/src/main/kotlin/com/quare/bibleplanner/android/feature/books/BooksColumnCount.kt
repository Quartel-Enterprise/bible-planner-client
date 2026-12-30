package com.quare.bibleplanner.android.feature.books

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.fold.FoldListColumns
import com.quare.bibleplanner.feature.books.presentation.model.BookLayoutFormat

// Why: the narrowest card across a hinge that still holds its icon beside the favorite button.
private val minFoldCardWidth = 72.dp

/*
 * Why: a phone shows 2, 3 or 4 cards to a line and a wider screen one more of each, while the list's rows get two
 * columns there. Across a foldable's hinge each half takes up to the phone's cards, as many as stay wide enough, so
 * the line holds an even number the hinge never cuts through.
 */
internal fun getBooksColumnCount(
    layoutFormat: BookLayoutFormat,
    isWide: Boolean,
    foldColumns: FoldListColumns?,
    gridSpacing: Dp,
): Int {
    val phoneGridColumns = when (layoutFormat) {
        BookLayoutFormat.List -> return if (isWide || foldColumns != null) 2 else 1
        BookLayoutFormat.Grid -> 2
        BookLayoutFormat.GridMedium -> 3
        BookLayoutFormat.GridDense -> 4
    }
    return when {
        foldColumns != null -> 2 * getCardsPerHalf(
            foldColumns = foldColumns,
            gridSpacing = gridSpacing,
            phoneGridColumns = phoneGridColumns,
        )

        isWide -> phoneGridColumns + 1

        else -> phoneGridColumns
    }
}

// Why: the grid has one gap for every column, as wide as the hinge when the hinge takes more room than the spacing.
private fun getCardsPerHalf(
    foldColumns: FoldListColumns,
    gridSpacing: Dp,
    phoneGridColumns: Int,
): Int {
    val spacing = maxOf(gridSpacing, foldColumns.gap)
    val contentWidth = foldColumns.columnWidth * 2 + foldColumns.gap
    val fitting = ((contentWidth + spacing) / ((minFoldCardWidth + spacing) * 2)).toInt()
    return fitting.coerceIn(2, phoneGridColumns)
}
