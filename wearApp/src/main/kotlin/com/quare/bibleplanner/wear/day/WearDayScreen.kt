package com.quare.bibleplanner.wear.day

import android.content.Context
import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SplitCheckboxButton
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TitleCard
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.quare.bibleplanner.core.books.util.getReadingLabel
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayUiEvent
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayUiState
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.component.LoadingScreen
import com.quare.bibleplanner.wear.component.SecondaryText

@Composable
internal fun WearDayScreen(
    uiState: WatchDayUiState,
    onEvent: (WatchDayUiEvent) -> Unit,
) {
    when (uiState) {
        WatchDayUiState.Loading -> LoadingScreen()

        is WatchDayUiState.Loaded -> LoadedDayScreen(
            state = uiState,
            onEvent = onEvent,
        )
    }
}

@Composable
private fun LoadedDayScreen(
    state: WatchDayUiState.Loaded,
    onEvent: (WatchDayUiEvent) -> Unit,
) {
    val columnState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    ScreenScaffold(scrollState = columnState) { contentPadding ->
        TransformingLazyColumn(
            state = columnState,
            contentPadding = contentPadding,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item {
                ListHeader(
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(ListHeaderDefaults.minimumTopListContentPadding),
                    transformation = SurfaceTransformation(transformationSpec),
                ) {
                    Text(text = stringResource(R.string.wear_day_title, state.dayIndex))
                }
            }
            item {
                SecondaryText(
                    text = pluralStringResource(
                        R.plurals.wear_day_read_passages,
                        state.passages.size,
                        state.readPassages,
                        state.passages.size,
                    ),
                )
            }
            items(
                items = state.passages,
                key = { row -> "${row.passageIndex}-${row.chapterIndex}" },
            ) { row ->
                val label = listOf(row.passage).getReadingLabel()
                SplitCheckboxButton(
                    checked = row.passage.isRead,
                    onCheckedChange = { onEvent(WatchDayUiEvent.OnPassageReadToggle(row)) },
                    toggleContentDescription = label,
                    onContainerClick = { onEvent(WatchDayUiEvent.OnPassageClick(row)) },
                    containerClickLabel = stringResource(R.string.wear_read),
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec),
                    transformation = SurfaceTransformation(transformationSpec),
                    label = { Text(text = label) },
                )
            }
            item {
                TitleCard(
                    onClick = {},
                    enabled = false,
                    title = { Text(text = stringResource(R.string.wear_plan_progress)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec),
                    transformation = SurfaceTransformation(transformationSpec),
                ) {
                    Text(text = stringResource(R.string.wear_plan_done_days, state.readDays, state.totalDays))
                    Text(
                        text = pluralStringResource(
                            R.plurals.wear_remaining_days,
                            state.remainingDays,
                            state.remainingDays,
                        ),
                    )
                }
            }
            item {
                FilledTonalButton(
                    onClick = { onEvent(WatchDayUiEvent.OnVersionClick) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                    transformation = SurfaceTransformation(transformationSpec),
                    secondaryLabel = { Text(text = state.versionId) },
                ) {
                    Text(text = stringResource(R.string.wear_bible_version))
                }
            }
            state.lastSyncTimestamp?.let { timestamp ->
                item {
                    val syncMoment = LocalContext.current.formatSyncMoment(timestamp)
                    // Why: "at" reads well before a time, not before a date.
                    val textRes = if (DateUtils.isToday(timestamp)) {
                        R.string.wear_updated_at
                    } else {
                        R.string.wear_updated_on
                    }
                    SecondaryText(text = stringResource(textRes, syncMoment))
                }
            }
        }
    }
}

// Why: after days offline the time alone would read as today's.
private fun Context.formatSyncMoment(timestamp: Long): String {
    val timeFlags = DateUtils.FORMAT_SHOW_TIME
    val flags = if (DateUtils.isToday(timestamp)) {
        timeFlags
    } else {
        timeFlags or DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_ALL
    }
    return DateUtils.formatDateTime(this, timestamp, flags)
}
