package com.quare.bibleplanner.android.notedrawing.canvas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import com.quare.bibleplanner.android.notedrawing.R

private val canvasShape = RoundedCornerShape(16.dp)

/*
 * Why: a drawing scales by its width, so its height follows from the view's; a canvas shorter than minHeight is given
 * the rest of the room below what is written.
 */
@Composable
fun NoteCanvasBox(
    state: NoteCanvasState,
    minHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val canvasDescription = stringResource(R.string.note_canvas_description)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(canvasShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            // Why: a word that starts at the edge of the screen must not go back and lose what is written.
            .systemGestureExclusion()
            .semantics { contentDescription = canvasDescription },
        contentAlignment = Alignment.Center,
    ) {
        val drawing = state.noteDrawing
        val dpPerUnit = if (drawing == null) 1f else (maxWidth.value / drawing.canvasWidth).toFloat()
        val height = max(minHeight, ((drawing?.canvasHeight ?: 0.0) * dpPerUnit).dp)
        NoteCanvasSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(height),
            state = state,
            canvasWidth = (maxWidth.value / dpPerUnit).toDouble(),
            isPenOnly = false,
            getCanvasHeight = { (height.value / dpPerUnit).toDouble() },
            pixelsPerUnit = dpPerUnit * LocalDensity.current.density,
        )
        if (drawing == null) {
            Text(
                modifier = Modifier.padding(horizontal = 24.dp),
                text = stringResource(R.string.note_canvas_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
