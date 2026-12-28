package com.quare.bibleplanner.core.date

import android.os.SystemClock
import kotlin.time.AbstractLongTimeSource
import kotlin.time.DurationUnit

/*
 * Why: Kotlin's monotonic clock stops while an Android phone sleeps, so an app left suspended for days would come back
 * with the time of the day it was opened. On Apple's systems it goes on counting.
 */
internal class ElapsedRealtimeTimeSource : AbstractLongTimeSource(DurationUnit.NANOSECONDS) {
    override fun read(): Long = SystemClock.elapsedRealtimeNanos()
}
