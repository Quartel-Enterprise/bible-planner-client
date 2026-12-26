package com.quare.bibleplanner.windows.bridge.screen.completion

import kotlinx.serialization.Serializable

// Why: remainingFree and freeLimit are null when they count for nothing.
@Serializable
internal data class CompletedStudyState(
    val kind: CompletedStudyKind,
    val remainingFree: Int?,
    val freeLimit: Int?,
)
