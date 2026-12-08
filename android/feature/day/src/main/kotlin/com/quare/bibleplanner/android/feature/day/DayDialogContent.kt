package com.quare.bibleplanner.android.feature.day

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.feature.day.presentation.model.DayUiEvent
import com.quare.bibleplanner.feature.day.presentation.model.DayUiState

private val dayDialogSectionGap = 20.dp

// Why: on wide screens the day holds too little to take the window, so it is a dialog over the plan.
@Composable
internal fun DayDialogContent(
    state: DayUiState,
    snackbarHostState: SnackbarHostState,
    onEvent: (DayUiEvent) -> Unit,
    studySection: @Composable (DayUiState.Loaded) -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surface,
    ) {
        Box {
            Column(modifier = Modifier.fillMaxWidth()) {
                DayDialogHeader(
                    state = state,
                    onCloseClick = { onEvent(DayUiEvent.OnBackClick) },
                )
                Column(
                    modifier = Modifier
                        .weight(
                            weight = 1f,
                            fill = false,
                        ).testTag(DAY_CONTENT_TAG)
                        .verticalScroll(rememberScrollState()),
                ) {
                    when (state) {
                        DayUiState.Loading -> DayLoadingSkeleton(
                            isDialog = true,
                            modifier = Modifier.padding(bottom = 24.dp),
                        )

                        is DayUiState.Loaded -> DayDialogColumn(
                            state = state,
                            onEvent = onEvent,
                            studySection = studySection,
                        )
                    }
                }
            }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
private fun DayDialogHeader(
    state: DayUiState,
    onCloseClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = 24.dp,
                top = 12.dp,
                end = 12.dp,
                bottom = 8.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.weight(1f)) {
            when (state) {
                is DayUiState.Loaded -> DayHeaderTitle(
                    state = state,
                    transitionScopes = null,
                )

                DayUiState.Loading -> DayHeaderTitleSkeleton(pulse = rememberDaySkeletonPulse())
            }
        }
        IconButton(onClick = onCloseClick) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(R.string.day_close),
            )
        }
    }
}

@Composable
private fun DayDialogColumn(
    state: DayUiState.Loaded,
    onEvent: (DayUiEvent) -> Unit,
    studySection: @Composable (DayUiState.Loaded) -> Unit,
) {
    val day = state.day
    Column(
        modifier = Modifier.padding(
            start = 16.dp,
            end = 16.dp,
            top = 4.dp,
            bottom = 24.dp,
        ),
    ) {
        studySection(state)
        DayPassagesSection(
            rows = rememberPassageRows(state),
            onEvent = onEvent,
            modifier = Modifier.padding(top = daySectionGap),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = dayDialogSectionGap),
            horizontalArrangement = Arrangement.spacedBy(daySectionSpacing),
        ) {
            DayReadStatusButton(
                isDayRead = day.isRead,
                onClick = { onEvent(DayUiEvent.OnDayReadToggle) },
                modifier = Modifier.weight(1f),
            )
            DayAskAiButton(
                onClick = { onEvent(DayUiEvent.OnAskAiClick) },
                modifier = Modifier.weight(1f),
            )
        }
        DayDatesSection(
            state = state,
            transitionScopes = null,
            topSpacing = dayDialogSectionGap,
            onEditClick = { onEvent(DayUiEvent.OnEditDateClick) },
        )
        DayNotesSection(
            notes = day.notes.orEmpty(),
            onEvent = onEvent,
            modifier = Modifier.padding(top = dayNotesGap),
        )
    }
}
