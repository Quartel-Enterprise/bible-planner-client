package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RemoveDone
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.theme.displaySerifFontFamily
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLinkShareMethod
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLinkShareSource
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowDownload
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeTranscriptLineUiModel
import kotlin.time.Duration

private const val SECONDS_PER_MINUTE = 60
private val pillShape = RoundedCornerShape(20.dp)
private val pillHeight = 40.dp
private val iconPillWidth = 48.dp
private val pillIconSize = 20.dp

/*
 * Why: the episode under the stage, in every layout: its title, where it sits in the book and the series, what can be
 * done to it and its parts.
 */
@Composable
internal fun EpisodeWatchDetailsSection(
    state: EpisodePlayerUiState.Loaded,
    spacing: Dp,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        EpisodeWatchHeadingColumn(state = state)
        EpisodeWatchActionsRow(
            state = state,
            onEvent = onEvent,
        )
        EpisodeWatchPartsCard(
            state = state,
            onEvent = onEvent,
        )
    }
}

// Why: the episode's title in the serif display font, with where it sits in the book and the series.
@Composable
internal fun EpisodeWatchHeadingColumn(
    state: EpisodePlayerUiState.Loaded,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = state.title,
            style = MaterialTheme.typography.headlineSmall,
            fontFamily = displaySerifFontFamily,
            fontWeight = FontWeight.SemiBold,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = state.toMetaText(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/*
 * Why: none is filled, as the page keeps one accent (the progress); downloading, the transcript and sharing are icons
 * alone, and marking as completed keeps its words, since what it does is less obvious from a picture. Beside a tabs
 * column the transcript button switches to its tab. Sharing hands the episode's link, Pro or not, to the system sheet.
 * The thumbs sit at the row's end, on its first line, as YouTube places them.
 */
@Composable
internal fun EpisodeWatchActionsRow(
    state: EpisodePlayerUiState.Loaded,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        EpisodeWatchActionsLayout(
            state = state,
            onEvent = onEvent,
            modifier = Modifier.weight(1f),
        )
        EpisodeWatchVotePill(
            vote = state.vote,
            onEvent = onEvent,
        )
    }
}

@Composable
private fun EpisodeWatchActionsLayout(
    state: EpisodePlayerUiState.Loaded,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pillColor = MaterialTheme.colorScheme.surfaceContainer
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        // Why: hidden where the platform keeps no downloads, so no empty pill is left behind.
        if (state.download != EpisodeRowDownload.Hidden) {
            Box(
                modifier = Modifier
                    .width(iconPillWidth)
                    .height(pillHeight)
                    .clip(pillShape)
                    .background(pillColor),
                contentAlignment = Alignment.Center,
            ) {
                EpisodeRowDownloadButton(
                    episodeNumber = state.episodeNumber,
                    download = state.download,
                    onDownloadClick = { onEvent(EpisodePlayerUiEvent.OnDownloadClick(state.episodeNumber)) },
                    onCancelClick = { onEvent(EpisodePlayerUiEvent.OnCancelDownloadClick(state.episodeNumber)) },
                    onDeleteClick = { onEvent(EpisodePlayerUiEvent.OnDeleteDownloadClick(state.episodeNumber)) },
                )
            }
        }
        IconButton(
            onClick = {
                onEvent(
                    if (state.isTranscriptOpen) {
                        EpisodePlayerUiEvent.OnTranscriptClose
                    } else {
                        EpisodePlayerUiEvent.OnTranscriptOpen
                    },
                )
            },
            shape = pillShape,
            colors = IconButtonDefaults.iconButtonColors(containerColor = pillColor),
            modifier = Modifier
                .width(iconPillWidth)
                .height(pillHeight),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Notes,
                contentDescription = stringResource(R.string.episode_player_transcript),
                modifier = Modifier.size(pillIconSize),
            )
        }
        val context = LocalContext.current
        IconButton(
            onClick = {
                val isOpened = context.openEpisodeShareSheet(
                    link = state.shareLink,
                    title = state.title,
                )
                if (isOpened) {
                    onEvent(
                        EpisodePlayerUiEvent.OnLinkShare(
                            bookId = state.bookId,
                            episodeNumber = state.episodeNumber,
                            method = EpisodeLinkShareMethod.SHARE_SHEET,
                            source = EpisodeLinkShareSource.SHARE_BUTTON,
                            hasStartTime = false,
                        ),
                    )
                }
            },
            shape = pillShape,
            colors = IconButtonDefaults.iconButtonColors(containerColor = pillColor),
            modifier = Modifier
                .width(iconPillWidth)
                .height(pillHeight),
        ) {
            Icon(
                imageVector = Icons.Rounded.Share,
                contentDescription = stringResource(R.string.episode_player_share),
                modifier = Modifier.size(pillIconSize),
            )
        }
        FilledTonalButton(
            onClick = {
                onEvent(
                    EpisodePlayerUiEvent.OnFinishedToggle(
                        episodeNumber = state.episodeNumber,
                        isFinished = !state.isFinished,
                    ),
                )
            },
            shape = pillShape,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = pillColor,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
            modifier = Modifier.heightIn(min = pillHeight),
        ) {
            Icon(
                imageVector = if (state.isFinished) Icons.Rounded.RemoveDone else Icons.Rounded.Check,
                contentDescription = null,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(18.dp),
            )
            Text(
                text = stringResource(
                    if (state.isFinished) R.string.episodes_mark_not_listened else R.string.episodes_mark_listened,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// Why: the transcript covers the series list while the stage above it keeps playing; the list follows the speech.
@Composable
internal fun EpisodeWatchTranscriptPanel(
    lines: List<EpisodeTranscriptLineUiModel>,
    currentLineNumber: Int?,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 16.dp,
                    end = 4.dp,
                    top = 8.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.episode_player_transcript),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            IconButton(onClick = { onEvent(EpisodePlayerUiEvent.OnTranscriptClose) }) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.episode_player_close_transcript),
                )
            }
        }
        EpisodeTranscriptList(
            lines = lines,
            currentLineNumber = currentLineNumber,
            onEvent = onEvent,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
        )
    }
}

// Why: "Genesis 1–2 · Episode 1 of 16 · 14 min", the parts the series hasn't loaded yet left out.
@Composable
private fun EpisodePlayerUiState.Loaded.toMetaText(): String {
    val episodeLabel = toEpisodeLabel()
    val duration = stringResource(
        R.string.episodes_duration_minutes,
        // Why: the minutes the series' row shows for this episode, so the two agree; the audio's own until the series loads.
        episodes.firstOrNull { row -> row.number == episodeNumber }?.durationMinutes ?: duration.toRoundedUpMinutes(),
    )
    return listOfNotNull(
        chaptersText(
            bookName = bookName,
            firstChapter = firstChapter,
            lastChapter = lastChapter,
        ),
        episodeLabel,
        duration,
    ).joinToString(META_SEPARATOR)
}

// Why: "Episode 1 of 16", or "Episode 1" until the series has loaded its count.
@Composable
internal fun EpisodePlayerUiState.Loaded.toEpisodeLabel(): String = episodeCount?.let { count ->
    stringResource(
        R.string.episode_player_episode_of,
        episodeNumber,
        count,
    )
} ?: stringResource(
    R.string.episode_player_episode,
    episodeNumber,
)

// Why: rounded up as the series' rows round theirs, so a short episode reads "1 min" rather than "0 min".
private fun Duration.toRoundedUpMinutes(): Int =
    ((inWholeSeconds + SECONDS_PER_MINUTE - 1) / SECONDS_PER_MINUTE).toInt()
