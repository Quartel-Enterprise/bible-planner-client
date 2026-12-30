package com.quare.bibleplanner.android.designsystem.fold

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Why: the room a top bar gives its back button, with its own margins, before the title.
private val topBarNavigationWidth = 72.dp

/*
 * Why: opened like a book, a page's text ends at the hinge and goes on after it, so no line crosses it. The split is
 * measured from the window's start edge, and the page may start after a side inset. A page with a single thing to
 * show (its progress, an error) leaves the second half empty.
 */
@Composable
fun BookHalvesLayout(
    split: WindowFoldPaneSplit,
    startInset: Dp,
    modifier: Modifier = Modifier,
    end: @Composable () -> Unit = {},
    start: @Composable () -> Unit,
) {
    Row(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .width((split.startPaneWidth - startInset).coerceAtLeast(0.dp))
                .fillMaxHeight(),
        ) {
            start()
        }
        Spacer(modifier = Modifier.width(split.foldWidth))
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            end()
        }
    }
}

// Why: what a page centers at its bottom (a snackbar) would lie across the hinge, so it goes to the second half.
fun Modifier.bookEndHalf(split: WindowFoldPaneSplit?): Modifier = if (split == null) {
    this
} else {
    padding(start = split.startPaneWidth + split.foldWidth)
}

/*
 * Why: a top bar runs across both halves, and a long title in it would cross the hinge. The bar starts after its own
 * side insets, so they are taken from the title's room.
 */
@Composable
fun Modifier.bookStartHalfTitle(
    split: WindowFoldPaneSplit?,
    windowInsets: WindowInsets,
): Modifier = if (split == null) {
    this
} else {
    val startInset = windowInsets.asPaddingValues().calculateStartPadding(LocalLayoutDirection.current)
    widthIn(max = (split.startPaneWidth - startInset - topBarNavigationWidth).coerceAtLeast(0.dp))
}
