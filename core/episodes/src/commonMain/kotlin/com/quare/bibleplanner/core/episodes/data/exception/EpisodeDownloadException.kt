package com.quare.bibleplanner.core.episodes.data.exception

internal class EpisodeDownloadException(
    val statusCode: Int,
) : IllegalStateException("The episode file responded with status $statusCode")
