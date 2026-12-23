package com.quare.bibleplanner.core.books.domain.model

import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel

data class BibleModel(
    val version: VersionModel,
    val downloadedChapters: Int,
    val downloadStatus: DownloadStatusModel,
    val isSelected: Boolean,
    // Why: picked on another device of the account; it becomes the selected one once it is downloaded here.
    val isWaitingForDownload: Boolean,
    val hasPendingUpdate: Boolean,
)
