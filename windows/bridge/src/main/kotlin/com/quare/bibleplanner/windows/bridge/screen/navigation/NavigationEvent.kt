package com.quare.bibleplanner.windows.bridge.screen.navigation

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface NavigationEvent {
    // Why: names the entry, since another may have reached the top of the stack before this event arrives.
    @Serializable
    @SerialName("close")
    data class Close(
        val route: Int,
    ) : NavigationEvent
}
