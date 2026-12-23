package com.quare.bibleplanner.core.user.domain.usecase

import com.quare.bibleplanner.core.user.domain.model.SettledSession
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapNotNull

internal class ObserveSettledSessionUseCase(
    private val sessionStatus: StateFlow<SessionStatus>,
) : ObserveSettledSession {
    override fun invoke(): Flow<SettledSession> = sessionStatus
        .mapNotNull { status -> status.toSettledSession() }
        .distinctUntilChanged()

    private fun SessionStatus.toSettledSession(): SettledSession? = if (this is SessionStatus.NotAuthenticated) {
        if (isSignOut) SettledSession.SignedOut else SettledSession.Missing
    } else {
        toAuthenticatedUser()?.let { user -> SettledSession.SignedIn(user.id) }
    }
}
