package com.quare.bibleplanner.core.episodes.data.datasource

private const val URL_SEPARATOR = '/'
private const val CURRENT_DIRECTORY = "."
private const val PARENT_DIRECTORY = ".."

// Why: a relative path from a timeline must never climb out of the downloads folder, even through a \ on Windows.
internal fun String.toEpisodePathSegments(systemSeparator: Char): List<String> {
    val segments = split(URL_SEPARATOR, systemSeparator)
        .filter { segment -> segment.isNotEmpty() && segment != CURRENT_DIRECTORY }
    require(PARENT_DIRECTORY !in segments) { "The episode path $this leaves its folder" }
    return segments
}

// Why: a Windows path (C:\Users\...) has backslashes and no leading slash, so its drive would be read as the URL's host.
internal fun String.toFileUrlPath(systemSeparator: Char): String {
    val path = replace(systemSeparator, URL_SEPARATOR)
    return if (path.startsWith(URL_SEPARATOR)) path else URL_SEPARATOR + path
}
