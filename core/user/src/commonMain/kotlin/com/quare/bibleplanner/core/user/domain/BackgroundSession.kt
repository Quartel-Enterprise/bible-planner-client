package com.quare.bibleplanner.core.user.domain

import kotlinx.coroutines.flow.Flow

/*
 * Why: on Android and iOS the Supabase client drops its session while the app is in the background, and the app's
 * session status hides that on purpose. A request then goes out as anonymous, and row level security answers it with an
 * empty list instead of an error, so work done in the background makes sure of the session itself.
 */
interface BackgroundSession {
    // Why: loads the saved session if the client dropped it and renews it if it expired. False without one to use.
    suspend fun prepare(): Boolean

    fun isHeld(): Boolean

    // Why: what sends or brings the account's data stops when the client drops the session and starts again with it.
    fun observeIsHeld(): Flow<Boolean>
}
