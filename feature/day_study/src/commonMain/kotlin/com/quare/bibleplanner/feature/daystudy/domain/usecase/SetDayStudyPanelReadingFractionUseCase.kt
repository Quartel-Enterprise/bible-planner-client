package com.quare.bibleplanner.feature.daystudy.domain.usecase

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.feature.daystudy.domain.model.DayStudyPanelRatio
import com.quare.bibleplanner.feature.daystudy.domain.repository.DayStudyPanelRatioRepository

class SetDayStudyPanelReadingFractionUseCase(
    private val repository: DayStudyPanelRatioRepository,
) {
    suspend operator fun invoke(fraction: Float) {
        val allowedFraction = fraction.coerceIn(
            minimumValue = DayStudyPanelRatio.MIN,
            maximumValue = DayStudyPanelRatio.MAX,
        )
        suspendRunCatching { repository.setReadingFraction(allowedFraction) }
            .onFailure { error -> Logger.e(error) { "Failed to keep the share of the study pane" } }
    }
}
