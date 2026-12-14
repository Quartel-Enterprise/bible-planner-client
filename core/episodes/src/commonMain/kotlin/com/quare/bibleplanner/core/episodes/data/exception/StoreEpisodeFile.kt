package com.quare.bibleplanner.core.episodes.data.exception

import kotlinx.io.IOException

// Why: a full disk must read as a storage failure, not as the missing connection a failed download means.
internal inline fun <T> storeEpisodeFile(block: () -> T): T = try {
    block()
} catch (exception: IOException) {
    throw EpisodeStorageException(exception)
}
