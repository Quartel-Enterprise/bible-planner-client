package com.quare.bibleplanner.core.user.domain.usecase

import com.quare.bibleplanner.core.user.domain.model.SettledSession
import kotlinx.coroutines.flow.Flow

// Why: for what erases data when an account leaves, which must tell a sign-out from a session that is just not there.
fun interface ObserveSettledSession {
    operator fun invoke(): Flow<SettledSession>
}
