package com.quare.bibleplanner.android.designsystem.fold

import android.view.Window
import android.view.WindowManager.LayoutParams.MATCH_PARENT
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.R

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
 * Why: the width a dialog's window opened with, kept on the window itself the first time it is read. The modifier may be
 * composed again over a window it already made narrower, and that width is not the one to go back to.
 */
internal fun Window.getDefaultWidthPx(): Int = decorView.getTag(R.id.dialog_window_default_width) as? Int
    ?: attributes.width.also { width -> decorView.setTag(R.id.dialog_window_default_width, width) }
