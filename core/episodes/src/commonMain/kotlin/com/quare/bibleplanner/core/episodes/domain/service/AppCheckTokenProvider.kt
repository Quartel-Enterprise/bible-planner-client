package com.quare.bibleplanner.core.episodes.domain.service

// Why: the episode function answers only the genuine app, proven by a Firebase App Check token from each platform.
fun interface AppCheckTokenProvider {
    // Why: null where the platform has no App Check yet; the function then refuses the request.
    suspend fun getToken(): String?
}
