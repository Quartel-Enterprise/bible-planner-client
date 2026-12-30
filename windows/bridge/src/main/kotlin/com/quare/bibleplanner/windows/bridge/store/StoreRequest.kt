package com.quare.bibleplanner.windows.bridge.store

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Why: only the app can ask the Microsoft Store, for it has the window the Store wants. The answer repeats the id.
@Serializable
internal sealed interface StoreRequest {
    val id: Int

    @Serializable
    @SerialName("key")
    data class Key(
        override val id: Int,
        val ticket: String,
    ) : StoreRequest

    @Serializable
    @SerialName("review")
    data class Review(
        override val id: Int,
    ) : StoreRequest

    @Serializable
    @SerialName("checkForUpdate")
    data class CheckForUpdate(
        override val id: Int,
    ) : StoreRequest

    @Serializable
    @SerialName("update")
    data class Update(
        override val id: Int,
    ) : StoreRequest

    // Why: the only one with no answer, since the app ends this process to install.
    @Serializable
    @SerialName("install")
    data class Install(
        override val id: Int,
    ) : StoreRequest
}
