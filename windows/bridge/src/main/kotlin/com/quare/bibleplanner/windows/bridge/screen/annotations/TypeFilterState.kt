package com.quare.bibleplanner.windows.bridge.screen.annotations

import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationTypeFilter
import kotlinx.serialization.Serializable

@Serializable
internal data class TypeFilterState(
    val type: AnnotationTypeFilter,
    val isSelected: Boolean,
)
