package com.quare.bibleplanner.feature.bibleversion.domain.usecase

import com.quare.bibleplanner.core.books.domain.BibleVersionDownloadNotifier
import com.quare.bibleplanner.core.books.domain.repository.BibleDownloadFailureRepository
import com.quare.bibleplanner.core.books.domain.repository.DeletedVersionRepository
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatus
import com.quare.bibleplanner.core.provider.room.dao.BibleVersionDao
import com.quare.bibleplanner.core.provider.room.dao.VerseDao

class DeleteBibleVersionDownloadUseCase(
    private val bibleVersionDao: BibleVersionDao,
    private val verseDao: VerseDao,
    private val notifier: BibleVersionDownloadNotifier,
    private val deletedVersionRepository: DeletedVersionRepository,
    private val failureRepository: BibleDownloadFailureRepository,
) {
    suspend operator fun invoke(versionId: String) {
        notifier.dismiss(versionId)
        // Why: a failure left behind would download again, by itself, the version that was deleted.
        failureRepository.clear(versionId)
        // Why: before the status, or for a moment it would look like a version nobody ever downloaded.
        deletedVersionRepository.setVersionDeleted()
        bibleVersionDao.updateStatus(
            id = versionId,
            status = DownloadStatus.NOT_STARTED,
        )
        verseDao.deleteVerseTextsByVersion(versionId)
    }
}
