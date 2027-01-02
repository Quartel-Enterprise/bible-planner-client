package com.quare.bibleplanner.windows.bridge.screen.connection

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface ConnectionEvent {
    // Why: a page that already tells the failure hides the notice, which then waits for the person to leave it.
    @Serializable
    @SerialName("failureScreen")
    data class ChangeFailureScreen(
        val isShown: Boolean,
    ) : ConnectionEvent

    @Serializable
    @SerialName("login")
    data object Login : ConnectionEvent

    @Serializable
    @SerialName("understand")
    data object Understand : ConnectionEvent

    // Why: the "What's going on" of a page's own failure.
    @Serializable
    @SerialName("openTrouble")
    data class OpenTrouble(
        val cause: ConnectionCause,
    ) : ConnectionEvent

    /*
     * Why: a page telling a failure tries again by itself: the "fixed" action names this watch each time it is worth
     * it. The app picks the number, and stops the watch when the failure leaves.
     */
    @Serializable
    @SerialName("watch")
    data class Watch(
        val watch: Int,
        val cause: ConnectionCause,
        val isCostly: Boolean,
    ) : ConnectionEvent

    @Serializable
    @SerialName("unwatch")
    data class Unwatch(
        val watch: Int,
    ) : ConnectionEvent
}
