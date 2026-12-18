package com.quare.bibleplanner.tools.agentcli.fake

// Why: a generic argument, as the search suggestions are (SearchSuggestionModel<K>).
internal data class SampleLabeled<K : Any>(
    val id: K,
    val parentId: K?,
    val label: String,
    val aliases: List<K>,
)
