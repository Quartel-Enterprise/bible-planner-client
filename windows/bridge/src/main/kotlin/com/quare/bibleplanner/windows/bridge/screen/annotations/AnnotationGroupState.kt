package com.quare.bibleplanner.windows.bridge.screen.annotations

import kotlinx.serialization.Serializable

// Why: month, from 1 to 12, is null for the days with a name, and year for a month of the current one.
@Serializable
internal data class AnnotationGroupState(
    val kind: AnnotationGroupKind,
    val month: Int?,
    val year: Int?,
    val items: List<AnnotationItemState>,
)
