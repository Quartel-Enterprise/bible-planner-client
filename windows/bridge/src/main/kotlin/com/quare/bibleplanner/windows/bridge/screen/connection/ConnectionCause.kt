package com.quare.bibleplanner.windows.bridge.screen.connection

import kotlinx.serialization.Serializable

// Why: the shared ConnectionFailureCause, whose names the C# enum can't repeat.
@Serializable
internal enum class ConnectionCause {
    Server,
    Offline,
    Unconfirmed,
    SlowNetwork,
    CaptivePortal,
    WrongClock,
}
