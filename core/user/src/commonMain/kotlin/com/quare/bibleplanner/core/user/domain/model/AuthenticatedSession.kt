package com.quare.bibleplanner.core.user.domain.model

/*
 * Why: isSignIn tells a session this device just signed in to (its data still to come from the server) from one
 * restored from storage, refreshed, or just created by a sign-up, which has nothing on the server yet.
 */
data class AuthenticatedSession(
    val userId: String,
    val isSignIn: Boolean,
)
