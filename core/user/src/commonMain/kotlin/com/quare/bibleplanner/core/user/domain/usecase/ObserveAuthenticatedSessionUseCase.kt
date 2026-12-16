package com.quare.bibleplanner.core.user.domain.usecase

import com.quare.bibleplanner.core.user.domain.model.AuthenticatedSession
import io.github.jan.supabase.auth.status.SessionSource
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.map

internal class ObserveAuthenticatedSessionUseCase(
    private val sessionStatus: StateFlow<SessionStatus>,
) : ObserveAuthenticatedSession {
    override fun invoke(): Flow<AuthenticatedSession?> = sessionStatus
        .map(::toAuthenticatedSession)
        .distinctUntilChangedBy { session -> session?.userId }

    private fun toAuthenticatedSession(status: SessionStatus): AuthenticatedSession? {
        val authenticated = status as? SessionStatus.Authenticated ?: return null
        val userId = authenticated.session.user?.id ?: return null
        return AuthenticatedSession(
            userId = userId,
            isSignIn = authenticated.source.isSignIn(),
        )
    }

    // Why: External is the OAuth code exchange (the web's redirect back), a sign-in too.
    private fun SessionSource.isSignIn(): Boolean = this is SessionSource.SignIn || this is SessionSource.External
}
