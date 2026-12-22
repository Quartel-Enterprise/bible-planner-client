package com.quare.bibleplanner.android.notedrawing.canvas

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// Why: no Clear here, since a margin has no one note for it; the eraser and the note's own sheet take a drawing away.
@Composable
fun NoteCanvasPill(
    state: NoteCanvasGroupState<*>,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NoteCanvasToolRow(
                selectedTool = state.selectedTool,
                onToolClick = state::selectTool,
            )
            VerticalDivider(modifier = Modifier.height(24.dp).padding(horizontal = 4.dp))
            NoteCanvasHistoryRow(
                canUndo = state.canUndo,
                canRedo = state.canRedo,
                onUndoClick = state::undo,
                onRedoClick = state::redo,
            )
        }
    }
}
