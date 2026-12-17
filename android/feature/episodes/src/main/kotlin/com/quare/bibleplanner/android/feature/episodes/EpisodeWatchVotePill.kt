package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent

private val votePillShape = RoundedCornerShape(20.dp)
private val votePillHeight = 40.dp
private val voteButtonWidth = 48.dp
private val voteIconSize = 20.dp

/*
 * Why: the thumbs up and down share one pill split by a line, as YouTube draws them, with no count: the chosen one is
 * filled. Tapping it again clears the vote; the ViewModel decides that, and opens the login when signed out.
 */
@Composable
internal fun EpisodeWatchVotePill(
    vote: EpisodeVoteModel?,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .height(votePillHeight)
            .clip(votePillShape)
            .background(MaterialTheme.colorScheme.surfaceContainer),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EpisodeVoteToggle(
            isChecked = vote == EpisodeVoteModel.LIKE,
            checkedIcon = Icons.Rounded.ThumbUp,
            uncheckedIcon = Icons.Outlined.ThumbUp,
            contentDescription = stringResource(R.string.episode_player_like),
            onClick = { onEvent(EpisodePlayerUiEvent.OnVoteClick(EpisodeVoteModel.LIKE)) },
        )
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(20.dp)
                .background(MaterialTheme.colorScheme.outlineVariant),
        )
        EpisodeVoteToggle(
            isChecked = vote == EpisodeVoteModel.DISLIKE,
            checkedIcon = Icons.Rounded.ThumbDown,
            uncheckedIcon = Icons.Outlined.ThumbDown,
            contentDescription = stringResource(R.string.episode_player_dislike),
            onClick = { onEvent(EpisodePlayerUiEvent.OnVoteClick(EpisodeVoteModel.DISLIKE)) },
        )
    }
}

@Composable
private fun EpisodeVoteToggle(
    isChecked: Boolean,
    checkedIcon: ImageVector,
    uncheckedIcon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    IconToggleButton(
        checked = isChecked,
        onCheckedChange = { onClick() },
        shape = votePillShape,
        modifier = Modifier
            .width(voteButtonWidth)
            .height(votePillHeight),
    ) {
        Icon(
            imageVector = if (isChecked) checkedIcon else uncheckedIcon,
            contentDescription = contentDescription,
            modifier = Modifier.size(voteIconSize),
        )
    }
}
