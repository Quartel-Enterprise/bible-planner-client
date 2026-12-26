package com.quare.bibleplanner.windows.bridge.screen.completion

import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.model.DayReadingCompleteMessage
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface CompletionAction {
    @Serializable
    @SerialName("notify")
    data class Notify(
        val message: DayReadingCompleteMessage,
    ) : CompletionAction

    // Why: only the banner, which has no route to leave the stack.
    @Serializable
    @SerialName("dismiss")
    data object Dismiss : CompletionAction
}
