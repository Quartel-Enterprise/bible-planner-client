package com.quare.bibleplanner.windows.bridge.screen.annotations

import kotlinx.serialization.Serializable

// Why: content is null while the annotations load, and pendingRemoval while nothing is asked to be removed.
@Serializable
internal data class AnnotationsState(
    val searchQuery: String,
    val isRangePickerOpen: Boolean,
    val pendingRemoval: PendingRemovalState?,
    val content: AnnotationsContentState?,
)
