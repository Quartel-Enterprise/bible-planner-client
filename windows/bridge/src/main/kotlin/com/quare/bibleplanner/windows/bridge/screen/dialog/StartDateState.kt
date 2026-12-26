package com.quare.bibleplanner.windows.bridge.screen.dialog

import kotlinx.serialization.Serializable

// Why: the plan's start date, or today when it has none; null while it loads.
@Serializable
internal data class StartDateState(
    val initialDate: String?,
)
