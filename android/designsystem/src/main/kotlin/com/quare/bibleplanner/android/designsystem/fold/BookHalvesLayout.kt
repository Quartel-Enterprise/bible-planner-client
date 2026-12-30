package com.quare.bibleplanner.android.designsystem.fold

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * Why: opened like a book, a page's text ends at the hinge and goes on after it, so no line crosses it. The split is
 * measured from the window's start edge, and the page may start after a side inset. A page with a single thing to
 * show (its progress, an error) leaves the second half empty.
 */
@Composable
fun BookHalvesLayout(
    split: WindowFoldPaneSplit,
    startInset: Dp,
    end: @Composable () -> Unit,
    modifier: Modifier = Modifier,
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

/*
 * Why: what a page centers at its bottom (a snackbar) would lie across the hinge, so it goes to the second half. The
 * page's Scaffold already starts it after the side inset.
 */
fun Modifier.bookEndHalf(
    split: WindowFoldPaneSplit?,
    startInset: Dp,
): Modifier = if (split == null) {
    this
} else {
    padding(start = (split.endPaneStart - startInset).coerceAtLeast(0.dp))
}

/*
 * Why: a top bar runs across both halves, and a long title in it would cross the hinge. The bar keeps its title clear
 * of its actions, so an empty one as wide as what follows the first half ends the title there. The bar must span the
 * window, as the split does.
 */
@Composable
fun BookTopBarEndSpacer(split: WindowFoldPaneSplit) {
    val windowWidth = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width
            .toDp()
    }
    Spacer(modifier = Modifier.width(windowWidth - split.startPaneWidth))
}
