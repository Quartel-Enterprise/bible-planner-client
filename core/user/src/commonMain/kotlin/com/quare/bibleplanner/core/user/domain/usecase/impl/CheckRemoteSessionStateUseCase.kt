package com.quare.bibleplanner.core.user.domain.usecase.impl

import com.quare.bibleplanner.core.provider.supabase.session.isTemporaryRefreshFailure
import com.quare.bibleplanner.core.user.domain.model.RemoteSessionState
import com.quare.bibleplanner.core.user.domain.usecase.CheckRemoteSessionState
import com.quare.bibleplanner.core.utils.suspendRunCatching
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.exceptions.RestException

internal class CheckRemoteSessionStateUseCase(
    private val auth: Auth,
) : CheckRemoteSessionState {
    private val clientErrorStatusCodes = 400..499

    override suspend fun invoke(): RemoteSessionState = suspendRunCatching { auth.refreshCurrentSession() }
        .fold(
            onSuccess = { RemoteSessionState.ACTIVE },
            onFailure = { it.toRemoteSessionState() },
        )

    // Why: a late or rate-limited refresh says nothing of the session, so only other client errors mean it was revoked.
    private fun Throwable.toRemoteSessionState(): RemoteSessionState =
        if (this is RestException && statusCode in clientErrorStatusCodes && !isTemporaryRefreshFailure(statusCode)) {
            RemoteSessionState.REVOKED
        } else {
            RemoteSessionState.UNKNOWN
        }
}
