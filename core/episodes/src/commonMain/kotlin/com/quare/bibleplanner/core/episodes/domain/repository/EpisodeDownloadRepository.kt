package com.quare.bibleplanner.core.episodes.domain.repository

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadResultModel
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.Flow

interface EpisodeDownloadRepository {
    val isSupported: Boolean

    fun observeDownloads(): Flow<List<EpisodeDownloadModel>>

    // Why: the books with a kept episode, read from the table alone, without the sizes observeDownloads reads on disk.
    fun observeDownloadedBookIds(): Flow<Set<BookId>>

    suspend fun download(
        key: EpisodeDownloadKeyModel,
        onProgress: (Float) -> Unit,
    ): EpisodeDownloadResultModel

    suspend fun delete(key: EpisodeDownloadKeyModel)

    suspend fun deleteAll()

    // Why: the downloads the app stopped in the middle (closed, killed or suspended), which resume from their bytes.
    suspend fun fetchInterrupted(): List<EpisodeDownloadKeyModel>

    suspend fun isInterrupted(key: EpisodeDownloadKeyModel): Boolean

    // Why: a stopped download that won't resume (cancelled) gives up the bytes it kept.
    suspend fun discardInterrupted(key: EpisodeDownloadKeyModel)

    // Why: the files no download owns any more (an app killed mid-download), removed while none is under way.
    suspend fun removeOrphans()
}
