package com.quare.bibleplanner.android.feature.read

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.text.TextLayoutResult

// Why: where a verse's words are on screen. The coordinates are read at each touch, so scrolling never leaves them old.
internal class VerseTextPlacement {
    var coordinates: LayoutCoordinates? = null

    // Why: state, so that the handles and the dotted line drawn from it are redrawn once the text is laid out again.
    var layout by mutableStateOf<TextLayoutResult?>(null)

    val isShown: Boolean
        get() = getAttachedCoordinates() != null && layout != null

    fun getVerticalDistance(positionInRoot: Offset): Float {
        val attached = getAttachedCoordinates() ?: return Float.MAX_VALUE
        val top = attached.localToRoot(Offset.Zero).y
        val bottom = top + attached.size.height
        return maxOf(top - positionInRoot.y, positionInRoot.y - bottom, 0f)
    }

    /*
     * Why: past the end of a wrapped line the layout answers with the offset after the line's last space, which is
     * already the next word's.
     */
    fun getOffset(positionInRoot: Offset): Int? {
        val attached = getAttachedCoordinates() ?: return null
        val safeLayout = layout ?: return null
        val position = attached.localPositionOf(
            sourceCoordinates = attached.findRootCoordinates(),
            relativeToSource = positionInRoot,
        )
        val line = safeLayout.getLineForVerticalPosition(position.y)
        return safeLayout.getOffsetForPosition(position).coerceIn(
            minimumValue = safeLayout.getLineStart(line),
            maximumValue = safeLayout.getLineEnd(
                lineIndex = line,
                visibleEnd = true,
            ),
        )
    }

    fun getCaretInRoot(
        offset: Int,
        isEnd: Boolean,
    ): Rect? {
        val attached = getAttachedCoordinates() ?: return null
        return layout
            ?.getHandleCaret(
                offset = offset,
                isEnd = isEnd,
            )?.translate(attached.localToRoot(Offset.Zero))
    }

    private fun getAttachedCoordinates(): LayoutCoordinates? = coordinates?.takeIf(LayoutCoordinates::isAttached)
}
