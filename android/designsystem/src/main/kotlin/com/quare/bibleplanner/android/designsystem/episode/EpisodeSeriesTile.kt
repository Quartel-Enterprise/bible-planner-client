package com.quare.bibleplanner.android.designsystem.episode

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.cover.CoverImage
import com.quare.bibleplanner.android.designsystem.cover.CoverSegment
import com.quare.bibleplanner.android.designsystem.cover.rememberAreCoversMoving
import com.quare.bibleplanner.android.designsystem.cover.rememberCoverCompositions
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.model.book.BookId
import software.quare.loadable.Loadable

private val seriesIconSize = 24.dp

/*
 * Why: decorative, so it says nothing to a screen reader; the row beside it names the series. movingBookId is the book
 * whose animation takes the picture's place once the device has it, null where the cover doesn't move. Without a picture
 * there is no cover to move either.
 */
@Composable
fun EpisodeSeriesTile(
    imageUrl: String?,
    movingBookId: BookId?,
    modifier: Modifier = Modifier,
) {
    // Why: asking for the animation downloads the pack of all the series, so only a cover that will move asks for it.
    val isMoving = rememberAreCoversMoving(areCoverAnimationsEnabled = movingBookId != null && imageUrl != null)
    Box(
        modifier = modifier.episodeArtFrame(),
        contentAlignment = Alignment.Center,
    ) {
        if (isMoving && movingBookId != null) {
            MovingSeriesArtImage(
                imageUrl = imageUrl,
                bookId = movingBookId,
            )
        } else {
            SeriesArtImage(imageUrl = imageUrl)
        }
    }
}

// Why: the animation's first frame is the picture's own drawing, so one takes the other's place with nothing to blend.
@Composable
private fun BoxScope.MovingSeriesArtImage(
    imageUrl: String?,
    bookId: BookId,
) {
    val compositions = rememberCoverCompositions(
        bookId = bookId,
        kind = CoverKind.SERIES,
    )
    val loadedCompositions = (compositions as? Loadable.Loaded)?.value
    if (loadedCompositions == null) {
        SeriesArtImage(imageUrl = imageUrl)
    } else {
        CoverImage(
            compositions = loadedCompositions,
            readShare = 1f,
            segment = CoverSegment.LOOP,
            isMoving = true,
            modifier = Modifier.matchParentSize(),
            isAtFileFrameRate = true,
        )
    }
}

@Composable
private fun BoxScope.SeriesArtImage(imageUrl: String?) {
    EpisodeArtImage(
        imageUrl = imageUrl,
        fallback = {
            Icon(
                imageVector = Icons.Default.SmartDisplay,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(seriesIconSize),
            )
        },
    )
}
