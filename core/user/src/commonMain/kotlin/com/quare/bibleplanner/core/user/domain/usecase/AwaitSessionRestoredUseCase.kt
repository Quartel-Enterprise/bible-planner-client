package com.quare.bibleplanner.core.user.domain.usecase

import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first

internal class AwaitSessionRestoredUseCase(
    private val sessionStatus: StateFlow<SessionStatus>,
) : AwaitSessionRestored {
    override suspend fun invoke() {
        sessionStatus.first { status -> status !is SessionStatus.Initializing }
    }
}
