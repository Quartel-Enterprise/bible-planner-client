package com.quare.bibleplanner.core.connection.data

internal data class RequestStreak(
    val failureCount: Int,
    val hasServerTrouble: Boolean,
    val firstFailureAtMillis: Long?,
    val lastAttemptAtMillis: Long?,
)
