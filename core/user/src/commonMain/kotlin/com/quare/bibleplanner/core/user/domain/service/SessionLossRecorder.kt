package com.quare.bibleplanner.core.user.domain.service

import kotlinx.coroutines.flow.StateFlow

// Why: a session that ended without the person asking has to be told, and the one that notices it has no screen.
interface SessionLossRecorder {
    val isSessionLost: StateFlow<Boolean>

    fun recordLost()

    fun recordSignedIn()
}
