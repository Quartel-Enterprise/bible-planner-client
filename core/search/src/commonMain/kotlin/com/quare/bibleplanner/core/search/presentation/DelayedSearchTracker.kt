package com.quare.bibleplanner.core.search.presentation

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

// Why: search fields report every keystroke, so a search is tracked once per typing burst, after the typing stops.
class DelayedSearchTracker(
    private val scope: CoroutineScope,
) {
    private val trackDelay: Duration = 1.seconds
    private var trackJob: Job? = null
    private var lastQuery: String? = null
    private var pendingTrack: (() -> Unit)? = null

    // Why: [track] runs after the delay, so it can read the results of the search the person ended on.
    fun onQueryChange(
        query: String,
        track: () -> Unit,
    ) {
        // Why: a field can report the text it already holds (focus, recomposition), which is no new typing.
        if (query == lastQuery) {
            // Why: the repeat may carry results that loaded since, which the pending search should report.
            if (pendingTrack != null) pendingTrack = track
            return
        }
        lastQuery = query
        trackJob?.cancel()
        pendingTrack = null
        if (query.isBlank()) return
        pendingTrack = track
        trackJob = scope.launch {
            delay(trackDelay)
            val pending = pendingTrack
            pendingTrack = null
            pending?.invoke()
        }
    }

    // Why: the screen wrote this text itself (a suggestion), so its echo is no typing and the pending search stays.
    fun onQueryReplaced(query: String) {
        lastQuery = query
    }

    // Why: a search replaced before the typing stopped (cleared, a suggestion or a spoken query) never ended.
    fun cancel() {
        trackJob?.cancel()
        trackJob = null
        pendingTrack = null
        lastQuery = null
    }
}
