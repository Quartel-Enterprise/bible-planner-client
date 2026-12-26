package com.quare.bibleplanner.windows.bridge.screen.search

import kotlinx.serialization.Serializable

@Serializable
internal data class SearchSuggestionState(
    val id: String,
    val name: String,
)
