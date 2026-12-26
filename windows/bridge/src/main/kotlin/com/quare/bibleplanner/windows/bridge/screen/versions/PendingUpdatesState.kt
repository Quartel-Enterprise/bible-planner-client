package com.quare.bibleplanner.windows.bridge.screen.versions

import kotlinx.serialization.Serializable

@Serializable
internal data class PendingUpdatesState(
    val versions: List<PendingUpdateState>,
)
