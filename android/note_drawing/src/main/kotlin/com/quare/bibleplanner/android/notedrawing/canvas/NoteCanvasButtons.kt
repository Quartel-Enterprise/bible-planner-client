package com.quare.bibleplanner.android.notedrawing.canvas

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.quare.bibleplanner.android.notedrawing.R
import com.quare.bibleplanner.android.notedrawing.model.NoteCanvasTool

@Composable
internal fun NoteCanvasToolRow(
    selectedTool: NoteCanvasTool,
    onToolClick: (NoteCanvasTool) -> Unit,
) {
    Row(modifier = Modifier.selectableGroup()) {
        NoteCanvasTool.entries.forEach { tool ->
            IconToggleButton(
                modifier = Modifier.semantics { role = Role.RadioButton },
                checked = tool == selectedTool,
                onCheckedChange = { onToolClick(tool) },
                colors = IconButtonDefaults.iconToggleButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
            ) {
                Icon(
                    painter = painterResource(tool.toIconRes()),
                    contentDescription = stringResource(tool.toLabelRes()),
                )
            }
        }
    }
}

@Composable
internal fun NoteCanvasHistoryRow(
    canUndo: Boolean,
    canRedo: Boolean,
    onUndoClick: () -> Unit,
    onRedoClick: () -> Unit,
) {
    Row {
        HistoryButton(
            icon = Icons.AutoMirrored.Rounded.Undo,
            labelRes = R.string.note_canvas_undo,
            isEnabled = canUndo,
            onClick = onUndoClick,
        )
        HistoryButton(
            icon = Icons.AutoMirrored.Rounded.Redo,
            labelRes = R.string.note_canvas_redo,
            isEnabled = canRedo,
            onClick = onRedoClick,
        )
    }
}

@Composable
private fun HistoryButton(
    icon: ImageVector,
    @StringRes labelRes: Int,
    isEnabled: Boolean,
    onClick: () -> Unit,
) {
    IconButton(
        enabled = isEnabled,
        onClick = onClick,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = stringResource(labelRes),
        )
    }
}

@DrawableRes
private fun NoteCanvasTool.toIconRes(): Int = when (this) {
    NoteCanvasTool.PEN -> R.drawable.note_canvas_pen
    NoteCanvasTool.MARKER -> R.drawable.note_canvas_marker
    NoteCanvasTool.ERASER -> R.drawable.note_canvas_eraser
}

@StringRes
private fun NoteCanvasTool.toLabelRes(): Int = when (this) {
    NoteCanvasTool.PEN -> R.string.note_canvas_pen
    NoteCanvasTool.MARKER -> R.string.note_canvas_marker
    NoteCanvasTool.ERASER -> R.string.note_canvas_eraser
}
