package com.quare.bibleplanner.android.feature.annotations

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.notedrawing.preview.NoteDrawingImage
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingContent
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationsUiEvent

private val previewMaxHeight = 72.dp

// Why: only the rows on screen keep their drawing loaded; the list tells the view model as each one comes and goes.
@Composable
internal fun AnnotationNoteDrawingBox(
    noteId: String,
    drawingContent: NoteDrawingContent?,
    onEvent: (AnnotationsUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnEvent by rememberUpdatedState(onEvent)
    DisposableEffect(noteId) {
        currentOnEvent(AnnotationsUiEvent.OnNoteDrawingShown(noteId))
        onDispose { currentOnEvent(AnnotationsUiEvent.OnNoteDrawingHidden(noteId)) }
    }
    if (drawingContent == null) return
    val noteDrawing = drawingContent.drawing
    if (noteDrawing == null) {
        // Why: one that hasn't arrived, or that this version can't read, still tells that the note has more to it.
        Text(
            modifier = modifier,
            text = stringResource(R.string.annotations_handwritten_note),
            style = MaterialTheme.typography.bodySmall,
            fontStyle = FontStyle.Italic,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        NoteDrawingImage(
            modifier = modifier,
            noteDrawing = noteDrawing,
            previewMaxHeight = previewMaxHeight,
        )
    }
}
