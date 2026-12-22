package com.quare.bibleplanner.android.feature.read

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

private val caretWidth = 2.dp
internal val phraseHandleRadius = 7.dp
private val handleCenterBelowLine = 3.dp

/*
 * Why: the end is exclusive, so on a phrase that ends a wrapped line it already is the next line's start; its handle
 * hangs on the line of the last selected letter. Null while the layout still is an older, shorter text's.
 */
internal fun TextLayoutResult.getHandleCaret(
    offset: Int,
    isEnd: Boolean,
): Rect? {
    if (offset !in 0..layoutInput.text.length) return null
    val line = getLineForOffset(if (isEnd) (offset - 1).coerceAtLeast(0) else offset)
    val x = getHorizontalPositionInLine(
        offset = offset,
        line = line,
    )
    return Rect(
        left = x,
        top = getLineTop(line),
        right = x,
        bottom = getLineBottom(line),
    )
}

internal fun TextLayoutResult.getHorizontalPositionInLine(
    offset: Int,
    line: Int,
): Float {
    val visibleEnd = getLineEnd(
        lineIndex = line,
        visibleEnd = true,
    )
    return if (offset >= visibleEnd) {
        getLineRight(line)
    } else {
        getHorizontalPosition(
            offset = offset,
            usePrimaryDirection = true,
        )
    }
}

internal fun Density.getHandleCenter(caret: Rect): Offset = Offset(
    x = caret.left,
    y = caret.bottom + handleCenterBelowLine.toPx(),
)

internal fun DrawScope.drawPhraseHandle(
    caret: Rect,
    color: Color,
) {
    drawLine(
        color = color,
        start = caret.topLeft,
        end = caret.bottomLeft,
        strokeWidth = caretWidth.toPx(),
    )
    drawCircle(
        color = color,
        radius = phraseHandleRadius.toPx(),
        center = getHandleCenter(caret),
    )
}
