package com.quare.bibleplanner.wear.today

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CompactButton
import androidx.wear.compose.material3.CompactButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.quare.bibleplanner.core.books.util.getReadingLabel
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiEvent
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiState
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.component.EdgeButtonScreen
import com.quare.bibleplanner.wear.component.IconCompactButton
import com.quare.bibleplanner.wear.component.KickerText
import com.quare.bibleplanner.wear.component.LoadingScreen
import com.quare.bibleplanner.wear.component.OverdueBadge
import com.quare.bibleplanner.wear.component.SecondaryText
import com.quare.bibleplanner.wear.component.StreakLabel

@Composable
internal fun WearTodayScreen(
    uiState: WatchTodayUiState,
    onEvent: (WatchTodayUiEvent) -> Unit,
) {
    when (uiState) {
        WatchTodayUiState.Loading -> LoadingScreen()

        is WatchTodayUiState.Reading -> EdgeButtonScreen(
            buttonText = stringResource(R.string.wear_mark_as_read),
            buttonColors = ButtonDefaults.buttonColors(),
            isCrownScrollEnabled = false,
            onButtonClick = { onEvent(WatchTodayUiEvent.OnMarkAsReadClick) },
        ) {
            readingItems(
                state = uiState,
                onEvent = onEvent,
            )
        }

        is WatchTodayUiState.UpToDate -> EdgeButtonScreen(
            buttonText = stringResource(R.string.wear_read_ahead),
            buttonColors = ButtonDefaults.filledTonalButtonColors(),
            isCrownScrollEnabled = false,
            onButtonClick = { onEvent(WatchTodayUiEvent.OnReadAheadClick) },
        ) {
            upToDateItems(uiState)
        }

        is WatchTodayUiState.PlanDone -> EdgeButtonScreen(
            buttonText = stringResource(R.string.wear_open_on_phone),
            buttonColors = ButtonDefaults.buttonColors(),
            isCrownScrollEnabled = false,
            onButtonClick = { onEvent(WatchTodayUiEvent.OnOpenOnPhoneClick) },
        ) {
            planDoneItems(uiState)
        }
    }
}

private fun TransformingLazyColumnScope.readingItems(
    state: WatchTodayUiState.Reading,
    onEvent: (WatchTodayUiEvent) -> Unit,
) {
    queuedMarksItem(state.queuedMarks)
    item { KickerText(text = stringResource(state.mode.toKickerRes())) }
    item {
        Text(
            text = state.passages.getReadingLabel(),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleLarge,
        )
    }
    item {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val isBehind = state.mode == PlanMode.Behind
            CompactButton(
                onClick = { onEvent(WatchTodayUiEvent.OnDayClick) },
                colors = ButtonDefaults.childButtonColors(),
            ) {
                Text(
                    text = if (isBehind) {
                        stringResource(R.string.wear_day_title, state.dayIndex)
                    } else {
                        stringResource(R.string.wear_day_of_total, state.dayIndex, state.totalDays)
                    },
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(CompactButtonDefaults.ExtraSmallIconSize),
                )
            }
            if (isBehind) OverdueBadge()
        }
    }
    item {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IconCompactButton(
                icon = Icons.AutoMirrored.Filled.MenuBook,
                text = stringResource(R.string.wear_read),
                onClick = { onEvent(WatchTodayUiEvent.OnReadClick) },
            )
            IconCompactButton(
                icon = Icons.Default.Headphones,
                text = stringResource(R.string.wear_listen),
                onClick = { onEvent(WatchTodayUiEvent.OnListenClick) },
            )
        }
    }
}

private fun TransformingLazyColumnScope.upToDateItems(state: WatchTodayUiState.UpToDate) {
    queuedMarksItem(state.queuedMarks)
    item {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
    }
    item { KickerText(text = stringResource(state.mode.toKickerRes())) }
    item {
        val dayRes = if (state.mode == PlanMode.CaughtUp) R.string.wear_tomorrow_day else R.string.wear_next_day
        Text(
            text = stringResource(dayRes, state.nextDayIndex),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium,
        )
    }
    item { SecondaryText(text = state.nextPassages.getReadingLabel()) }
    if (state.streakDays > 0) {
        item { StreakLabel(days = state.streakDays) }
    }
}

private fun TransformingLazyColumnScope.planDoneItems(state: WatchTodayUiState.PlanDone) {
    queuedMarksItem(state.queuedMarks)
    item {
        Icon(
            imageVector = Icons.Default.EmojiEvents,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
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

private fun TransformingLazyColumnScope.queuedMarksItem(queuedMarks: Int?) {
    if (queuedMarks == null) return
    item {
        val offline = stringResource(R.string.wear_offline)
        SecondaryText(
            text = if (queuedMarks == 0) {
                offline
            } else {
                "$offline · ${pluralStringResource(R.plurals.wear_queued_marks, queuedMarks, queuedMarks)}"
            },
        )
    }
}

private fun PlanMode.toKickerRes(): Int = when (this) {
    PlanMode.New -> R.string.wear_kicker_new
    PlanMode.Behind -> R.string.wear_kicker_behind
    PlanMode.CaughtUp -> R.string.wear_kicker_caught_up
    PlanMode.Ahead -> R.string.wear_kicker_ahead
    PlanMode.OnTrack, PlanMode.Done -> R.string.wear_kicker_today
}
