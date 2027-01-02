package com.quare.bibleplanner.windows.bridge.screen.connection

import kotlinx.serialization.Serializable

// Why: the notice to show: the end of the session, which comes first, or an outage's cause. Neither shows none.
@Serializable
internal data class ConnectionState(
    val cause: ConnectionCause?,
    val isSessionLost: Boolean,
)
