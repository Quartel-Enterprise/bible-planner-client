package com.quare.bibleplanner.core.connection.domain

import kotlin.time.Duration

interface ConnectionOutcomeRecorder {
    fun recordAnswer(duration: Duration)

    fun recordServerTrouble()

    fun recordNoAnswer()

    // Why: a secure connection refuses a certificate whose dates don't match the device's clock.
    fun recordWrongClock()
}
