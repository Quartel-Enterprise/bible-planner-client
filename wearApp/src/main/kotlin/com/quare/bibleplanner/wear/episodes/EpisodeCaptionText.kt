package com.quare.bibleplanner.wear.episodes

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text

internal const val CAPTION_LINES = 2

// Why: the height of its lines stays taken, so the controls don't move with each caption.
@Composable
internal fun EpisodeCaptionText(caption: String?) {
    Text(
        text = caption.orEmpty(),
        textAlign = TextAlign.Center,
        minLines = CAPTION_LINES,
        maxLines = CAPTION_LINES,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.bodySmall,
    )
}
