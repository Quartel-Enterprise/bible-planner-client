package com.quare.bibleplanner.android.feature.versenote

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.quare.bibleplanner.android.designsystem.dialog.AppAlertDialog

@Composable
internal fun ClearNoteDrawingDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AppAlertDialog(
        title = stringResource(R.string.verse_note_clear_title),
        text = stringResource(R.string.verse_note_clear_body),
        confirmText = stringResource(R.string.verse_note_clear_confirm),
        onConfirm = onConfirm,
        dismissText = stringResource(R.string.verse_note_clear_cancel),
        onDismiss = onDismiss,
        isDestructive = true,
    )
}
