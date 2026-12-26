package com.quare.bibleplanner.windows.bridge.screen.study

import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyGenerationJob
import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyGenerationStatus
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyBackgroundGenerationUiEvent
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyBackgroundGenerationUiState

internal class BackgroundStudiesMapper {
    fun mapState(state: DayStudyBackgroundGenerationUiState): BackgroundStudiesState = BackgroundStudiesState(
        studies = state.getVisibleJobs().map { job ->
            BackgroundStudyState(
                key = job.key,
                reading = job.label,
                phase = state.phaseIndexOf(job),
                isReady = job.status is DayStudyGenerationStatus.Done,
            )
        },
    )

    // Why: null for a study that left meanwhile.
    fun mapEventOrNull(
        event: BackgroundStudiesEvent,
        state: DayStudyBackgroundGenerationUiState,
    ): DayStudyBackgroundGenerationUiEvent? = when (event) {
        is BackgroundStudiesEvent.Open ->
            state
                .getVisibleJobs()
                .find { job -> job.key == event.key }
                ?.let(DayStudyBackgroundGenerationUiEvent::OnOpenClick)

        is BackgroundStudiesEvent.Dismiss -> DayStudyBackgroundGenerationUiEvent.OnDismissClick(listOf(event.key))
    }

    // Why: the state keeps the last jobs once it hides, for the UIs that animate it out.
    private fun DayStudyBackgroundGenerationUiState.getVisibleJobs(): List<DayStudyGenerationJob> =
        jobs.takeIf { isVisible }.orEmpty()
}
