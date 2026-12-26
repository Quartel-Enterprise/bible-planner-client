package com.quare.bibleplanner.windows.bridge.screen.versions

import kotlinx.serialization.Serializable

// Why: language is the locale tag, which the app has the name of.
@Serializable
internal data class VersionGroupState(
    val language: String,
    val versions: List<VersionState>,
)
