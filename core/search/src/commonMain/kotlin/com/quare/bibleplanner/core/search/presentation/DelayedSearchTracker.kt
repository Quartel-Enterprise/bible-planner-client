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

    // Why: [track] runs after the delay, so it can read the results of the search the person ended on.
    fun onQueryChange(
        query: String,
        track: () -> Unit,
    ) {
        // Why: a field can report the text it already holds (focus, recomposition), which is no new typing.
        if (query == lastQuery) return
        lastQuery = query
        trackJob?.cancel()
        if (query.isBlank()) return
        trackJob = scope.launch {
            delay(trackDelay)
            track()
        }
    }

    // Why: the screen put text in the field itself (a suggestion), so its echo is no typing and the pending search stays.
    fun onQueryReplaced(query: String) {
        lastQuery = query
    }

    // Why: a search replaced before the typing stopped (cleared, a suggestion or a spoken query) never ended.
    fun cancel() {
        trackJob?.cancel()
        trackJob = null
        lastQuery = null
    }
}
