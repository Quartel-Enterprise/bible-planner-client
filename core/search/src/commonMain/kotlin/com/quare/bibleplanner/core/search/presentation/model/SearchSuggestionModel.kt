package com.quare.bibleplanner.core.search.presentation.model

data class SearchSuggestionModel<K : Any>(
    val id: K,
    val name: String,
)
