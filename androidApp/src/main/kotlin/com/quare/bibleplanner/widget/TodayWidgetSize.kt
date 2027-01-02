package com.quare.bibleplanner.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

// Why: from one row of the home screen's grid to a tall card. Android draws the largest one that fits the widget.
internal enum class TodayWidgetSize(
    val minSize: DpSize,
) {
    STRIP(
        DpSize(
            width = 110.dp,
            height = 40.dp,
        ),
    ),
    SQUARE(
        DpSize(
            width = 110.dp,
            height = 110.dp,
        ),
    ),
    WIDE(
        DpSize(
            width = 230.dp,
            height = 110.dp,
        ),
    ),
    LARGE(
        DpSize(
            width = 230.dp,
            height = 180.dp,
        ),
    ),
}
