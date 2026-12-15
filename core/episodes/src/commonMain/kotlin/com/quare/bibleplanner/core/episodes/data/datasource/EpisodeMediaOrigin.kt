package com.quare.bibleplanner.core.episodes.data.datasource

import kotlin.concurrent.Volatile

// Why: the function names the media Worker's origin with every series it sends; thumbnails are public there.
internal class EpisodeMediaOrigin {
    @Volatile
    var baseUrl: String? = null
        private set

    // Why: a blank origin (an unset server setting) would point every thumbnail at a relative path, so it's ignored.
    fun update(baseUrl: String?) {
        val normalized = baseUrl?.trim()?.trimEnd('/')
        if (!normalized.isNullOrEmpty()) this.baseUrl = normalized
    }
}
