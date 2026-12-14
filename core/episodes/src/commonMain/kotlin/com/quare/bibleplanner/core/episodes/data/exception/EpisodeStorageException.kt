package com.quare.bibleplanner.core.episodes.data.exception

internal class EpisodeStorageException(
    cause: Throwable,
) : IllegalStateException("Could not store the episode on the device", cause)
