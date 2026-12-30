package com.quare.bibleplanner.android.designsystem.fold

import android.view.WindowManager.LayoutParams.MATCH_PARENT
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

private val dialogWindowMinWidth = 360.dp

/*
 * Why: a dialog that opts out of the platform's default width (the date pickers, BoundedDialog) gets a window as wide
 * as the screen and centers its content inside it, and an offset moves nothing in a window with no room to move. Open
 * like a book such a window is made as wide as the half, so the offset puts it there. It is never narrower than a
 * date picker, whose width is fixed: in a narrower window its sides would be cut off.
 */
internal fun getDialogWindowWidthPx(
    half: WindowFoldHalf?,
    defaultWindowWidthPx: Int,
    density: Density,
): Int = if (half == null || half.isLyingFlat || defaultWindowWidthPx != MATCH_PARENT) {
    defaultWindowWidthPx
} else {
    with(density) { maxOf(half.width, dialogWindowMinWidth).roundToPx() }
}

/*
 * Why: only a window as wide as the screen is ever given a width of its own, so a window that has one had the full width
 * before, even when it is first seen here (the modifier composed again over a window it already sized).
 */
internal fun toDefaultWindowWidth(windowWidthPx: Int): Int = if (windowWidthPx > 0) MATCH_PARENT else windowWidthPx
