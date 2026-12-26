package com.quare.bibleplanner.windows.bridge.screen.verses

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface ShareVerseAction {
    @Serializable
    @SerialName("shareText")
    data class ShareText(
        val text: String,
    ) : ShareVerseAction
}
