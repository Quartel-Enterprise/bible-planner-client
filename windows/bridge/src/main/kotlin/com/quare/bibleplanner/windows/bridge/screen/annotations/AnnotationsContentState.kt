package com.quare.bibleplanner.windows.bridge.screen.annotations

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

// Why: the range is null until one is applied, and no date after today can be in it.
@Serializable
internal data class AnnotationsContentState(
    val totalCount: Int,
    val shownCount: Int,
    val types: List<TypeFilterState>,
    val colors: List<ColorFilterState>,
    val books: List<BookFilterState>,
    val periods: List<PeriodFilterState>,
    val rangeStart: LocalDate?,
    val rangeEnd: LocalDate?,
    val today: LocalDate,
    val hasActiveFilters: Boolean,
    val groups: List<AnnotationGroupState>,
    val otherVersions: List<OtherVersionState>,
)
