package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.date.toClockText
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeTimelinePartUiModel

private val cardShape = RoundedCornerShape(20.dp)
private val rowShape = RoundedCornerShape(16.dp)
private val timeWidth = 48.dp
private val playingBarWidth = 3.dp
private val playingBarHeights = listOf(7.dp, 12.dp, 9.dp)

/*
 * Why: "In this episode", the episode's named parts under its actions; closed until opened, so the series stays in
 * view, and left out for an episode whose file names none.
 */
@Composable
internal fun EpisodeWatchPartsCard(
    state: EpisodePlayerUiState.Loaded,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.timelineParts.isEmpty()) return
    // Why: another episode starts with the section closed.
    var isExpanded by rememberSaveable(state.episodeNumber) { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        PartsHeaderRow(
            isExpanded = isExpanded,
            onClick = {
                isExpanded = !isExpanded
                onEvent(EpisodePlayerUiEvent.OnTimelinePartsToggle(isExpanded))
            },
        )
        AnimatedVisibility(visible = isExpanded) {
            Column(
                modifier = Modifier.padding(
                    start = 8.dp,
                    end = 8.dp,
                    bottom = 8.dp,
                ),
            ) {
                state.timelineParts.forEachIndexed { index, part ->
                    PartRow(
                        part = part,
                        isCurrent = index == state.currentTimelinePartIndex,
                        onClick = { onEvent(EpisodePlayerUiEvent.OnTimelinePartClick(part.lineNumber)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PartsHeaderRow(
    isExpanded: Boolean,
    onClick: () -> Unit,
) {
    val stateText = stringResource(
        if (isExpanded) R.string.episode_player_parts_expanded else R.string.episode_player_parts_collapsed,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(
                role = Role.Button,
                onClick = onClick,
            ).semantics { stateDescription = stateText }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.episode_player_parts),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        Icon(
            imageVector = if (isExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// Why: the current part is filled, as the transcript's current line is, with bars that say it is the one playing.
@Composable
private fun PartRow(
    part: EpisodeTimelinePartUiModel,
    isCurrent: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val currentText = stringResource(R.string.episode_player_part_current)
    val contentColor = if (isCurrent) colorScheme.onSecondaryContainer else colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(rowShape)
            .background(if (isCurrent) colorScheme.secondaryContainer else Color.Transparent)
            .clickable(
                role = Role.Button,
                onClick = onClick,
            ).semantics { if (isCurrent) stateDescription = currentText }
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = part.start.toClockText(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (isCurrent) contentColor else colorScheme.primary,
            maxLines = 1,
            softWrap = false,
            // Why: at a large font size the time widens its column rather than wrapping "12:34" in two.
            modifier = Modifier.widthIn(min = timeWidth),
        )
        Text(
            text = part.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
            color = contentColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 10.dp),
        )
        if (isCurrent) PlayingBarsRow(color = contentColor)
    }
}

@Composable
private fun PlayingBarsRow(color: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.height(playingBarHeights.max()),
    ) {
        playingBarHeights.forEach { height ->
            Box(
                modifier = Modifier
                    .width(playingBarWidth)
                    .height(height)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color),
            )
        }
    }
}
