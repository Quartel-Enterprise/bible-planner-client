package com.quare.bibleplanner.windows.bridge.screen.chat

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface ChatAction {
    @Serializable
    @SerialName("scrollToEnd")
    data object ScrollToEnd : ChatAction
}
