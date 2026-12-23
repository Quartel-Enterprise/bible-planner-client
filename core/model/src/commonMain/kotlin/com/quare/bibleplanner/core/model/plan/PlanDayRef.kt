package com.quare.bibleplanner.core.model.plan

import kotlinx.datetime.LocalDate

data class PlanDayRef(
    val weekNumber: Int,
    val dayNumber: Int,
    val globalIndex: Int,
    val passages: List<PassageModel>,
    val plannedReadDate: LocalDate?,
)
