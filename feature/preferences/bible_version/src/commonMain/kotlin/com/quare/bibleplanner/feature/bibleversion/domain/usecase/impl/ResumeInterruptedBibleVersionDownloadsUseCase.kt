package com.quare.bibleplanner.feature.bibleversion.domain.usecase.impl

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.books.domain.BibleVersionDownloaderFacade
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatus
import com.quare.bibleplanner.core.provider.room.dao.BibleVersionDao
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.feature.bibleversion.domain.usecase.ResumeInterruptedBibleVersionDownloads

internal class ResumeInterruptedBibleVersionDownloadsUseCase(
    private val bibleVersionDao: BibleVersionDao,
    private val downloaderFacade: BibleVersionDownloaderFacade,
) : ResumeInterruptedBibleVersionDownloads {
    override suspend fun invoke() {
        suspendRunCatching { bibleVersionDao.getAllVersions() }
            .onFailure { error -> Logger.w(error) { "Could not find the interrupted Bible downloads" } }
            .getOrDefault(emptyList())
            .filter { version -> version.status == DownloadStatus.IN_PROGRESS }
            .forEach { version -> downloaderFacade.downloadVersion(version.id) }
    }
}
