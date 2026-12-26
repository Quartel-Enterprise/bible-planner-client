package com.quare.bibleplanner.windows.bridge.screen.verses

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface ShareVerseEvent {
    @Serializable
    @SerialName("shareText")
    data object ShareText : ShareVerseEvent

    @Serializable
    @SerialName("shareImage")
    data object ShareImage : ShareVerseEvent

    @Serializable
    @SerialName("dismiss")
    data object Dismiss : ShareVerseEvent
}
