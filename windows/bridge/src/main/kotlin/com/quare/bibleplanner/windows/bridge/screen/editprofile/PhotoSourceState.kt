package com.quare.bibleplanner.windows.bridge.screen.editprofile

import kotlinx.serialization.Serializable

@Serializable
internal data class PhotoSourceState(
    val canUseProvider: Boolean,
    val canRemove: Boolean,
)
