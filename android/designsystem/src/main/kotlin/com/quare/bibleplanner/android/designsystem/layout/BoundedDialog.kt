package com.quare.bibleplanner.android.designsystem.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.quare.bibleplanner.android.designsystem.fold.foldHalfDialog

private const val MAX_HEIGHT_FRACTION = 0.9f
private val sideMargin = 24.dp

@Composable
fun BoundedDialog(
    onDismissRequest: () -> Unit,
    maxWidth: Dp,
    isTapOutsideIgnored: Boolean = false,
    content: @Composable () -> Unit,
) {
    // Why: read outside the dialog, whose own window only wraps what it holds.
    val windowSize = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize
            .toSize()
            .toDpSize()
    }
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            dismissOnClickOutside = !isTapOutsideIgnored,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Box(
            modifier = Modifier
                // Why: on a half opened foldable the dialog takes one half instead of lying across the hinge.
                .foldHalfDialog()
                // Why: a narrower width, not a padding, so a tap on the margin is still outside the dialog.
                .widthIn(max = min(maxWidth, windowSize.width - sideMargin * 2))
                .fillMaxWidth()
                .heightIn(max = windowSize.height * MAX_HEIGHT_FRACTION),
        ) {
            content()
        }
    }
}
