package com.quare.bibleplanner.windows.bridge.screen.navigation

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface NavigationEvent {
    @Serializable
    @SerialName("back")
    data object Back : NavigationEvent
}
