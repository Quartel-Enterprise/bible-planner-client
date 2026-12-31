package com.quare.bibleplanner.android.feature.books

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.fold.FoldListColumns
import com.quare.bibleplanner.feature.books.presentation.model.BookLayoutFormat

/*
 * Why: the first is the narrowest card across a hinge that still holds its icon beside the favorite button. The second
 * is a medium card on a 360 dp phone, the narrowest that still reads well; a large font needs it that much wider.
 */
private val minFoldCardWidth = 72.dp
private val minLargeFontCardWidth = 104.dp
private const val MAX_FONT_SCALE_FOR_DENSE_GRIDS = 1.3f
private const val FEWEST_PHONE_GRID_COLUMNS = 2

/*
 * Why: a phone shows 2, 3 or 4 cards to a line and a wider screen one more of each, while the list's rows get two
 * columns there. Across a foldable's hinge each half takes up to the phone's cards, as many as stay wide enough, so
 * the line holds an even number the hinge never cuts through. A large font takes only the cards that stay wide enough
 * for it, since a narrower one cuts the book's name.
 */
internal fun getBooksColumnCount(
    layoutFormat: BookLayoutFormat,
    isWide: Boolean,
    foldColumns: FoldListColumns?,
    contentWidth: Dp,
    gridSpacing: Dp,
    fontScale: Float,
): Int {
    val phoneGridColumns = when (layoutFormat) {
        BookLayoutFormat.List -> return if (isWide || foldColumns != null) 2 else 1
        BookLayoutFormat.Grid -> FEWEST_PHONE_GRID_COLUMNS
        BookLayoutFormat.GridMedium -> 3
        BookLayoutFormat.GridDense -> 4
    }
    if (foldColumns != null) {
        return 2 * getCardsPerHalf(
            foldColumns = foldColumns,
            gridSpacing = gridSpacing,
            phoneGridColumns = phoneGridColumns,
            minCardWidth = if (isLargeBooksFont(fontScale)) minLargeFontCardWidth * fontScale else minFoldCardWidth,
        )
    }
    val densityColumns = if (isWide) phoneGridColumns + 1 else phoneGridColumns
    if (!isLargeBooksFont(fontScale)) return densityColumns
    val fitting = ((contentWidth + gridSpacing) / (minLargeFontCardWidth * fontScale + gridSpacing)).toInt()
    return fitting.coerceIn(FEWEST_PHONE_GRID_COLUMNS, densityColumns)
}

internal fun isLargeBooksFont(fontScale: Float): Boolean = fontScale > MAX_FONT_SCALE_FOR_DENSE_GRIDS

// Why: the grid has one gap for every column, as wide as the hinge when the hinge takes more room than the spacing.
private fun getCardsPerHalf(
    foldColumns: FoldListColumns,
    gridSpacing: Dp,
    phoneGridColumns: Int,
    minCardWidth: Dp,
): Int {
    val spacing = maxOf(gridSpacing, foldColumns.gap)
    val contentWidth = foldColumns.columnWidth * 2 + foldColumns.gap
    val fitting = ((contentWidth + spacing) / ((minCardWidth + spacing) * 2)).toInt()
    return fitting.coerceIn(FEWEST_PHONE_GRID_COLUMNS, phoneGridColumns)
}
