package com.quare.bibleplanner.core.connection.domain.model

/*
 * Why: the person is only told to check their internet when the device itself says it has none. UNCONFIRMED is a
 * device with a network whose request nobody answered, which may be either side's fault, so no side is blamed.
 */
enum class ConnectionFailureCause {
    SERVER,
    OFFLINE,
    UNCONFIRMED,
}
