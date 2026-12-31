package com.quare.bibleplanner.android.feature.books

import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.feature.books.presentation.model.BookLayoutFormat

/*
 * Why: the dense card is too narrow for the chapter count, and its icon moves aside to leave the corner to the heart.
 * A large font widens it enough for the count.
 */
private val spaciousCardStyle = BookGridCardStyle(
    tileHeight = 100.dp,
    iconSize = 48.dp,
    iconAlignment = Alignment.Center,
    iconStartPadding = 0.dp,
    contentPadding = 12.dp,
    coverCheckSize = 26.dp,
    coverCheckPadding = 8.dp,
    isCompact = false,
)
private val mediumCardStyle = spaciousCardStyle.copy(
    tileHeight = 72.dp,
    iconSize = 36.dp,
    coverCheckSize = 22.dp,
    coverCheckPadding = 7.dp,
)
private val denseCardStyle = BookGridCardStyle(
    tileHeight = 48.dp,
    iconSize = 20.dp,
    iconAlignment = Alignment.CenterStart,
    iconStartPadding = 10.dp,
    contentPadding = 8.dp,
    coverCheckSize = 18.dp,
    coverCheckPadding = 5.dp,
    isCompact = true,
)
private val largeFontDenseCardStyle = denseCardStyle.copy(isCompact = false)

internal fun getBookGridCardStyle(
    layoutFormat: BookLayoutFormat,
    hasLargeFont: Boolean,
): BookGridCardStyle = when (layoutFormat) {
    BookLayoutFormat.List, BookLayoutFormat.Grid -> spaciousCardStyle
    BookLayoutFormat.GridMedium -> mediumCardStyle
    BookLayoutFormat.GridDense -> if (hasLargeFont) largeFontDenseCardStyle else denseCardStyle
}
