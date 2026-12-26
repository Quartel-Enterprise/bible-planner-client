package com.quare.bibleplanner.windows.bridge.screen.versions

import kotlinx.serialization.Serializable

@Serializable
internal data class DeleteVersionState(
    val isDeleting: Boolean,
)
