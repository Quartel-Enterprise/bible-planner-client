package com.quare.bibleplanner.core.episodes.data.mapper

import io.ktor.http.encodeURLParameter
import io.ktor.http.encodeURLPathPart

// Why: the query parameter the Worker reads the grant from; image caches drop it from their keys.
internal const val EPISODE_GRANT_PARAMETER = "grant"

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
        if (relativePath.contains(SCHEME_SEPARATOR)) return relativePath
        val origin = directory.substringBefore(SCHEME_SEPARATOR) + SCHEME_SEPARATOR +
            directory.substringAfter(SCHEME_SEPARATOR).substringBefore('/')
        if (relativePath.startsWith('/')) return origin + relativePath
        var resolvedDirectory = directory.withTrailingSlash()
        var path = relativePath
        while (path.startsWith(PARENT_DIRECTORY)) {
            // Why: a path can't climb above the origin, as a browser resolves it.
            if (resolvedDirectory.length > origin.length + 1) {
                resolvedDirectory = resolvedDirectory.dropLast(1).substringBeforeLast('/') + "/"
            }
            path = path.removePrefix(PARENT_DIRECTORY)
        }
        return resolvedDirectory + path
    }

    // Why: a file name from the timeline may hold spaces, "#" or "&", which would cut the URL or its query.
    fun encodeFileName(fileName: String): String = fileName.encodeURLPathPart()

    fun withGrant(
        url: String,
        grant: String,
    ): String {
        val separator = if (url.contains('?')) '&' else '?'
        return "$url$separator$EPISODE_GRANT_PARAMETER=${grant.encodeURLParameter()}"
    }

    private fun String.withTrailingSlash(): String = if (endsWith('/')) this else "$this/"

    private companion object {
        const val SCHEME_SEPARATOR = "://"
        const val PARENT_DIRECTORY = "../"
    }
}
