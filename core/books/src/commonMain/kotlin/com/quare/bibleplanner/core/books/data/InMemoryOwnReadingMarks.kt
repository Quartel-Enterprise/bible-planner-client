package com.quare.bibleplanner.core.books.data

import com.quare.bibleplanner.core.books.domain.OwnReadingMarks
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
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
    private val marksOutsideApp = MutableStateFlow(0)

    override fun onMarkedRead() {
        if (marksOutsideApp.value == 0) lastMarkedAt.value = timeSource.markNow()
    }

    override fun onSyncApplied() {
        lastMarkedAt.value = null
    }

    override fun hasJustMarked(): Boolean = marksOutsideApp.value == 0 &&
        lastMarkedAt.value?.let { it.elapsedNow() < recentMarkWindow } ?: false

    override suspend fun markOutsideApp(mark: suspend () -> Unit) {
        marksOutsideApp.update { it + 1 }
        try {
            mark()
        } finally {
            marksOutsideApp.update { it - 1 }
        }
    }
}
