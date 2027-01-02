package com.quare.bibleplanner.core.books.domain.repository

import kotlinx.coroutines.flow.Flow

// Why: the download runs away from the screen that waits for it, which has to tell why it stopped.
interface BibleDownloadFailureRepository {
    fun observe(versionId: String): Flow<Throwable?>

    fun record(
        versionId: String,
        failure: Throwable,
    )

    fun clear(versionId: String)
}
