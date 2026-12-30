package com.quare.bibleplanner.android.designsystem.fold

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val sidePadding = 16.dp
private val minScreenWidth = 600.dp
private val minColumnWidth = 200.dp
private val flatFoldMinWindowWidth = 840.dp

/*
 * Why: on a foldable opened like a book a list fills two halves that mirror each other around the hinge, so its
 * groups carry on across it and no row or card is drawn over it. A fold lying flat divides nothing, so it only
 * shapes a window wide enough for two columns of its own. The screen ends at the window's end edge, after the rail,
 * so its place comes from the two widths instead of its position, which moves during navigation transitions. Null
 * when the fold doesn't cross this screen (an item open in the panel beside the list takes the other half), or
 * leaves too little room on one side. The fold's bounds are in the window's left-to-right pixels, while the columns
 * are laid out from the start edge, which is the right one in a right-to-left layout.
 */
internal fun createFoldListColumns(
    fold: WindowFold?,
    screenWidthPx: Int,
    windowWidthPx: Int,
    density: Density,
    layoutDirection: LayoutDirection,
): FoldListColumns? {
    if (fold == null || screenWidthPx == 0 || fold.orientation != WindowFoldOrientation.VERTICAL) return null
    val screenStartPx = windowWidthPx - screenWidthPx
    val isLtr = layoutDirection == LayoutDirection.Ltr
    val hingeStartPx = (if (isLtr) fold.bounds.left else windowWidthPx - fold.bounds.right) - screenStartPx
    val hingeEndPx = (if (isLtr) fold.bounds.right else windowWidthPx - fold.bounds.left) - screenStartPx
    return with(density) {
        val screenWidth = screenWidthPx.toDp()
        val hingeStart = hingeStartPx.toDp()
        val hingeEnd = hingeEndPx.toDp()
        val columnWidth = minOf(hingeStart, screenWidth - hingeEnd) - sidePadding
        val dividesWindow = fold.isHalfOpened || windowWidthPx.toDp() >= flatFoldMinWindowWidth
        if (!dividesWindow || screenWidth < minScreenWidth || columnWidth < minColumnWidth) {
            null
        } else {
            FoldListColumns(
                startPadding = hingeStart - columnWidth,
                endPadding = screenWidth - hingeEnd - columnWidth,
                columnWidth = columnWidth,
                gap = hingeEnd - hingeStart,
            )
        }
    }
}
