package com.quare.bibleplanner.core.watch.domain.model

// Why: a watch whose session ended says so and that its data is gone, unlike one nobody connected yet.
enum class WatchAccountState {
    NEVER_CONNECTED,
    CONNECTED,

    // Why: the session vanished with nobody signing out. The data waits here for its account to connect again.
    INTERRUPTED,

    // Why: saved before the data is erased, so an erase that dies halfway goes on when the app starts again.
    ENDING,
    ENDED,
}
