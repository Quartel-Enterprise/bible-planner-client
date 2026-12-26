package com.quare.bibleplanner.windows.bridge.screen.verses

import kotlinx.serialization.Serializable

// Why: the passage loads before it can be shared.
@Serializable
internal data class ShareVerseState(
    val isReady: Boolean,
)
