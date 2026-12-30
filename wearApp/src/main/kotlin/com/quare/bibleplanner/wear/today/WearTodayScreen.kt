package com.quare.bibleplanner.wear.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CompactButton
import androidx.wear.compose.material3.CompactButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.quare.bibleplanner.core.books.util.getReadingLabel
import com.quare.bibleplanner.core.watch.domain.model.WatchNowPlayingModel
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiEvent
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiState
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.component.EdgeButtonScreen
import com.quare.bibleplanner.wear.component.IconCompactButtonAction
import com.quare.bibleplanner.wear.component.IconCompactButtonRow
import com.quare.bibleplanner.wear.component.KickerText
import com.quare.bibleplanner.wear.component.LoadingScreen
import com.quare.bibleplanner.wear.component.PlanBadge
import com.quare.bibleplanner.wear.component.SecondaryText
import com.quare.bibleplanner.wear.component.StreakLabel
import com.quare.bibleplanner.wear.component.trimTapTarget
import com.quare.bibleplanner.wear.nowplaying.nowPlayingItem

// Why: the button of what is playing takes the room of the second line.
private const val READING_LINES_WHILE_PLAYING = 1
private const val READING_LINES = 2
private val dayButtonHeight = 24.dp
private val dayButtonPadding = PaddingValues(horizontal = 6.dp)

@Composable
internal fun WearTodayScreen(
    uiState: WatchTodayUiState,
    nowPlaying: WatchNowPlayingModel?,
    onEvent: (WatchTodayUiEvent) -> Unit,
    onNowPlayingClick: () -> Unit,
) {
    val nowPlayingItem: (TransformingLazyColumnScope.() -> Unit)? = nowPlaying?.let { playing ->
        {
            nowPlayingItem(
                nowPlaying = playing,
                onClick = onNowPlayingClick,
            )
        }
    }
    when (uiState) {
        WatchTodayUiState.Loading -> LoadingScreen()

        is WatchTodayUiState.Reading -> EdgeButtonScreen(
            buttonText = stringResource(R.string.wear_mark_as_read_short),
            buttonColors = ButtonDefaults.buttonColors(),
            isCrownScrollEnabled = false,
            onButtonClick = { onEvent(WatchTodayUiEvent.OnMarkAsReadClick) },
        ) {
            readingItems(
                state = uiState,
                nowPlayingItem = nowPlayingItem,
                onEvent = onEvent,
            )
        }

        is WatchTodayUiState.UpToDate -> EdgeButtonScreen(
            buttonText = stringResource(R.string.wear_read_ahead),
            buttonColors = ButtonDefaults.filledTonalButtonColors(),
            isCrownScrollEnabled = false,
            onButtonClick = { onEvent(WatchTodayUiEvent.OnReadAheadClick) },
        ) {
            upToDateItems(
                state = uiState,
                nowPlayingItem = nowPlayingItem,
            )
        }

        is WatchTodayUiState.PlanDone -> EdgeButtonScreen(
            buttonText = stringResource(R.string.wear_open_on_phone),
            buttonColors = ButtonDefaults.buttonColors(),
            isCrownScrollEnabled = false,
            onButtonClick = { onEvent(WatchTodayUiEvent.OnOpenOnPhoneClick) },
        ) {
            planDoneItems(
                state = uiState,
                nowPlayingItem = nowPlayingItem,
            )
        }
    }
}

private fun TransformingLazyColumnScope.readingItems(
    state: WatchTodayUiState.Reading,
    nowPlayingItem: (TransformingLazyColumnScope.() -> Unit)?,
    onEvent: (WatchTodayUiEvent) -> Unit,
) {
    // Why: only one of them, since on a small watch two leave the button at the bottom no room for its text.
    val queuedMarks = state.queuedMarks
    when {
        nowPlayingItem != null -> nowPlayingItem()
        queuedMarks != null -> queuedMarksItem(queuedMarks)
        else -> item { KickerText(text = stringResource(state.mode.toKickerRes())) }
    }
    item {
        ReadingText(
            text = state.passages.getReadingLabel(),
            maxLines = if (nowPlayingItem == null) READING_LINES else READING_LINES_WHILE_PLAYING,
        )
    }
    item {
        val badgeRes = state.toBadgeRes()
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompactButton(
                onClick = { onEvent(WatchTodayUiEvent.OnDayClick) },
                modifier = Modifier.trimTapTarget(dayButtonHeight),
                colors = ButtonDefaults.childButtonColors(),
                // Why: with the library's 12 dp on each side, a long badge beside it takes two lines.
                contentPadding = dayButtonPadding,
            ) {
                Text(
                    text = state.toDayLabel(
                        resources = LocalResources.current,
                        hasBadge = badgeRes != null,
                    ),
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(CompactButtonDefaults.ExtraSmallIconSize),
                )
            }
            badgeRes?.let { res -> PlanBadge(text = stringResource(res)) }
        }
    }
    item {
        IconCompactButtonRow(
            actions = listOf(
                IconCompactButtonAction(
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    text = stringResource(R.string.wear_read),
                    onClick = { onEvent(WatchTodayUiEvent.OnReadClick) },
                ),
                IconCompactButtonAction(
                    icon = Icons.Default.Headphones,
                    text = stringResource(R.string.wear_listen),
                    onClick = { onEvent(WatchTodayUiEvent.OnListenClick) },
                ),
            ),
        )
    }
}

/*
 * Why: a day can have five passages, and each line more is taken from the button at the bottom. The large type is only for
 * what fits in one line, measured since the book's name and the text size decide it. The day lists every passage.
 */
@Composable
private fun ReadingText(
    text: String,
    maxLines: Int,
) {
    val textMeasurer = rememberTextMeasurer()
    val largeStyle = MaterialTheme.typography.titleLarge
    BoxWithConstraints {
        val largeText = textMeasurer.measure(
            text = text,
            style = largeStyle,
            maxLines = 1,
            softWrap = false,
        )
        Text(
            text = text,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis,
            maxLines = maxLines,
            style = if (largeText.size.width <= constraints.maxWidth) {
                largeStyle
            } else {
                MaterialTheme.typography.titleSmall
            },
        )
    }
}

private fun TransformingLazyColumnScope.upToDateItems(
    state: WatchTodayUiState.UpToDate,
    nowPlayingItem: (TransformingLazyColumnScope.() -> Unit)?,
) {
    if (nowPlayingItem == null) {
        state.queuedMarks?.let(this::queuedMarksItem)
        item {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    } else {
        nowPlayingItem()
    }
    item { KickerText(text = stringResource(state.mode.toKickerRes())) }
    item {
        Text(
            text = stringResource(state.mode.toNextDayRes(), state.nextDayIndex),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium,
        )
    }
    item {
        SecondaryText(
            text = state.nextPassages.getReadingLabel(),
            maxLines = 1,
        )
    }
    // Why: with the largest text, both the streak and what is playing leave the button at the bottom no room for its text.
    if (state.streakDays > 0 && nowPlayingItem == null) {
        item { StreakLabel(days = state.streakDays) }
    }
}

private fun TransformingLazyColumnScope.planDoneItems(
    state: WatchTodayUiState.PlanDone,
    nowPlayingItem: (TransformingLazyColumnScope.() -> Unit)?,
) {
    if (nowPlayingItem == null) {
        state.queuedMarks?.let(this::queuedMarksItem)
        item {
            Icon(
                imageVector = Icons.Default.EmojiEvents,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    } else {
        nowPlayingItem()
    }
    item {
        Text(
            text = stringResource(R.string.wear_plan_done_title),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium,
        )
    }
    item { SecondaryText(text = stringResource(R.string.wear_plan_done_days, state.totalDays, state.totalDays)) }
    item { SecondaryText(text = stringResource(R.string.wear_plan_done_note)) }
}

private fun TransformingLazyColumnScope.queuedMarksItem(queuedMarks: Int) {
    item {
        val offline = stringResource(R.string.wear_offline)
        SecondaryText(
            text = if (queuedMarks == 0) {
                offline
            } else {
                "$offline · ${stringResource(R.string.wear_queued_marks, queuedMarks)}"
            },
            // Why: the first line of the screen, where a round watch is at its narrowest.
            style = MaterialTheme.typography.bodyExtraSmall,
        )
    }
}
