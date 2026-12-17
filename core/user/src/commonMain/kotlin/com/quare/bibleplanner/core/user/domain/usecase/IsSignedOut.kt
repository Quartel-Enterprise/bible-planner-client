package com.quare.bibleplanner.core.user.domain.usecase

/*
 * Why: true only when no account is signed in, once the saved session loaded. A session whose refresh failed (offline,
 * a server error) is still the person's and heals by itself, so it isn't signed out: offering a login over it could
 * mix two accounts' data.
 */
fun interface IsSignedOut {
    suspend operator fun invoke(): Boolean
}
