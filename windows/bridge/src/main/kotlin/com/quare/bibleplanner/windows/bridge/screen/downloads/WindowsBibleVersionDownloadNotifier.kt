package com.quare.bibleplanner.windows.bridge.screen.downloads

import com.quare.bibleplanner.core.books.domain.BibleVersionDownloadNotifier

internal class WindowsBibleVersionDownloadNotifier(
    private val downloads: WindowsDownloads,
) : BibleVersionDownloadNotifier {
    override suspend fun showProgress(
        versionId: String,
        versionName: String,
        progress: Float,
    ) {
        downloads.start(
            id = getId(versionId),
            progress = progress,
        )
    }

    override suspend fun showPaused(
        versionId: String,
        versionName: String,
        progress: Float,
    ) {
        downloads.stop(getId(versionId))
    }

    override suspend fun showComplete(
        versionId: String,
        versionName: String,
    ) {
        showEnd(
            versionId = versionId,
            versionName = versionName,
            isSuccess = true,
        )
    }

    override suspend fun showError(
        versionId: String,
        versionName: String,
    ) {
        showEnd(
            versionId = versionId,
            versionName = versionName,
            isSuccess = false,
        )
    }

    override suspend fun dismiss(versionId: String) {
        val id = getId(versionId)
        downloads.stop(id)
        downloads.tell(DownloadsAction.Dismiss(id))
    }

    private fun showEnd(
        versionId: String,
        versionName: String,
        isSuccess: Boolean,
    ) {
        val id = getId(versionId)
        downloads.stop(id)
        downloads.tell(
            DownloadsAction.VersionEnded(
                id = id,
                name = versionName,
                isSuccess = isSuccess,
            ),
        )
    }

    private fun getId(versionId: String): String = "version-$versionId"
}
