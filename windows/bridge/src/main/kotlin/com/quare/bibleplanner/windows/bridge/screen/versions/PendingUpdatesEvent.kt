package com.quare.bibleplanner.windows.bridge.screen.versions

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface PendingUpdatesEvent {
    @Serializable
    @SerialName("toggle")
    data class Toggle(
        val id: String,
    ) : PendingUpdatesEvent

    @Serializable
    @SerialName("update")
    data object Update : PendingUpdatesEvent

    @Serializable
    @SerialName("dismiss")
    data object Dismiss : PendingUpdatesEvent
}
