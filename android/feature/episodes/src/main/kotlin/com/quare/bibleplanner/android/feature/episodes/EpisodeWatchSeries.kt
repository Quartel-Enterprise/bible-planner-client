package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DownloadDone
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.episode.EpisodeTile
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowDownload
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowPlayback
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowUiModel

private const val EN_DASH = "–"
private const val WORD_JOINER = '⁠'
private const val NO_BREAK_SPACE = ' '
private val rowShape = RoundedCornerShape(16.dp)
private val rowMinHeight = 79.dp
private val thumbnailWidth = 112.dp

// Why: the book's name and how many of its episodes are completed, above the whole series.
@Composable
internal fun EpisodeWatchSeriesHeader(
    bookName: String,
    finishedCount: Int?,
    episodeCount: Int?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            text = bookName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .alignByBaseline()
                .semantics { heading() },
        )
        if (finishedCount != null && episodeCount != null) {
            Text(
                text = stringResource(
                    R.string.episode_player_series_finished,
                    finishedCount,
                    episodeCount,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.alignByBaseline(),
            )
        }
    }
}

/*
 * Why: an episode of the series under the stage, with the series screen's tile (progress, completed, Pro); the one on
 * screen is highlighted and says whether it plays, and a tap plays another without leaving the page.
 */
@Composable
internal fun EpisodeWatchRow(
    row: EpisodeRowUiModel,
    bookName: String,
    isCurrent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stateText = row.toStateText()
    Surface(
        onClick = onClick,
        shape = rowShape,
        color = if (isCurrent) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
        contentColor = if (isCurrent) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                selected = isCurrent
                if (stateText.isNotEmpty()) stateDescription = stateText
            },
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = rowMinHeight)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EpisodeTile(
                episodeNumber = row.number,
                progressPercent = row.progressPercent,
                isFinished = row.isFinished,
                isLocked = row.isLocked,
                imageUrl = row.thumbnailUrl,
                modifier = Modifier.width(thumbnailWidth),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (isCurrent) CurrentEpisodeKickerRow(row.playback)
                Text(
                    text = stringResource(
                        R.string.episode_player_row_title,
                        row.number,
                        row.title,
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = row.toPassageMetaText(bookName),
                    // Why: a long book's line wraps on a small phone, and a plain break leaves "min" alone below it.
                    style = MaterialTheme.typography.bodySmall.copy(lineBreak = LineBreak.Heading),
                    color = if (isCurrent) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            if (row.download == EpisodeRowDownload.Downloaded) {
                Icon(
                    imageVector = Icons.Outlined.DownloadDone,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

// Why: the row of the episode on screen says it plays or is paused, with the bars the mini player shows.
@Composable
private fun CurrentEpisodeKickerRow(playback: EpisodeRowPlayback) {
    val labelRes = when (playback) {
        EpisodeRowPlayback.PLAYING, EpisodeRowPlayback.LOADING -> R.string.episodes_state_playing
        EpisodeRowPlayback.PAUSED -> R.string.episodes_state_paused
        EpisodeRowPlayback.NONE -> null
    } ?: return
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clearAndSetSemantics {},
    ) {
        Icon(
            imageVector = Icons.Rounded.GraphicEq,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = stringResource(labelRes).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
        )
    }
}

/*
 * Why: the drawings fill their whole frame, so the length goes in the text ("Genesis 3–5 · 15 min"), not over them.
 * Where the line wraps, the balanced break alone may still split "3–5" after its dash or "15 min" at its space, so a
 * word joiner and no-break spaces keep each of them whole, as on Apple.
 */
@Composable
private fun EpisodeRowUiModel.toPassageMetaText(bookName: String): String {
    val passage = chaptersText(
        bookName = bookName,
        firstChapter = firstChapter,
        lastChapter = lastChapter,
    ) ?: stringResource(R.string.episodes_part_introduction)
    val duration = stringResource(
        R.string.episodes_duration_minutes,
        durationMinutes,
    )
    val wholePassage = passage.replace(EN_DASH, "$EN_DASH$WORD_JOINER")
    val wholeDuration = duration.replace(' ', NO_BREAK_SPACE)
    return "$wholePassage$NO_BREAK_SPACE· $wholeDuration"
}
