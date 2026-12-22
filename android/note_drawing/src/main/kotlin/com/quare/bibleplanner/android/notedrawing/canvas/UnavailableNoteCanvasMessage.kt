package com.quare.bibleplanner.android.notedrawing.canvas

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.notedrawing.R
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingStatus

/*
 * Why: a drawing that is on its way, or that a newer app wrote, says so in the canvas's place: an empty canvas would
 * look like the handwriting was lost, and writing on it would replace it.
 */
@Composable
fun UnavailableNoteCanvasMessage(
    drawingStatus: NoteDrawingStatus,
    minHeight: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(16.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        drawingStatus.toUnavailableMessageRes()?.let { messageRes ->
            Text(
                modifier = Modifier.padding(24.dp),
                text = stringResource(messageRes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

// Why: a margin's cell is as low as its verse, with no room for the canvas's own card.
@Composable
fun UnavailableNoteMarginMessage(
    drawingStatus: NoteDrawingStatus,
    modifier: Modifier = Modifier,
) {
    drawingStatus.toUnavailableMessageRes()?.let { messageRes ->
        Text(
            modifier = modifier,
            text = stringResource(messageRes),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@StringRes
private fun NoteDrawingStatus.toUnavailableMessageRes(): Int? = when (this) {
    NoteDrawingStatus.NOT_DOWNLOADED -> R.string.note_canvas_not_downloaded
    NoteDrawingStatus.UNSUPPORTED -> R.string.note_canvas_unsupported
    NoteDrawingStatus.NONE, NoteDrawingStatus.READY -> null
}
