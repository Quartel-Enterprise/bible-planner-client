package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.date.toClockText
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeTranscriptLineUiModel
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/*
 * Why: the hint sits above the lines as the list's first item, and the line before the current one stays in view;
 * a person scrolling the transcript reads on for a while before it follows the speech again.
 */
private const val LINES_ABOVE_CURRENT = 1
private const val HINT_ITEMS = 1
private val manualScrollFollowPause = 4.seconds

// Why: the transcript follows the line being spoken, keeping the one before it in view as context.
@Composable
internal fun EpisodeTranscriptList(
    lines: List<EpisodeTranscriptLineUiModel>,
    currentLineNumber: Int?,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val listState = rememberLazyListState()
    val currentIndex = lines.indexOfFirst { line -> line.number == currentLineNumber }
    // Why: a plain holder, since the end of a drag only matters to the next follow and must not recompose.
    val follow = remember { TranscriptFollow() }
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is DragInteraction.Start -> follow.positionAtDrag = listState.position

                is DragInteraction.Stop, is DragInteraction.Cancel ->
                    follow.pausedUntil = TimeSource.Monotonic.markNow() + manualScrollFollowPause
            }
        }
    }
    LaunchedEffect(currentIndex) {
        // Why: in theater mode a drag on the list may only move the page around it, which is no reason to stop following.
        val isPaused = follow.pausedUntil?.hasNotPassedNow() == true && listState.position != follow.positionAtDrag
        if (currentIndex >= 0 && !listState.isScrollInProgress && !isPaused) {
            listState.animateScrollToItem(
                (currentIndex + HINT_ITEMS - LINES_ABOVE_CURRENT).coerceAtLeast(0),
            )
        }
    }
    // Why: the state is rebuilt ten times a second while the transcript only changes with the episode.
    val speakerIndexes = remember(lines) {
        lines
            .map(EpisodeTranscriptLineUiModel::speakerId)
            .distinct()
            .withIndex()
            .associate { (index, speakerId) -> speakerId to index }
    }
    LazyColumn(
        modifier = modifier,
        state = listState,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        contentPadding = contentPadding,
    ) {
        item {
            Text(
                modifier = Modifier.padding(bottom = 8.dp),
                text = stringResource(R.string.episode_player_transcript_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(
            items = lines,
            key = EpisodeTranscriptLineUiModel::number,
        ) { line ->
            TranscriptLine(
                line = line,
                isCurrent = line.number == currentLineNumber,
                // Why: each voice keeps its own color, so a conversation reads at a glance.
                speakerColor = if (speakerIndexes.getValue(line.speakerId) % 2 == 0) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.tertiary
                },
                onClick = { onEvent(EpisodePlayerUiEvent.OnTranscriptLineClick(line.number)) },
            )
        }
    }
}

private val LazyListState.position: Pair<Int, Int>
    get() = firstVisibleItemIndex to firstVisibleItemScrollOffset

private class TranscriptFollow {
    var pausedUntil: TimeMark? = null
    var positionAtDrag: Pair<Int, Int>? = null
}

@Composable
private fun TranscriptLine(
    line: EpisodeTranscriptLineUiModel,
    isCurrent: Boolean,
    speakerColor: Color,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val background = if (isCurrent) colorScheme.secondaryContainer else Color.Transparent
    val textColor = if (isCurrent) colorScheme.onSecondaryContainer else colorScheme.onSurface
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(background)
            .clickable(
                role = Role.Button,
                onClick = onClick,
            ).padding(
                horizontal = 12.dp,
                vertical = 8.dp,
            ),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = line.speakerName,
                style = MaterialTheme.typography.labelLarge,
                color = if (isCurrent) colorScheme.onSecondaryContainer else speakerColor,
            )
            Text(
                text = line.start.toClockText(),
                style = MaterialTheme.typography.labelMedium,
                color = if (isCurrent) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = line.text,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
            color = textColor,
        )
    }
}
