package com.quare.bibleplanner.feature.read.presentation.download

import com.quare.bibleplanner.core.books.domain.BibleVersionDownloaderFacade
import com.quare.bibleplanner.core.books.domain.usecase.GetSelectedVersionIdFlow
import com.quare.bibleplanner.core.books.domain.usecase.InitializeBibleVersionsUseCase
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.platform.domain.usecase.RequestDownloadNotificationPermission
import com.quare.bibleplanner.feature.read.domain.usecase.ObserveFirstReadingDownload
import com.quare.bibleplanner.feature.read.presentation.model.ReadContentUiState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

// Why: downloads the selected version for a chapter that isn't on this device.
internal class ReadVersionDownloader(
    private val downloaderFacade: BibleVersionDownloaderFacade,
    private val getSelectedVersionIdFlow: GetSelectedVersionIdFlow,
    private val initializeBibleVersions: InitializeBibleVersionsUseCase,
    private val observeFirstReadingDownload: ObserveFirstReadingDownload,
    private val requestDownloadNotificationPermission: RequestDownloadNotificationPermission,
    private val trackEvent: TrackEvent,
) {
    suspend fun download(content: ReadContentUiState) {
        val missing = content as? ReadContentUiState.Error.ChapterNotFound
        // Why: a first run without a connection has no list of versions, and none can be downloaded before it.
        if (missing?.selectedBibleVersionName?.isEmpty() == true) initializeBibleVersions()
        val versionId = getSelectedVersionIdFlow().first()
        val isStalled = missing?.isDownloadStalled == true
        // Why: asking for a download that is still trying changes nothing, so the stalled one makes room for a new one.
        if (isStalled) downloaderFacade.pauseDownload(versionId)
        start(
            versionId = versionId,
            isResume = isStalled || missing?.downloadStatus is DownloadStatusModel.InProgress.Paused,
            source = SOURCE_READER,
        )
        requestDownloadNotificationPermission()
    }

    // Why: collected for as long as the reader is open, since the list of versions may only load later.
    suspend fun downloadForFirstReading(content: Flow<ReadContentUiState>) {
        combine(
            content.map { state -> state is ReadContentUiState.Error.ChapterNotFound },
            observeFirstReadingDownload(),
        ) { isMissing, isFirstReading -> isMissing && isFirstReading }
            .distinctUntilChanged()
            .collect { shouldDownload ->
                // Why: read again, since a version deleted meanwhile may reach one of the flows before the other.
                if (shouldDownload && observeFirstReadingDownload().first()) {
                    start(
                        versionId = getSelectedVersionIdFlow().first(),
                        isResume = false,
                        source = SOURCE_FIRST_READING,
                    )
                }
            }
    }

    private fun start(
        versionId: String,
        isResume: Boolean,
        source: String,
    ) {
        downloaderFacade.downloadVersion(versionId)
        trackEvent(
            name = AnalyticsEventNames.BIBLE_VERSION_DOWNLOAD_STARTED,
            params = mapOf(
                AnalyticsParams.VERSION_ID to versionId,
                AnalyticsParams.IS_RESUME to isResume,
                AnalyticsParams.SOURCE to source,
            ),
        )
    }

    private companion object {
        const val SOURCE_READER = "reader"
        const val SOURCE_FIRST_READING = "first_reading"
    }
}
