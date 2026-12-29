package com.quare.bibleplanner.core.aicontentreport.fake

import com.quare.bibleplanner.core.user.data.session.FreshSessionRunner
import com.quare.bibleplanner.core.user.domain.usecase.CheckRemoteSessionState
import io.github.jan.supabase.auth.Auth

// The clock stays at zero: no session looks about to expire, and only a refused call renews it.
internal fun createFreshSessionRunner(
    auth: Auth,
    checkRemoteSessionState: CheckRemoteSessionState,
): FreshSessionRunner = FreshSessionRunner(
    auth = auth,
    checkRemoteSessionState = checkRemoteSessionState,
    currentTimestampProvider = { 0L },
)
