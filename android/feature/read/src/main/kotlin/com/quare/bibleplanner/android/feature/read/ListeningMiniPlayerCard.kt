package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.miniplayer.MiniPlayerCard
import com.quare.bibleplanner.android.designsystem.miniplayer.MiniPlayerCloseButton
import com.quare.bibleplanner.android.designsystem.miniplayer.MiniPlayerTitleColumn
import com.quare.bibleplanner.core.books.util.getChapterTitle
import com.quare.bibleplanner.core.books.util.getVerseReference
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningStatusModel
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningMiniPlayerUiEvent
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningPlayerUiModel
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiEvent
import com.quare.bibleplanner.feature.read.presentation.listening.toClockText

private val leadingSize = 44.dp

@Composable
internal fun ListeningMiniPlayerCard(
    player: ListeningPlayerUiModel,
    onEvent: (ListeningMiniPlayerUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    MiniPlayerCard(
        progress = player.progress.takeUnless { player.status.isNotice() },
        modifier = modifier,
    ) { isWide ->
        MiniPlayerRow(
            player = player,
            isLeadingShown = isWide,
            onEvent = onEvent,
        )
    }
}

private fun ListeningStatusModel.isNotice(): Boolean = toUnavailableCopy() != null ||
    this == ListeningStatusModel.INTERRUPTED ||
    this == ListeningStatusModel.NEXT_LOCKED

@Composable
private fun RowScope.MiniPlayerRow(
    player: ListeningPlayerUiModel,
    isLeadingShown: Boolean,
    onEvent: (ListeningMiniPlayerUiEvent) -> Unit,
) {
    val unavailableCopy = player.status.toUnavailableCopy()
    when {
        unavailableCopy != null -> UnavailableContent(
            player = player,
            copy = unavailableCopy,
            isLeadingShown = isLeadingShown,
            onEvent = onEvent,
        )

        player.status == ListeningStatusModel.PREPARING -> PreparingContent(
            player = player,
            onEvent = onEvent,
        )

        player.status == ListeningStatusModel.INTERRUPTED -> InterruptedContent(
            player = player,
            onEvent = onEvent,
        )

        player.status == ListeningStatusModel.NEXT_LOCKED -> LockedContent(
            player = player,
            isLeadingShown = isLeadingShown,
            onEvent = onEvent,
        )

        else -> PlaybackContent(
            player = player,
            onEvent = onEvent,
        )
    }
    MiniPlayerCloseButton(
        contentDescription = stringResource(R.string.read_listening_close),
        onClick = { onEvent(ReadListeningUiEvent.OnCloseClick) },
    )
}

@Composable
private fun RowScope.PlaybackContent(
    player: ListeningPlayerUiModel,
    onEvent: (ListeningMiniPlayerUiEvent) -> Unit,
) {
    val isPlaying = player.status == ListeningStatusModel.PLAYING
    FilledTonalIconButton(
        modifier = Modifier.size(leadingSize),
        onClick = { onEvent(ReadListeningUiEvent.OnPlayPauseClick) },
    ) {
        Icon(
            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = stringResource(
                if (isPlaying) R.string.read_listening_pause else R.string.read_listening_play,
            ),
        )
    }
    val dayProgress = player.dayProgress
    val subtitle = when {
        player.status == ListeningStatusModel.FINISHED -> stringResource(R.string.read_listening_mini_finished)

        // Why: a chapter moved to while paused loads only once played, so it has no length to show yet.
        player.verseCount == 0 -> stringResource(R.string.read_listening_mini_not_loaded)

        dayProgress != null -> stringResource(
            R.string.read_listening_mini_day,
            dayProgress.currentIndex + 1,
            dayProgress.chapters.size,
            player.remaining.toClockText(),
        )

        isPlaying -> stringResource(
            R.string.read_listening_mini_playing,
            player.versionAbbreviation,
            player.remaining.toClockText(),
        )

        else -> stringResource(R.string.read_listening_mini_paused, player.remaining.toClockText())
    }
    MiniPlayerTitleColumn(
        title = getVerseReference(
            chapter = player.chapter,
            verseNumber = player.verseNumber,
        ),
        subtitle = subtitle,
        isAnimating = isPlaying,
        onClick = { onEvent(ReadListeningUiEvent.OnMiniPlayerClick) },
    )
    IconButton(onClick = { onEvent(ReadListeningUiEvent.OnNextVerseClick) }) {
        Icon(
            imageVector = Icons.Rounded.SkipNext,
            contentDescription = stringResource(R.string.read_listening_next_verse),
        )
    }
}

@Composable
private fun RowScope.PreparingContent(
    player: ListeningPlayerUiModel,
    onEvent: (ListeningMiniPlayerUiEvent) -> Unit,
) {
    LeadingBox {
        CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.5.dp,
        )
    }
    MiniPlayerTitleColumn(
        title = stringResource(R.string.read_listening_preparing),
        subtitle = "${getChapterTitle(player.chapter)} · ${player.versionAbbreviation}",
        isAnimating = null,
        onClick = { onEvent(ReadListeningUiEvent.OnMiniPlayerClick) },
    )
}

@Composable
private fun RowScope.UnavailableContent(
    player: ListeningPlayerUiModel,
    copy: ListeningUnavailableCopy,
    isLeadingShown: Boolean,
    onEvent: (ListeningMiniPlayerUiEvent) -> Unit,
) {
    // Why: on a narrow phone the icon gives its room to the message when an action button sits beside it.
    if (isLeadingShown || copy.action == null) LeadingIcon(imageVector = copy.icon)
    MiniPlayerTitleColumn(
        title = stringResource(copy.title, player.versionAbbreviation),
        subtitle = stringResource(copy.body),
        isAnimating = null,
        onClick = { onEvent(ReadListeningUiEvent.OnMiniPlayerClick) },
    )
    copy.action?.let { action ->
        FilledTonalButton(
            onClick = { onEvent(ReadListeningUiEvent.OnUnavailableActionClick) },
            contentPadding = PaddingValues(horizontal = 12.dp),
        ) {
            Text(text = stringResource(action))
        }
    }
}

@Composable
private fun RowScope.InterruptedContent(
    player: ListeningPlayerUiModel,
    onEvent: (ListeningMiniPlayerUiEvent) -> Unit,
) {
    FilledTonalIconButton(
        modifier = Modifier.size(leadingSize),
        onClick = { onEvent(ReadListeningUiEvent.OnPlayPauseClick) },
    ) {
        Icon(
            imageVector = Icons.Rounded.PlayArrow,
            contentDescription = stringResource(R.string.read_listening_play),
        )
    }
    MiniPlayerTitleColumn(
        title = stringResource(R.string.read_listening_interrupted_title),
        subtitle = stringResource(
            R.string.read_listening_paused_at,
            getVerseReference(
                chapter = player.chapter,
                verseNumber = player.verseNumber,
            ),
        ),
        isAnimating = null,
        onClick = { onEvent(ReadListeningUiEvent.OnMiniPlayerClick) },
    )
    FilledTonalButton(
        onClick = { onEvent(ReadListeningUiEvent.OnPlayPauseClick) },
        contentPadding = PaddingValues(horizontal = 14.dp),
    ) {
        Text(text = stringResource(R.string.read_listening_resume))
    }
}

@Composable
private fun RowScope.LockedContent(
    player: ListeningPlayerUiModel,
    isLeadingShown: Boolean,
    onEvent: (ListeningMiniPlayerUiEvent) -> Unit,
) {
    val lockedChapter = player.lockedChapter ?: player.chapter
    if (isLeadingShown) LeadingIcon(imageVector = Icons.Rounded.Lock)
    MiniPlayerTitleColumn(
        title = stringResource(R.string.read_listening_locked_title, getChapterTitle(lockedChapter)),
        subtitle = stringResource(R.string.read_listening_locked_body),
        isAnimating = null,
        onClick = { onEvent(ReadListeningUiEvent.OnMiniPlayerClick) },
    )
    FilledTonalButton(
        onClick = { onEvent(ReadListeningUiEvent.OnUnlockNextClick) },
        contentPadding = PaddingValues(horizontal = 14.dp),
    ) {
        Text(text = stringResource(R.string.read_listening_unlock))
    }
}

// Why: the mini player's states stay neutral, so a notice never looks like the reader's main action.
@Composable
private fun LeadingBox(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(leadingSize)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun LeadingIcon(imageVector: ImageVector) {
    LeadingBox {
        Icon(
            imageVector = imageVector,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
