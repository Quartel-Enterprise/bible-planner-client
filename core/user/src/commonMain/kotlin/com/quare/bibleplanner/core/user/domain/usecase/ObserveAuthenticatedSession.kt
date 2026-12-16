package com.quare.bibleplanner.core.user.domain.usecase

import com.quare.bibleplanner.core.user.domain.model.AuthenticatedSession
import kotlinx.coroutines.flow.Flow

// Why: emits again only when the user changes, so a token refresh never looks like a new sign-in.
fun interface ObserveAuthenticatedSession {
    operator fun invoke(): Flow<AuthenticatedSession?>
}
