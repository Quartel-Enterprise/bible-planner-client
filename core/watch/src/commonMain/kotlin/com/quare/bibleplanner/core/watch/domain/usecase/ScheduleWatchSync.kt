package com.quare.bibleplanner.core.watch.domain.usecase

// Why: each platform schedules it its own way, so a mark made offline leaves when the network returns, app open or not.
fun interface ScheduleWatchSync {
    operator fun invoke()
}
