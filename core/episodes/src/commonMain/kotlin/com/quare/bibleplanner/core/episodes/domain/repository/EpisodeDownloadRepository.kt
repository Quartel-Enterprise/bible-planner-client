package com.quare.bibleplanner.core.episodes.domain.repository

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadResultModel
import kotlinx.coroutines.flow.Flow

interface EpisodeDownloadRepository {
    val isSupported: Boolean

    fun observeDownloads(): Flow<List<EpisodeDownloadModel>>

    suspend fun download(
        key: EpisodeDownloadKeyModel,
        onProgress: (Float) -> Unit,
    ): EpisodeDownloadResultModel

    suspend fun delete(key: EpisodeDownloadKeyModel)

    suspend fun deleteAll()

    // Why: the files no download owns any more (an app killed mid-download), removed while none is under way.
    suspend fun removeOrphans()
}
