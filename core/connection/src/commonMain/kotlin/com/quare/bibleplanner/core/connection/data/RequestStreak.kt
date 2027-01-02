package com.quare.bibleplanner.core.connection.data

internal data class RequestStreak(
    val failureCount: Int,
    val slowAnswerCount: Int,
    val hasServerTrouble: Boolean,
    val hasWrongClock: Boolean,
    val firstFailureAtMillis: Long?,
    val lastAttemptAtMillis: Long?,
)
