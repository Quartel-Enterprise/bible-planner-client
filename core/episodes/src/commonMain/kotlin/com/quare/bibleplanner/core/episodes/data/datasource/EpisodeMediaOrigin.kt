package com.quare.bibleplanner.core.episodes.data.datasource

import kotlinx.coroutines.flow.MutableStateFlow

// Why: the function names the media Worker's origin with every series it sends; thumbnails are public there.
internal class EpisodeMediaOrigin {
    private val origin = MutableStateFlow<String?>(null)

    val baseUrl: String? get() = origin.value

    // Why: a blank origin (an unset server setting) would point every thumbnail at a relative path, so it's ignored.
    fun update(baseUrl: String?) {
        val normalized = baseUrl?.trim()?.trimEnd('/')
        if (!normalized.isNullOrEmpty()) origin.value = normalized
    }
}
