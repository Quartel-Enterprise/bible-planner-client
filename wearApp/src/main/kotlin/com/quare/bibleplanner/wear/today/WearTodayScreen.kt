package com.quare.bibleplanner.wear.today

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import com.quare.bibleplanner.core.books.util.getReadingLabel
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiEvent
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiState
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.component.EdgeButtonScreen
import com.quare.bibleplanner.wear.component.KickerText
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
            onButtonClick = { onEvent(WatchTodayUiEvent.OnMarkAsReadClick) },
        ) {
            readingItems(uiState)
        }

        is WatchTodayUiState.UpToDate -> UpToDateScreen(uiState)

        is WatchTodayUiState.PlanDone -> PlanDoneScreen(uiState.totalDays)
    }
}

@Composable
private fun LoadingScreen() {
    ScreenScaffold {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
    }
}

private fun TransformingLazyColumnScope.readingItems(state: WatchTodayUiState.Reading) {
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
        SecondaryText(
            text = stringResource(R.string.wear_day_of_total, state.dayIndex, state.totalDays),
        )
    }
    if (state.mode == PlanMode.Behind) {
        item { SecondaryText(text = stringResource(R.string.wear_overdue)) }
    }
}

@Composable
private fun UpToDateScreen(state: WatchTodayUiState.UpToDate) {
    val columnState = rememberTransformingLazyColumnState()
    val dayRes = if (state.mode == PlanMode.CaughtUp) R.string.wear_tomorrow_day else R.string.wear_next_day
    ScreenScaffold(scrollState = columnState) { contentPadding ->
        TransformingLazyColumn(
            state = columnState,
            contentPadding = contentPadding,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            queuedMarksItem(state.queuedMarks)
            item { KickerText(text = stringResource(state.mode.toKickerRes())) }
            item {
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
    }
}

@Composable
private fun PlanDoneScreen(totalDays: Int) {
    val columnState = rememberTransformingLazyColumnState()
    ScreenScaffold(scrollState = columnState) { contentPadding ->
        TransformingLazyColumn(
            state = columnState,
            contentPadding = contentPadding,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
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
            item { SecondaryText(text = stringResource(R.string.wear_plan_done_days, totalDays, totalDays)) }
            item { SecondaryText(text = stringResource(R.string.wear_plan_done_note)) }
        }
    }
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

@Composable
private fun SecondaryText(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodySmall,
    )
}

private fun PlanMode.toKickerRes(): Int = when (this) {
    PlanMode.New -> R.string.wear_kicker_new
    PlanMode.Behind -> R.string.wear_kicker_behind
    PlanMode.CaughtUp -> R.string.wear_kicker_caught_up
    PlanMode.Ahead -> R.string.wear_kicker_ahead
    PlanMode.OnTrack, PlanMode.Done -> R.string.wear_kicker_today
}
