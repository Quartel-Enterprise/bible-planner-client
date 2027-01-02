package com.quare.bibleplanner.core.connection.domain.model

data class ConnectionTrouble(
    val cause: ConnectionFailureCause,
    val lastAttemptAtMillis: Long?,
)
