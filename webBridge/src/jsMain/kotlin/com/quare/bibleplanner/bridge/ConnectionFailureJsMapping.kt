package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause

internal const val NO_STORAGE_KEY = "no_storage"
internal const val SESSION_LOST_KEY = "session_lost"

// Why: null is a failure with another reason, which each screen tells with its own generic text.
internal fun ConnectionFailureCause.toJsKey(): String = when (this) {
    ConnectionFailureCause.SERVER -> "server"
    ConnectionFailureCause.OFFLINE -> "offline"
    ConnectionFailureCause.UNCONFIRMED -> "unconfirmed"
    ConnectionFailureCause.SLOW_NETWORK -> "slow_network"
    ConnectionFailureCause.CAPTIVE_PORTAL -> "captive_portal"
    ConnectionFailureCause.WRONG_CLOCK -> "wrong_clock"
}

internal fun String.toConnectionFailureCause(): ConnectionFailureCause =
    ConnectionFailureCause.entries.firstOrNull { it.toJsKey() == this } ?: ConnectionFailureCause.UNCONFIRMED
