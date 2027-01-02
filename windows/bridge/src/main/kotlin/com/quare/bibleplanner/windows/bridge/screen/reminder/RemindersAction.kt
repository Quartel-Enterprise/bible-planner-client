package com.quare.bibleplanner.windows.bridge.screen.reminder

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface RemindersAction {
    /*
     * Why: a button of the notification did its work, and the state already has what it changed. With the app closed, it
     * starts this process only for the button and ends it here. It says which one, since a later press may end first.
     */
    @Serializable
    @SerialName("answered")
    data class Answered(
        val press: RemindersEvent,
    ) : RemindersAction
}
