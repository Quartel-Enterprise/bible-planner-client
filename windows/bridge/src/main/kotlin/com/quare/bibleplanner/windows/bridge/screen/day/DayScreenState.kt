package com.quare.bibleplanner.windows.bridge.screen.day

import kotlinx.serialization.Serializable

// Why: loaded is null while the day loads.
@Serializable
internal data class DayScreenState(
    val loaded: LoadedDayState?,
)
