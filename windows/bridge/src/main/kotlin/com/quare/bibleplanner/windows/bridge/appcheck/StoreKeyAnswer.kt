package com.quare.bibleplanner.windows.bridge.appcheck

import kotlinx.serialization.Serializable

// Why: the key is null when the Store gave none, as to who isn't signed in to it.
@Serializable
internal data class StoreKeyAnswer(
    val id: Int,
    val key: String?,
)
