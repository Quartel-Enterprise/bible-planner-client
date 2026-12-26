package com.quare.bibleplanner.windows.bridge.screen.annotations

import kotlinx.serialization.Serializable

// Why: bookId is null for every book.
@Serializable
internal data class BookFilterState(
    val bookId: String?,
    val count: Int,
    val isSelected: Boolean,
)
