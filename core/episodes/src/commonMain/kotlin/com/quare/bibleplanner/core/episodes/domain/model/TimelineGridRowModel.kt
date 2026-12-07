package com.quare.bibleplanner.core.episodes.domain.model

data class TimelineGridRowModel(
    val label: String?,
    val appearsAtSeconds: Double,
    val cells: List<TimelineGridCellModel>,
)
