package com.quare.bibleplanner.core.user.domain.usecase

import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.StateFlow

internal class IsSignedOutUseCase(
    private val sessionStatus: StateFlow<SessionStatus>,
    private val awaitSessionRestored: AwaitSessionRestored,
) : IsSignedOut {
    override suspend fun invoke(): Boolean {
        awaitSessionRestored()
        return sessionStatus.value is SessionStatus.NotAuthenticated
    }
}
