package com.quare.bibleplanner.core.user.domain.usecase

import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first

internal class IsSignedOutUseCase(
    private val sessionStatus: StateFlow<SessionStatus>,
) : IsSignedOut {
    override suspend fun invoke(): Boolean =
        sessionStatus.first { status -> status !is SessionStatus.Initializing } is SessionStatus.NotAuthenticated
}
