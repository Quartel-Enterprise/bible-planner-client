package com.quare.bibleplanner.windows.bridge.screen.books

import kotlinx.serialization.Serializable

@Serializable
internal data class SearchSuggestionState(
    val bookId: String,
    val name: String,
)
