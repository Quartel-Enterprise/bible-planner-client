package com.quare.bibleplanner.windows.bridge.screen.readingplan

import kotlinx.serialization.Serializable

// Why: key names the message, and bookId is the book of the two milestones that name one.
@Serializable
internal data class MotivationState(
    val key: String,
    val bookId: String?,
)
