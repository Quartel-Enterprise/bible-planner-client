package com.quare.bibleplanner.core.daystudy.domain.model

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause

sealed interface DayStudyGenerationStatus {
    data object Generating : DayStudyGenerationStatus

    data class Done(
        val study: DayStudyModel,
    ) : DayStudyGenerationStatus

    data class Failed(
        val isLimitReached: Boolean,
        val cause: ConnectionFailureCause?,
    ) : DayStudyGenerationStatus
}
