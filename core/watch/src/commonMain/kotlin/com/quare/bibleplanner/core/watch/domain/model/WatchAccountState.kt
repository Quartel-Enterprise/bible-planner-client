package com.quare.bibleplanner.core.watch.domain.model

// Why: a watch whose session ended says so and that its data is gone, unlike one nobody connected yet.
enum class WatchAccountState {
    NEVER_CONNECTED,
    CONNECTED,
    ENDED,
}
