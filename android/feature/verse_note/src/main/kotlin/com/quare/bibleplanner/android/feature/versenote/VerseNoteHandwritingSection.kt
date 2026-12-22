package com.quare.bibleplanner.android.feature.versenote

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.notedrawing.canvas.NoteCanvasBar
import com.quare.bibleplanner.android.notedrawing.canvas.NoteCanvasBox
import com.quare.bibleplanner.android.notedrawing.canvas.NoteCanvasState
import com.quare.bibleplanner.android.notedrawing.canvas.UnavailableNoteCanvasMessage
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.VerseNoteUiEvent
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.VerseNoteUiState

@Composable
internal fun VerseNoteHandwritingSection(
    uiState: VerseNoteUiState,
    canvasState: NoteCanvasState,
    canvasMinHeight: Dp,
    onEvent: (VerseNoteUiEvent) -> Unit,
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
            if (uiState.isDrawingTooLarge) {
                Text(
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    text = stringResource(R.string.verse_note_too_large),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            NoteCanvasBar(
                state = canvasState,
                onClearClick = { onEvent(VerseNoteUiEvent.OnClearDrawingClick) },
            )
        } else {
            UnavailableNoteCanvasMessage(
                drawingStatus = uiState.drawingStatus,
                minHeight = canvasMinHeight,
            )
        }
    }
}
