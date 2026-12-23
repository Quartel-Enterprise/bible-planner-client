package com.quare.bibleplanner.core.user.domain.usecase

import kotlinx.coroutines.flow.Flow

/*
 * Why: ObserveAuthenticatedUserId also emits null for a session still loading or failing to refresh offline. Here null
 * only means signed out, for what must not take an unknown session for a sign-out.
 */
fun interface ObserveSettledUserId {
    operator fun invoke(): Flow<String?>
}
