package com.quare.bibleplanner.feature.bibleversion.domain.usecase

import com.quare.bibleplanner.core.books.domain.BibleVersionDownloadNotifier
import com.quare.bibleplanner.core.books.domain.BibleVersionDownloaderFacade
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatus
import com.quare.bibleplanner.core.provider.room.dao.BibleVersionDao
import com.quare.bibleplanner.core.provider.room.dao.VerseDao

class UpdateBibleVersionUseCase(
    private val bibleVersionDao: BibleVersionDao,
    private val verseDao: VerseDao,
    private val notifier: BibleVersionDownloadNotifier,
    private val downloaderFacade: BibleVersionDownloaderFacade,
) {
    suspend operator fun invoke(versionId: String) {
        notifier.dismiss(versionId)
        /*
         * Why: marked instead of deleted, so the old text can be read until the new one takes its place, even when the
         * server is down. Before the status, or an update cut off in between would resume with nothing left to download.
         */
        verseDao.markChaptersOutdated(versionId)
        // Why: a version being updated is still this device's; not started, the one picked on another device replaced it.
        bibleVersionDao.updateStatus(
            id = versionId,
            status = DownloadStatus.IN_PROGRESS,
        )
        downloaderFacade.downloadVersion(versionId)
    }
}
