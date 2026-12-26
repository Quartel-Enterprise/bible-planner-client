package com.quare.bibleplanner.windows.bridge.screen.annotations

import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationPeriod
import kotlinx.serialization.Serializable

@Serializable
internal data class PeriodFilterState(
    val period: AnnotationPeriod,
    val count: Int,
    val isSelected: Boolean,
)
