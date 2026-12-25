package com.quare.bibleplanner.windows.bridge.screen.readingplan

import kotlinx.serialization.Serializable

/*
 * Why: loaded is null while the plan loads, an enum crosses by its Kotlin name, which C# parses into its own, and
 * scrollToWeekNumber is 0 when there is nothing to scroll to.
 */
@Serializable
internal data class ReadingPlanState(
    val plan: String,
    val loaded: ReadingPlanLoadedState?,
    val scrollToWeekNumber: Int,
    val scrollToWeekIsAutomatic: Boolean,
)
