package com.quare.bibleplanner.windows.bridge.reporting

import kotlin.time.Clock
import kotlin.time.Instant

internal class FakeClock(
    var now: Instant,
) : Clock {
    override fun now(): Instant = now
}
