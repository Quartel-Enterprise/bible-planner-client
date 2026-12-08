package com.quare.bibleplanner.core.episodes.domain.model

// Why: [visibleParts] counts the list items or grid rows already shown; the other element types have none.
data class ActiveElementModel(
    val element: TimelineElementModel,
    val visibleParts: Int,
    val highlightedColumns: Set<Int>,
)
