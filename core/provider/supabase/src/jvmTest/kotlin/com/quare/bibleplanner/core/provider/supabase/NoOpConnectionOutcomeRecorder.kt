package com.quare.bibleplanner.core.provider.supabase

import com.quare.bibleplanner.core.connection.domain.ConnectionOutcomeRecorder

internal class NoOpConnectionOutcomeRecorder : ConnectionOutcomeRecorder {
    override fun recordAnswer() {
    }

    override fun recordServerTrouble() {
    }

    override fun recordNoAnswer() {
    }
}
