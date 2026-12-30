package com.quare.bibleplanner.core.books.data

import com.quare.bibleplanner.core.books.domain.OwnReadingMarks
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

internal class InMemoryOwnReadingMarks(
    private val timeSource: TimeSource,
) : OwnReadingMarks {
    // Why: long enough for the database to tell the mark to whoever observes it, on a slow device too.
    private val recentMarkWindow: Duration = 10.seconds
    private val lastMarkedAt = MutableStateFlow<TimeMark?>(null)

    override fun onMarkedRead() {
        lastMarkedAt.value = timeSource.markNow()
    }

    override fun onSyncApplied() {
        lastMarkedAt.value = null
    }

    override fun hasJustMarked(): Boolean = lastMarkedAt.value?.let { it.elapsedNow() < recentMarkWindow } ?: false
}
