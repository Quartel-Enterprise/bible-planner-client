package com.quare.bibleplanner.core.connection.domain.model

/*
 * Why: the person is only told about their own side when the app is sure of it. UNCONFIRMED is a device whose network
 * works and whose request our server didn't answer, which a VPN or a filter causes as well as the server, so no side is
 * blamed.
 */
enum class ConnectionFailureCause(
    val analyticsValue: String,
) {
    SERVER(analyticsValue = "server"),
    OFFLINE(analyticsValue = "offline"),
    UNCONFIRMED(analyticsValue = "no_answer"),
    SLOW_NETWORK(analyticsValue = "slow_network"),
    CAPTIVE_PORTAL(analyticsValue = "captive_portal"),
    WRONG_CLOCK(analyticsValue = "wrong_clock"),
}
