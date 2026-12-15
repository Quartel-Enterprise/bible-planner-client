package com.quare.bibleplanner.core.episodes.data.repository

import kotlin.time.Duration

internal data class CachedResult<T>(
    val result: T,
    val fetchedAtEpochMillis: Long,
) {
    fun isFresh(
        now: Long,
        lifetime: Duration,
    ): Boolean = now - fetchedAtEpochMillis < lifetime.inWholeMilliseconds
}
