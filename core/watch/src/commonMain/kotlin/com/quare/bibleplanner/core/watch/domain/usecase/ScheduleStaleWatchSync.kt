package com.quare.bibleplanner.core.watch.domain.usecase

// Why: the system may ask for a glance in a process a sync started, so this one never replaces a sync already asked for.
fun interface ScheduleStaleWatchSync {
    operator fun invoke()
}
