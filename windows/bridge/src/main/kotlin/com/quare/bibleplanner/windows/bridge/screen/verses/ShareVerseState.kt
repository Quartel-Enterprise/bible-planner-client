package com.quare.bibleplanner.windows.bridge.screen.verses

import kotlinx.serialization.Serializable

// Why: the passage loads before it can be shared, and reference is empty until then.
@Serializable
internal data class ShareVerseState(
    val reference: String,
    val isReady: Boolean,
)
