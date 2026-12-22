package com.quare.bibleplanner.android.notedrawing.preview

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.notedrawing.R
import com.quare.bibleplanner.android.notedrawing.canvas.NoteStrokesSurface
import com.quare.bibleplanner.android.notedrawing.canvas.rememberInkStrokeCache
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing

// Why: never larger than it was written, so a single word doesn't fill the row.
@Composable
fun NoteDrawingImage(
    noteDrawing: NoteDrawing,
    previewMaxHeight: Dp,
    modifier: Modifier = Modifier,
    themeInkColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val inkBounds = remember(noteDrawing) { noteDrawing.calculateInkBounds() } ?: return
    val previewDescription = stringResource(R.string.note_drawing_description)
    val inkStrokes = rememberInkStrokeCache(
        noteDrawing = noteDrawing,
        themeInkColor = themeInkColor,
    )
    BoxWithConstraints(modifier = modifier) {
        val dpPerUnit = minOf(
            maxWidth.value / inkBounds.width,
            previewMaxHeight.value / inkBounds.height,
            1f,
        )
        NoteStrokesSurface(
            modifier = Modifier
                .size(
                    width = (inkBounds.width * dpPerUnit).dp,
                    height = (inkBounds.height * dpPerUnit).dp,
                ).semantics { contentDescription = previewDescription },
            noteStrokes = noteDrawing.strokes,
            inkStrokes = inkStrokes,
            pixelsPerUnit = dpPerUnit * LocalDensity.current.density,
            origin = inkBounds.topLeft,
        )
    }
}
