package com.quare.bibleplanner.windows.bridge.screen.versions

import kotlinx.serialization.Serializable

@Serializable
internal data class PendingUpdateState(
    val id: String,
    val name: String,
    val sizeInBytes: Long?,
    val isSelected: Boolean,
)
