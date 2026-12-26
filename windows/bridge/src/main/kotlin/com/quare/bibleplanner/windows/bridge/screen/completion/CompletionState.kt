package com.quare.bibleplanner.windows.bridge.screen.completion

import kotlinx.serialization.Serializable

// Why: the dialog and the reader's banner say the same about the day, which is null while it loads.
@Serializable
internal data class CompletionState(
    val day: CompletedDayState?,
)
