package com.quare.bibleplanner.core.user.domain.usecase

import com.quare.bibleplanner.core.user.domain.model.AuthenticatedSession
import io.github.jan.supabase.auth.status.SessionSource
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.map
import kotlin.time.Duration.Companion.seconds

internal class ObserveAuthenticatedSessionUseCase(
    private val sessionStatus: StateFlow<SessionStatus>,
) : ObserveAuthenticatedSession {
    /*
     * Why: Google and Apple ID tokens report a brand-new account as a SignIn too; its two stamps land this close
     * together, as IsNewAccountUseCase (feature/login) reads them, and it has nothing on the server to bring.
     */
    private val newAccountWindow = 10.seconds

    override fun invoke(): Flow<AuthenticatedSession?> = sessionStatus
        .map(::toAuthenticatedSession)
        .distinctUntilChangedBy { session -> session?.userId }

    private fun toAuthenticatedSession(status: SessionStatus): AuthenticatedSession? {
        val authenticated = status as? SessionStatus.Authenticated ?: return null
        val user = status.toAuthenticatedUser() ?: return null
        return AuthenticatedSession(
            userId = user.id,
            isSignIn = authenticated.source.isSignIn() && !user.isNewAccount(),
        )
    }

    private fun UserInfo.isNewAccount(): Boolean {
        val createdAt = createdAt ?: return false
        val lastSignInAt = lastSignInAt ?: return false
        return lastSignInAt - createdAt < newAccountWindow
    }

    // Why: External is the OAuth code exchange (the web's redirect back), a sign-in too.
    private fun SessionSource.isSignIn(): Boolean = this is SessionSource.SignIn || this is SessionSource.External
}
