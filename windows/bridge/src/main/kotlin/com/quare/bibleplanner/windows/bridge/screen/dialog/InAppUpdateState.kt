package com.quare.bibleplanner.windows.bridge.screen.dialog

import kotlinx.serialization.Serializable

// Why: the version is null when the Store doesn't tell the one it has.
@Serializable
internal data class InAppUpdateState(
    val version: String?,
)
