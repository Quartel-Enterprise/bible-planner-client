package com.quare.bibleplanner.windows.bridge.screen.books

import kotlinx.serialization.Serializable

// Why: readShare, from 0 to 1, is how much of the cover is colored, and isFinaleVisible waits for the finale to be seen.
@Serializable
internal data class BookCoverState(
    val readShare: Float,
    val isCheckVisible: Boolean,
    val isFinaleVisible: Boolean,
)
