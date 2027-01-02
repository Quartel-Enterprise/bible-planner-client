package com.quare.bibleplanner.core.provider.supabase

import com.quare.bibleplanner.core.connection.domain.ConnectionOutcomeRecorder
import kotlin.time.Duration

internal class FakeConnectionOutcomeRecorder : ConnectionOutcomeRecorder {
    var serverTroubleCount = 0
        private set
    var noAnswerCount = 0
        private set

    override fun recordAnswer(duration: Duration) {
    }

    override fun recordReached() {
    }

    override fun recordServerTrouble() {
        serverTroubleCount++
    }

    override fun recordNoAnswer() {
        noAnswerCount++
    }

    override fun recordWrongClock() {
    }
}
