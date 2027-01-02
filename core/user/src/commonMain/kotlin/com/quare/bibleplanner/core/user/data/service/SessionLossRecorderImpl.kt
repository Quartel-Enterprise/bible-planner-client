package com.quare.bibleplanner.core.user.data.service

import com.quare.bibleplanner.core.user.domain.service.SessionLossRecorder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

internal class SessionLossRecorderImpl : SessionLossRecorder {
    override val isSessionLost: StateFlow<Boolean>
        field = MutableStateFlow(false)

    override fun recordLost() {
        isSessionLost.value = true
    }

    override fun recordSignedIn() {
        isSessionLost.value = false
    }
}
