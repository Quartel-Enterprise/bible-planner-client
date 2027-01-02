package com.quare.bibleplanner.windows.bridge.screen.connection

import kotlinx.serialization.Serializable

// Why: a null cause is a trouble that ended while the page was open, which then says everything works again.
@Serializable
internal data class ConnectionTroubleState(
    val cause: ConnectionCause?,
    val isSignedIn: Boolean,
    val lastAttemptAtMillis: Long?,
    val isRetrying: Boolean,
)
