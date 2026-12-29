package com.quare.bibleplanner.core.provider.measurementprotocol

import kotlin.time.Clock
import kotlin.time.Instant

internal class FakeClock(
    var now: Instant,
) : Clock {
    override fun now(): Instant = now
}
