package com.quare.bibleplanner.core.connection.domain.model

// Why: fileKey is the animation's name in bundledFiles/animations, drawn by scripts/connection-animations/generate.py.
enum class ConnectionIllustration(
    val fileKey: String,
) {
    SERVER(fileKey = "server"),
    OFFLINE(fileKey = "offline"),
    UNCONFIRMED(fileKey = "unconfirmed"),
    SLOW_NETWORK(fileKey = "slow_network"),
    CAPTIVE_PORTAL(fileKey = "captive_portal"),
    WRONG_CLOCK(fileKey = "wrong_clock"),
    NO_STORAGE(fileKey = "no_storage"),
    SESSION_ENDED(fileKey = "session_ended"),
}

fun ConnectionFailureCause.toIllustration(): ConnectionIllustration = when (this) {
    ConnectionFailureCause.SERVER -> ConnectionIllustration.SERVER
    ConnectionFailureCause.OFFLINE -> ConnectionIllustration.OFFLINE
    ConnectionFailureCause.UNCONFIRMED -> ConnectionIllustration.UNCONFIRMED
    ConnectionFailureCause.SLOW_NETWORK -> ConnectionIllustration.SLOW_NETWORK
    ConnectionFailureCause.CAPTIVE_PORTAL -> ConnectionIllustration.CAPTIVE_PORTAL
    ConnectionFailureCause.WRONG_CLOCK -> ConnectionIllustration.WRONG_CLOCK
}
