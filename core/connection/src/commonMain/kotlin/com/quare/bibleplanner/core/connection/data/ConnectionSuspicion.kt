package com.quare.bibleplanner.core.connection.data

// Why: what the requests say alone. Only the last two need the network asked about, which costs a request.
internal enum class ConnectionSuspicion {
    NONE,
    SERVER,
    NO_ANSWER,
    SLOW_ANSWERS,
}
