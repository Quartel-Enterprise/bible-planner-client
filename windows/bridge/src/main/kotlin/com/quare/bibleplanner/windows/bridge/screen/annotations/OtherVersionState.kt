package com.quare.bibleplanner.windows.bridge.screen.annotations

import kotlinx.serialization.Serializable

@Serializable
internal data class OtherVersionState(
    val id: String,
    val abbreviation: String,
    val count: Int,
)
