package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.books.domain.model.BibleModel
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import com.quare.bibleplanner.core.utils.locale.toLanguageOrNull
import com.quare.bibleplanner.core.utils.locale.toLocaleTag
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionFilterGroup
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionFilterType
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionsUiState

private const val DOWNLOADED_FILTER_KEY = "downloaded"

/*
 * Why: the mapping of BibleVersionPresenter lives in a file that isn't @JsExport, so its helpers stay out of the
 * library's exports (and their names can't clash there).
 */
internal fun BibleVersionsUiState.toJs(): JsBibleVersionsState = when (this) {
    BibleVersionsUiState.Loading -> createEmptyJsState(
        status = "loading",
        failureCause = null,
    )

    is BibleVersionsUiState.Error -> createEmptyJsState(
        status = "error",
        failureCause = cause?.toJsKey(),
    )

    is BibleVersionsUiState.Success -> JsBibleVersionsState(
        status = "success",
        groups = groups
            .map { group ->
                JsBibleVersionGroup(
                    language = group.language.toLocaleTag(),
                    versions = group.versions.map { version -> version.toJs() }.toTypedArray(),
                )
            }.toTypedArray(),
        searchQuery = searchQuery,
        searchCorrection = searchCorrection?.toJs(String::toString),
        filterOptions = filterOptions
            .map { option ->
                JsFilterOption(
                    type = option.type.toJsKey(),
                    isSelected = option.isSelected,
                    group = option.type.group.toJsKey(),
                )
            }.toTypedArray(),
        isFiltering = isFiltering,
        hasNoResults = hasNoResults,
        isSyncEnabled = isSyncEnabled,
        isLoggedIn = isLoggedIn,
        failureCause = null,
    )
}

private fun createEmptyJsState(
    status: String,
    failureCause: String?,
): JsBibleVersionsState = JsBibleVersionsState(
    status = status,
    groups = emptyArray(),
    searchQuery = "",
    searchCorrection = null,
    filterOptions = emptyArray(),
    isFiltering = false,
    hasNoResults = false,
    isSyncEnabled = false,
    isLoggedIn = false,
    failureCause = failureCause,
)

private fun BibleVersionFilterType.toJsKey(): String = when (this) {
    BibleVersionFilterType.Downloaded -> DOWNLOADED_FILTER_KEY
    is BibleVersionFilterType.ByLanguage -> language.toLocaleTag()
}

private fun BibleVersionFilterGroup.toJsKey(): String = when (this) {
    BibleVersionFilterGroup.Downloads -> "downloads"
    BibleVersionFilterGroup.Language -> "language"
}

// Why: the key handleFilterToggle gets back, null for one that names no filter.
internal fun String.toBibleVersionFilterType(): BibleVersionFilterType? = if (this == DOWNLOADED_FILTER_KEY) {
    BibleVersionFilterType.Downloaded
} else {
    toLanguageOrNull()?.let(BibleVersionFilterType::ByLanguage)
}

private fun BibleModel.toJs(): JsBibleVersion = JsBibleVersion(
    id = version.id,
    name = version.name,
    isSelected = isSelected,
    isWaitingForDownload = isWaitingForDownload,
    hasPendingUpdate = hasPendingUpdate,
    downloadStatus = when (downloadStatus) {
        DownloadStatusModel.NotStarted -> "not_started"
        is DownloadStatusModel.InProgress.Downloading -> "downloading"
        is DownloadStatusModel.InProgress.Paused -> "paused"
        DownloadStatusModel.Downloaded -> "downloaded"
    },
    progress = inProgress?.progress?.toDouble() ?: 0.0,
    progressText = inProgress?.progressStr.orEmpty(),
    sizeInBytes = version.size?.toDouble(),
    downloadedBytes = findDownloadedBytes()?.toDouble(),
)

// Why: the same Long truncation the apps' rows use for the downloaded part of the size.
private fun BibleModel.findDownloadedBytes(): Long? {
    val progress = inProgress?.progress ?: return null
    val size = version.size ?: return null
    return (size * progress).toLong()
}

private val BibleModel.inProgress: DownloadStatusModel.InProgress?
    get() = downloadStatus as? DownloadStatusModel.InProgress
