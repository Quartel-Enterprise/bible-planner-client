package com.quare.bibleplanner.core.provider.supabase

import com.quare.bibleplanner.core.connection.domain.ConnectionOutcomeRecorder
import kotlin.time.Duration

internal class NoOpConnectionOutcomeRecorder : ConnectionOutcomeRecorder {
    override fun recordAnswer(duration: Duration) {
    }

    override fun recordServerTrouble() {
    }

    override fun recordNoAnswer() {
    }

    override fun recordWrongClock() {
    }
}
