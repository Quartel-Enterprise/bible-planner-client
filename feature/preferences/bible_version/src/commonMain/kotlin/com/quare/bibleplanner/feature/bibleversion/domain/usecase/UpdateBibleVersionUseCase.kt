package com.quare.bibleplanner.feature.bibleversion.domain.usecase

import com.quare.bibleplanner.core.books.domain.BibleVersionDownloaderFacade
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatus

class UpdateBibleVersionUseCase(
    private val deleteBibleVersionDownload: DeleteBibleVersionDownloadUseCase,
    private val downloaderFacade: BibleVersionDownloaderFacade,
) {
    suspend operator fun invoke(versionId: String) {
        // Why: a version being updated is still this device's; not started, the one picked on another device replaced it.
        deleteBibleVersionDownload(
            versionId = versionId,
            statusAfter = DownloadStatus.IN_PROGRESS,
        )
        downloaderFacade.downloadVersion(versionId)
    }
}
