package com.quare.bibleplanner.android.feature.read

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.TextLayoutResult

// Why: one per line, and each ends with its last word, while the layout's own path for a range goes to the edge.
internal fun TextLayoutResult.getLineRects(
    start: Int,
    endExclusive: Int,
): List<Rect> {
    val firstLine = getLineForOffset(start)
    val lastLine = getLineForOffset(endExclusive - 1)
    return (firstLine..lastLine).map { line ->
        Rect(
            left = if (line == firstLine) {
                getHorizontalPosition(
                    offset = start,
                    usePrimaryDirection = true,
                )
            } else {
                getLineLeft(line)
            },
            top = getLineTop(line),
            right = if (line == lastLine) {
                getHorizontalPositionInLine(
                    offset = endExclusive,
                    line = line,
                )
            } else {
                getLineRight(line)
            },
            bottom = getLineBottom(line),
        )
    }
}
