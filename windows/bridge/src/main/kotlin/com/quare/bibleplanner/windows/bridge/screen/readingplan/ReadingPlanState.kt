package com.quare.bibleplanner.windows.bridge.screen.readingplan

import kotlinx.serialization.Serializable

// Why: loaded is null while the plan loads, and an enum crosses by its Kotlin name, which C# parses into its own.
@Serializable
internal data class ReadingPlanState(
    val plan: String,
    val loaded: ReadingPlanLoadedState?,
)
