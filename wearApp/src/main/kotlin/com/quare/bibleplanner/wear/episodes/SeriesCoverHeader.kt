package com.quare.bibleplanner.wear.episodes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.quare.bibleplanner.core.books.util.getBookName
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeSeriesModel
import com.quare.bibleplanner.wear.component.CoverImage
import com.quare.bibleplanner.wear.component.SecondaryText
import com.quare.bibleplanner.wear.component.rememberCoverPainterOrNull

private const val CLOCK_SHADE_ALPHA = 0.5f
private const val TEXT_PADDING_FRACTION = 0.1f
private val bottomPadding = 4.dp

// Why: topPadding is what the first header keeps from the top without its cover; null for one further down the list.
@Composable
internal fun SeriesCoverHeader(
    series: WatchEpisodeSeriesModel,
    topPadding: Dp?,
    isAmbient: Boolean,
) {
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val textPadding = screenWidth * TEXT_PADDING_FRACTION
    val coverPainter = rememberCoverPainterOrNull(series.coverUrl)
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
                topShadeAlpha = if (topPadding == null) 1f else CLOCK_SHADE_ALPHA,
            )
        }
        Column(
            modifier = Modifier.padding(
                start = textPadding,
                end = textPadding,
                top = topPadding?.takeIf { coverPainter == null } ?: 0.dp,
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
