package com.quare.bibleplanner.wear.glance.tile

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType

private const val PREFIX = "mark_as_read"
private const val SEPARATOR = ":"

// Why: the id of the tapped button is all the Tile gets back, so it carries the day that was drawn on it.
internal fun PlanDayLocationModel.toMarkAsReadClickId(): String = listOf(
    PREFIX,
    readingPlanType.name,
    weekNumber,
    dayNumber,
).joinToString(SEPARATOR)

internal fun String.toMarkedDayOrNull(): PlanDayLocationModel? {
    val parts = split(SEPARATOR)
    if (parts.size != 4 || parts.first() != PREFIX) return null
    return PlanDayLocationModel(
        weekNumber = parts[2].toIntOrNull() ?: return null,
        dayNumber = parts[3].toIntOrNull() ?: return null,
        readingPlanType = ReadingPlanType.entries.find { type -> type.name == parts[1] } ?: return null,
    )
}
