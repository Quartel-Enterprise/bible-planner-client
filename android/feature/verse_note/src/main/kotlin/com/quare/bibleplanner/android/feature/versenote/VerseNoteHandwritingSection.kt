package com.quare.bibleplanner.android.feature.versenote

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.notedrawing.canvas.NoteCanvasBox
import com.quare.bibleplanner.android.notedrawing.canvas.NoteCanvasState
import com.quare.bibleplanner.android.notedrawing.canvas.UnavailableNoteCanvasMessage
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.VerseNoteUiState

@Composable
internal fun VerseNoteHandwritingSection(
    uiState: VerseNoteUiState,
    canvasState: NoteCanvasState,
    canvasMinHeight: Dp,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (uiState.isDrawingEditable) {
            NoteCanvasBox(
                state = canvasState,
                minHeight = canvasMinHeight,
            )
        } else {
            UnavailableNoteCanvasMessage(
                drawingStatus = uiState.drawingStatus,
                minHeight = canvasMinHeight,
            )
        }
    }
}
