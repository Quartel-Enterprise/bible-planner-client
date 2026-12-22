package com.quare.bibleplanner.android.designsystem.sheet

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.layout.BoundedDialog

private val dialogShape = RoundedCornerShape(28.dp)
private val contentTopPadding = 24.dp

@Composable
internal fun SheetDialog(
    onDismissRequest: () -> Unit,
    maxWidth: Dp,
    isTapOutsideIgnored: Boolean,
    content: @Composable () -> Unit,
) {
    BoundedDialog(
        onDismissRequest = onDismissRequest,
        maxWidth = maxWidth,
        isTapOutsideIgnored = isTapOutsideIgnored,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = dialogShape,
            // Why: the sheet's own color, so the content looks the same in both forms.
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Box(modifier = Modifier.padding(top = contentTopPadding)) {
                // Why: only the sheet the scene marked is a dialog, never one opened from inside it.
                CompositionLocalProvider(LocalSheetForm provides SheetForm.BOTTOM_SHEET, content = content)
            }
        }
    }
}
