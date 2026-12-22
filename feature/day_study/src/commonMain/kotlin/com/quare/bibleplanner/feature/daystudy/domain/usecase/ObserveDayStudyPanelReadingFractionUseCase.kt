package com.quare.bibleplanner.feature.daystudy.domain.usecase

import com.quare.bibleplanner.feature.daystudy.domain.model.DayStudyPanelRatio
import com.quare.bibleplanner.feature.daystudy.domain.repository.DayStudyPanelRatioRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ObserveDayStudyPanelReadingFractionUseCase(
    private val repository: DayStudyPanelRatioRepository,
) {
    // Why: null until the person drags the divider, since the default share depends on the window's width.
    operator fun invoke(): Flow<Float?> = repository.observeReadingFraction().map { fraction ->
        fraction?.coerceIn(
            minimumValue = DayStudyPanelRatio.MIN,
            maximumValue = DayStudyPanelRatio.MAX,
        )
    }
}
