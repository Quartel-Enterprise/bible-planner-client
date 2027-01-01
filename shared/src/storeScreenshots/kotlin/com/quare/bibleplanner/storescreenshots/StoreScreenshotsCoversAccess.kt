package com.quare.bibleplanner.storescreenshots

/*
 * Why: the books' covers are never in this repository, so a capture that shows them asks the real get-episode-access
 * for them, with the app's own App Check token and no account. Returns the function's answer, or null when it refused.
 */
internal fun interface StoreScreenshotsCoversAccess {
    suspend fun requestOrNull(appCheckToken: String): String?
}
