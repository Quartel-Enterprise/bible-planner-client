package com.quare.bibleplanner.core.devices.domain.usecase

/*
 * Why: a watch gets its account from the phone, so signing out on the phone ends the watch's session too. It runs during
 * logout while the session is still authenticated, and a watch it can't reach never holds the logout back.
 */
fun interface SignOutWatches {
    suspend operator fun invoke()
}
