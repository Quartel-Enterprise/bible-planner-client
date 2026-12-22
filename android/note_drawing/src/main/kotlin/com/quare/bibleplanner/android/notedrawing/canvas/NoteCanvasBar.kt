package com.quare.bibleplanner.android.notedrawing.canvas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.quare.bibleplanner.android.notedrawing.R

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
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            NoteCanvasToolRow(
                selectedTool = state.selectedTool,
                onToolClick = state::selectTool,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            NoteCanvasHistoryRow(
                canUndo = state.canUndo,
                canRedo = state.canRedo,
                onUndoClick = state::undo,
                onRedoClick = state::redo,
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
