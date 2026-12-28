package com.quare.bibleplanner.windows.bridge.appcheck

import kotlinx.serialization.Serializable

// Why: only the app can ask the Microsoft Store, for it has the window the Store wants. The answer repeats the id.
@Serializable
internal data class StoreKeyRequest(
    val id: Int,
    val ticket: String,
)
