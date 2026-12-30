package com.quare.bibleplanner.wear.episodes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.quare.bibleplanner.core.books.util.getBookName
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeSeriesModel
import com.quare.bibleplanner.wear.component.COVER_CLOCK_SHADE_ALPHA
import com.quare.bibleplanner.wear.component.COVER_TEXT_PADDING_FRACTION
import com.quare.bibleplanner.wear.component.CoverImage
import com.quare.bibleplanner.wear.component.SecondaryText
import com.quare.bibleplanner.wear.component.rememberCoverPainterOrNull

private val bottomPadding = 4.dp

@Composable
internal fun SeriesCoverHeader(
    series: WatchEpisodeSeriesModel,
    isFirst: Boolean,
    isAmbient: Boolean,
    onCoverFailed: () -> Unit,
) {
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val textPadding = screenWidth * COVER_TEXT_PADDING_FRACTION
    val coverPainter = rememberCoverPainterOrNull(series.coverUrl)
    LaunchedEffect(coverPainter == null) {
        if (coverPainter == null) onCoverFailed()
    }
    Box(
        modifier = Modifier.requiredWidth(screenWidth),
        contentAlignment = Alignment.BottomCenter,
    ) {
        coverPainter?.let { painter ->
            CoverImage(
                painter = painter,
                // Why: transparent on the always-on screen instead of left out, so the list doesn't move.
                alpha = if (isAmbient) 0f else 1f,
                // Why: further down the list there is no clock over it, and its top edge fades into the row above.
                topShadeAlpha = if (isFirst) COVER_CLOCK_SHADE_ALPHA else 1f,
            )
        }
        Column(
            modifier = Modifier.padding(
                start = textPadding,
                end = textPadding,
                bottom = bottomPadding,
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = series.bookId.getBookName(),
                modifier = Modifier.semantics { heading() },
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium,
            )
            SecondaryText(text = series.getCompletedLabel())
        }
    }
}
