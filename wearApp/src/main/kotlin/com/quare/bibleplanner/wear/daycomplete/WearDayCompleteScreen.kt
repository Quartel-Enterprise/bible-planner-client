package com.quare.bibleplanner.wear.daycomplete

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import com.quare.bibleplanner.core.books.util.getReadingLabel
import com.quare.bibleplanner.core.model.plan.DayTimingState
import com.quare.bibleplanner.core.watch.presentation.daycomplete.WatchDayCompleteUiState
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.component.KickerText
import com.quare.bibleplanner.wear.component.StreakLabel

@Composable
internal fun WearDayCompleteScreen(uiState: WatchDayCompleteUiState) {
    val columnState = rememberTransformingLazyColumnState()
    ScreenScaffold(scrollState = columnState) { contentPadding ->
        if (uiState is WatchDayCompleteUiState.Loaded) {
            TransformingLazyColumn(
                state = columnState,
                contentPadding = contentPadding,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                if (uiState.timing == DayTimingState.ON_TIME) {
                    item { KickerText(text = stringResource(R.string.wear_day_complete_kicker)) }
                }
                item {
                    Text(
                        text = stringResource(uiState.timing.toTitleRes(), uiState.passages.getReadingLabel()),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                if (uiState.streakDays > 0) {
                    item { StreakLabel(days = uiState.streakDays) }
                }
            }
        }
    }
}

private fun DayTimingState.toTitleRes(): Int = when (this) {
    DayTimingState.ON_TIME -> R.string.wear_day_complete_title_on_time
    DayTimingState.OVERDUE -> R.string.wear_day_complete_title_overdue
    DayTimingState.EARLY -> R.string.wear_day_complete_title_early
}
