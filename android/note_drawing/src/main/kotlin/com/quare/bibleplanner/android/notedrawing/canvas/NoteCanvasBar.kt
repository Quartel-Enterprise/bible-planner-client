package com.quare.bibleplanner.android.notedrawing.canvas

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.quare.bibleplanner.android.notedrawing.R
import com.quare.bibleplanner.android.notedrawing.model.NoteCanvasTool

// Why: a flow, so with large text the actions go under the tools instead of being cut.
@Composable
fun NoteCanvasBar(
    state: NoteCanvasState,
    onClearClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        NoteCanvasToolRow(
            selectedTool = state.selectedTool,
            onToolClick = state::selectTool,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            HistoryButton(
                icon = Icons.AutoMirrored.Rounded.Undo,
                labelRes = R.string.note_canvas_undo,
                isEnabled = state.canUndo,
                onClick = state::undo,
            )
            HistoryButton(
                icon = Icons.AutoMirrored.Rounded.Redo,
                labelRes = R.string.note_canvas_redo,
                isEnabled = state.canRedo,
                onClick = state::redo,
            )
            TextButton(
                enabled = state.noteDrawing != null,
                onClick = onClearClick,
            ) {
                Text(text = stringResource(R.string.note_canvas_clear))
            }
        }
    }
}

@Composable
private fun NoteCanvasToolRow(
    selectedTool: NoteCanvasTool,
    onToolClick: (NoteCanvasTool) -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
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
