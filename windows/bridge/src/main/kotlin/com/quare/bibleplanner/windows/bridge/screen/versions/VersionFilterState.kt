package com.quare.bibleplanner.windows.bridge.screen.versions

import kotlinx.serialization.Serializable

// Why: language is null for the filter of the downloaded versions.
@Serializable
internal data class VersionFilterState(
    val language: String?,
    val isSelected: Boolean,
)
