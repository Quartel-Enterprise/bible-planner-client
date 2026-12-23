package com.quare.bibleplanner.core.user.domain.usecase

import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map

internal class ObserveSettledUserIdUseCase(
    private val sessionStatus: StateFlow<SessionStatus>,
) : ObserveSettledUserId {
    override fun invoke(): Flow<String?> = sessionStatus
        .filter { status -> status is SessionStatus.Authenticated || status is SessionStatus.NotAuthenticated }
        .map { status -> status.toAuthenticatedUser()?.id }
        .distinctUntilChanged()
}
