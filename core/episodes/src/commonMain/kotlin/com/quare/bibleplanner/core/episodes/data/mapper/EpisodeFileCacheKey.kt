package com.quare.bibleplanner.core.episodes.data.mapper

private val grantParameter = Regex("([?&])$EPISODE_GRANT_PARAMETER=[^&#]*&?")

// Why: every fetch renews the grant in a file's URL, so an image cache keyed by the URL would never hit.
internal fun String.toEpisodeFileCacheKey(): String = replace(grantParameter) { match ->
    if (match.value.endsWith('&')) match.groupValues[1] else ""
}
