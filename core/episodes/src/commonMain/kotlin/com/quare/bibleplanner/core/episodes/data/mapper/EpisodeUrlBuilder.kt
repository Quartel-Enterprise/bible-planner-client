package com.quare.bibleplanner.core.episodes.data.mapper

import io.ktor.http.encodeURLParameter

/*
 * Why: the Worker serves a file only with the grant in its URL (not a header), so ExoPlayer, AVPlayer
 * and the browser's audio element can stream and seek it with no custom loader.
 */
internal class EpisodeUrlBuilder {
    fun buildLanguageDirectory(
        baseUrl: String,
        languageTag: String,
    ): String = "${baseUrl.withTrailingSlash()}$languageTag/"

    fun resolve(
        directory: String,
        relativePath: String,
    ): String {
        var resolvedDirectory = directory.withTrailingSlash()
        var path = relativePath
        while (path.startsWith(PARENT_DIRECTORY)) {
            resolvedDirectory = resolvedDirectory.dropLast(1).substringBeforeLast('/') + "/"
            path = path.removePrefix(PARENT_DIRECTORY)
        }
        return resolvedDirectory + path
    }

    fun withGrant(
        url: String,
        grant: String,
    ): String = "$url?$GRANT_PARAMETER=${grant.encodeURLParameter()}"

    private fun String.withTrailingSlash(): String = if (endsWith('/')) this else "$this/"

    private companion object {
        const val PARENT_DIRECTORY = "../"
        const val GRANT_PARAMETER = "grant"
    }
}
