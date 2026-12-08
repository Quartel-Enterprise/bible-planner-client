package com.quare.bibleplanner.core.episodes.data.datasource

import com.quare.bibleplanner.core.episodes.domain.service.AppCheckTokenProvider

// Why: where there is no Firebase App Check (desktop, web, a Mac build without Firebase), no token is sent.
internal class NoAppCheckTokenProvider : AppCheckTokenProvider {
    override suspend fun getToken(): String? = null
}
