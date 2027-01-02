package com.quare.bibleplanner.core.episodes.fake

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadResultModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeDownloadRepository
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

// A download runs downloadBehavior, which by default never ends until it is cancelled.
internal class FakeEpisodeDownloadRepository(
    override val isSupported: Boolean,
    private val calls: MutableList<String>,
) : EpisodeDownloadRepository {
    val downloads = MutableStateFlow<List<EpisodeDownloadModel>>(emptyList())
    val downloadRequests = mutableListOf<EpisodeDownloadKeyModel>()
    val interrupted = MutableStateFlow<List<EpisodeDownloadKeyModel>>(emptyList())
    var downloadBehavior: suspend (EpisodeDownloadKeyModel, (Float) -> Unit) -> EpisodeDownloadResultModel =
        { _, _ -> awaitCancellation() }

    override fun observeDownloads(): Flow<List<EpisodeDownloadModel>> = downloads

    override fun observeDownloadedBookIds(): Flow<Set<BookId>> = downloads.map { models ->
        models.map { model -> model.key.bookId }.toSet()
    }

    override suspend fun download(
        key: EpisodeDownloadKeyModel,
        onProgress: (Float) -> Unit,
    ): EpisodeDownloadResultModel {
        downloadRequests += key
        // As the real one: pending until it succeeds, or fails for more than a lost connection.
        interrupted.value = (interrupted.value + key).distinct()
        val result = downloadBehavior(key, onProgress)
        val isStillPending = result is EpisodeDownloadResultModel.Failed && result.failure.isConnectionLost
        if (!isStillPending) interrupted.value -= key
        return result
    }

    override suspend fun delete(key: EpisodeDownloadKeyModel) {
        calls += "delete $key"
        downloads.value = downloads.value.filterNot { download -> download.key == key }
    }

    override suspend fun deleteAll() {
        calls += "deleteAll"
        downloads.value = emptyList()
    }

    override suspend fun fetchInterrupted(): List<EpisodeDownloadKeyModel> = interrupted.value

    override suspend fun isInterrupted(key: EpisodeDownloadKeyModel): Boolean = key in interrupted.value

    override suspend fun discardInterrupted(key: EpisodeDownloadKeyModel) {
        calls += "discardInterrupted $key"
        interrupted.value -= key
    }

    override suspend fun removeOrphans() {
        calls += "removeOrphans"
    }
}
