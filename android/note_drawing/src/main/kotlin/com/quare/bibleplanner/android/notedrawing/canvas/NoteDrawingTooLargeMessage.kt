package com.quare.bibleplanner.android.notedrawing.canvas

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.quare.bibleplanner.android.notedrawing.R

@Composable
fun NoteDrawingTooLargeMessage() {
    Text(
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        text = stringResource(R.string.note_canvas_too_large),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
    )
}
