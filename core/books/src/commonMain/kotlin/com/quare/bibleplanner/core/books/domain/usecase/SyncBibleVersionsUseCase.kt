package com.quare.bibleplanner.core.books.domain.usecase

import com.quare.bibleplanner.core.books.domain.model.VersionModel
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatus
import com.quare.bibleplanner.core.provider.room.dao.BibleVersionDao
import com.quare.bibleplanner.core.provider.room.dao.VerseDao
import com.quare.bibleplanner.core.provider.room.entity.BibleVersionEntity

internal class SyncBibleVersionsUseCase(
    private val bibleVersionDao: BibleVersionDao,
    private val verseDao: VerseDao,
) {
    suspend operator fun invoke(remoteVersions: List<VersionModel>) {
        remoteVersions.forEach { versionModel ->
            val existingVersion = bibleVersionDao.getVersionById(versionModel.id)
            if (existingVersion == null) {
                insertVersion(versionModel)
            } else {
                adoptRemoteVersionUnlessDownloaded(
                    existingVersion = existingVersion,
                    remoteVersion = versionModel,
                )
            }
        }
    }

    private suspend fun insertVersion(versionModel: VersionModel) {
        bibleVersionDao.insertVersion(
            BibleVersionEntity(
                id = versionModel.id,
                status = DownloadStatus.NOT_STARTED,
                totalChapters = versionModel.chapters,
                contentVersion = versionModel.version,
            ),
        )
    }

    private suspend fun adoptRemoteVersionUnlessDownloaded(
        existingVersion: BibleVersionEntity,
        remoteVersion: VersionModel,
    ) {
        val isContentOutdated = remoteVersion.version.isNotEmpty() &&
            existingVersion.contentVersion != remoteVersion.version
        if (!isContentOutdated) return
        /*
         * Why: outdated chapters don't count. An update cut off before its first new chapter has only those, and they
         * stay marked, so taking the new content version and chapter total here doesn't pass the old text for new.
         */
        val hasTexts = verseDao.countChaptersWithVersesByVersion(existingVersion.id) > 0
        val hasOnlySingleChapters = hasTexts && existingVersion.status == DownloadStatus.NOT_STARTED
        /*
         * Why: a version nobody downloaded whole offers no update, so chapters downloaded one by one would keep the old
         * text for good, beside newer ones. They are downloaded again when next read.
         */
        if (hasOnlySingleChapters) verseDao.deleteVerseTextsByVersion(existingVersion.id)
        if (!hasTexts || hasOnlySingleChapters) {
            bibleVersionDao.updateVersion(
                existingVersion.copy(
                    totalChapters = remoteVersion.chapters,
                    contentVersion = remoteVersion.version,
                ),
            )
        }
    }
}
