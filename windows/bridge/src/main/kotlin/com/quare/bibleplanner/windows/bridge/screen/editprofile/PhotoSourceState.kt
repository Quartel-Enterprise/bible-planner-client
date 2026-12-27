package com.quare.bibleplanner.windows.bridge.screen.editprofile

import kotlinx.serialization.Serializable

@Serializable
internal data class PhotoSourceState(
    val name: String?,
    val photoUrl: String?,
    val canUseProvider: Boolean,
    val canRemove: Boolean,
)
