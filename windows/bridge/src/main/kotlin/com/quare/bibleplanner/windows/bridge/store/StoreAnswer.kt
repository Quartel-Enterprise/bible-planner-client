package com.quare.bibleplanner.windows.bridge.store

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface StoreAnswer {
    val id: Int

    // Why: the key is null when the Store gave none, as to who isn't signed in to it.
    @Serializable
    @SerialName("key")
    data class Key(
        override val id: Int,
        val key: String?,
    ) : StoreAnswer

    @Serializable
    @SerialName("review")
    data class Review(
        override val id: Int,
        val wasShown: Boolean,
    ) : StoreAnswer

    // Why: the version is null without an update, and when the Store doesn't tell the one it has.
    @Serializable
    @SerialName("checkForUpdate")
    data class CheckForUpdate(
        override val id: Int,
        val result: StoreUpdateCheck,
        val version: String?,
    ) : StoreAnswer

    @Serializable
    @SerialName("update")
    data class Update(
        override val id: Int,
        val result: StoreUpdateDownload,
    ) : StoreAnswer
}
