package com.quare.bibleplanner.core.provider.appcheck.domain.service

// Why: the edge functions answer only the genuine app, proven by a Firebase App Check token from each platform.
fun interface AppCheckTokenProvider {
    // Why: null where the platform has no App Check or can't get a token; the request then goes without one.
    suspend fun getToken(): String?
}
