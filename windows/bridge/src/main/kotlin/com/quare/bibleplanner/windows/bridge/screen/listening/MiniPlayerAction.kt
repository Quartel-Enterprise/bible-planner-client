package com.quare.bibleplanner.windows.bridge.screen.listening

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface MiniPlayerAction {
    @Serializable
    @SerialName("sleepTimerEnded")
    data object SleepTimerEnded : MiniPlayerAction
}
