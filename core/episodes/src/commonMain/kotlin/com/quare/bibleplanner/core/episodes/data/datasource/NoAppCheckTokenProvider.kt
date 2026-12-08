package com.quare.bibleplanner.core.episodes.data.datasource

import com.quare.bibleplanner.core.episodes.domain.service.AppCheckTokenProvider

// Why: until each platform provides its App Check token, the function is called without one.
internal class NoAppCheckTokenProvider : AppCheckTokenProvider {
    override suspend fun getToken(): String? = null
}
