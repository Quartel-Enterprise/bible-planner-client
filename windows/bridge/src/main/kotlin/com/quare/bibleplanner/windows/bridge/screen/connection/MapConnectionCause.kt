package com.quare.bibleplanner.windows.bridge.screen.connection

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause

internal fun ConnectionFailureCause.toState(): ConnectionCause = when (this) {
    ConnectionFailureCause.SERVER -> ConnectionCause.Server
    ConnectionFailureCause.OFFLINE -> ConnectionCause.Offline
    ConnectionFailureCause.UNCONFIRMED -> ConnectionCause.Unconfirmed
    ConnectionFailureCause.SLOW_NETWORK -> ConnectionCause.SlowNetwork
    ConnectionFailureCause.CAPTIVE_PORTAL -> ConnectionCause.CaptivePortal
    ConnectionFailureCause.WRONG_CLOCK -> ConnectionCause.WrongClock
}

internal fun ConnectionCause.toShared(): ConnectionFailureCause = when (this) {
    ConnectionCause.Server -> ConnectionFailureCause.SERVER
    ConnectionCause.Offline -> ConnectionFailureCause.OFFLINE
    ConnectionCause.Unconfirmed -> ConnectionFailureCause.UNCONFIRMED
    ConnectionCause.SlowNetwork -> ConnectionFailureCause.SLOW_NETWORK
    ConnectionCause.CaptivePortal -> ConnectionFailureCause.CAPTIVE_PORTAL
    ConnectionCause.WrongClock -> ConnectionFailureCause.WRONG_CLOCK
}
