package com.quare.bibleplanner.android.feature.books

import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.Dp

internal data class BookGridCardStyle(
    val tileHeight: Dp,
    val iconSize: Dp,
    val iconAlignment: Alignment,
    val iconStartPadding: Dp,
    val contentPadding: Dp,
    val coverCheckSize: Dp,
    val coverCheckPadding: Dp,
    val isCompact: Boolean,
)
