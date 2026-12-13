package com.quare.bibleplanner.android.designsystem.date

import kotlin.time.Duration

private const val CLOCK_SECONDS_DIGITS = 2

// Why: the chapter and episode players write elapsed and remaining time alike, as minutes and two-digit seconds.
fun Duration.toClockText(): String = coerceAtLeast(Duration.ZERO).toComponents { minutes, seconds, _ ->
    "$minutes:${seconds.toString().padStart(CLOCK_SECONDS_DIGITS, '0')}"
}
