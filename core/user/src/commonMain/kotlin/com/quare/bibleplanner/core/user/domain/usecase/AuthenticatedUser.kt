package com.quare.bibleplanner.core.user.domain.usecase

import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserInfo

// Why: the one place that decides who is signed in, so the user id and the session use cases never disagree.
internal fun SessionStatus.toAuthenticatedUser(): UserInfo? = (this as? SessionStatus.Authenticated)?.session?.user
