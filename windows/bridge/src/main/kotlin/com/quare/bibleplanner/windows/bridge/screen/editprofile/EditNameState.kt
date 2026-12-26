package com.quare.bibleplanner.windows.bridge.screen.editprofile

import kotlinx.serialization.Serializable

// Why: an account may have no name, so isLoaded tells that from one still loading.
@Serializable
internal data class EditNameState(
    val isLoaded: Boolean,
    val name: String?,
)
