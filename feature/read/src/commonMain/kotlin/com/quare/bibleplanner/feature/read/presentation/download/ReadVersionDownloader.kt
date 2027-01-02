package com.quare.bibleplanner.feature.read.presentation.download

import com.quare.bibleplanner.core.books.domain.BibleVersionDownloaderFacade
import com.quare.bibleplanner.core.books.domain.usecase.GetSelectedVersionIdFlow
import com.quare.bibleplanner.core.books.domain.usecase.InitializeBibleVersionsUseCase
import com.quare.bibleplanner.core.books.domain.usecase.SetSelectedVersion
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.platform.domain.usecase.RequestDownloadNotificationPermission
import com.quare.bibleplanner.core.sync.domain.model.InitialSyncStatus
import com.quare.bibleplanner.core.sync.domain.usecase.ObserveInitialSyncStatus
import com.quare.bibleplanner.feature.read.domain.usecase.IsFirstReadingDownloadAutomatic
import com.quare.bibleplanner.feature.read.domain.usecase.ObserveReadingBible
import com.quare.bibleplanner.feature.read.presentation.model.ReadContentUiState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal class ReadVersionDownloader(
    private val isFirstReadingDownloadAutomatic: IsFirstReadingDownloadAutomatic,
    private val downloaderFacade: BibleVersionDownloaderFacade,
    private val getSelectedVersionIdFlow: GetSelectedVersionIdFlow,
    private val initializeBibleVersions: InitializeBibleVersionsUseCase,
    private val observeReadingBible: ObserveReadingBible,
    private val observeInitialSyncStatus: ObserveInitialSyncStatus,
    private val requestDownloadNotificationPermission: RequestDownloadNotificationPermission,
    private val setSelectedVersion: SetSelectedVersion,
    private val trackEvent: TrackEvent,
) {
    private val versionsArrivalTimeout: Duration = 3.seconds
    private val accountDataTimeout: Duration = 15.seconds
    private val downloadStartTimeout: Duration = 3.seconds
    private val firstReadingMutex = Mutex()

    // Why: the chapter shows by itself once the version that has it is the selected one.
    suspend fun readInDownloadedVersion(content: ReadContentUiState) {
        val versionId = (content as? ReadContentUiState.Error.ChapterNotFound)?.readableVersionId ?: return
        if (!setSelectedVersion(versionId)) return
        trackEvent(
            name = AnalyticsEventNames.BIBLE_VERSION_SELECTED,
            params = mapOf(
                AnalyticsParams.VERSION_ID to versionId,
                AnalyticsParams.SOURCE to SOURCE_READER,
            ),
        )
    }

    suspend fun resumeWhenFixed(content: ReadContentUiState) {
        val missing = content as? ReadContentUiState.Error.ChapterNotFound ?: return
        if (!missing.isResumedWhenFixed) return
        // Why: without the list nobody asked for a download yet, so only the list is loaded.
        if (missing.selectedBibleVersionName.isEmpty()) initializeBibleVersions() else download(content)
    }

    // Why: true when the download was stalled, which the reader has to read again to give the new one its own time.
    suspend fun download(content: ReadContentUiState): Boolean {
        val missing = content as? ReadContentUiState.Error.ChapterNotFound
        /*
         * Why: a first run without a connection has no list of versions, and none can be downloaded before it. Only where
         * the first reading downloads by itself, or while the screen tells a problem, does it ask for the list first;
         * elsewhere the tap always asks for the download.
         */
        val shouldLoadVersions = missing?.selectedBibleVersionName?.isEmpty() == true &&
            (isFirstReadingDownloadAutomatic() || missing.problem != null)
        if (shouldLoadVersions && !loadVersions()) return false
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
        return isStalled
    }

    private suspend fun loadVersions(): Boolean {
        initializeBibleVersions()
        // Why: a list that did load takes a moment to get here, and one that didn't never does.
        val reading = withTimeoutOrNull(versionsArrivalTimeout) {
            observeReadingBible().first { reading -> reading.bible != null }
        }
        // Why: the first reading downloads by itself once there is a list, so it isn't started and tracked twice.
        return reading?.isFirstReadingDownload == false
    }

    // Why: collected for as long as the reader is open, since the list of versions may only load later.
    suspend fun downloadForFirstReading(content: Flow<ReadContentUiState>) {
        if (!isFirstReadingDownloadAutomatic()) return
        combine(
            content.map { state -> state is ReadContentUiState.Error.ChapterNotFound },
            observeReadingBible(),
        ) { isMissing, reading -> isMissing && reading.isFirstReadingDownload }
            .distinctUntilChanged()
            .collect { shouldDownload ->
                if (!shouldDownload) return@collect
                /*
                 * Why: the account may bring another version, which only takes the place of one that didn't start. A slow
                 * account is not waited for any longer, since the screen already says that the version is downloading.
                 */
                withTimeoutOrNull(accountDataTimeout) {
                    observeInitialSyncStatus().first { status -> status != InitialSyncStatus.BRINGING_DATA }
                }
                startFirstReading()
            }
    }

    private suspend fun startFirstReading() {
        firstReadingMutex.withLock {
            // Why: read again, since the account, a deletion or another open reader may have changed it meanwhile.
            if (!observeReadingBible().first().isFirstReadingDownload) return
            start(
                versionId = getSelectedVersionIdFlow().first(),
                isResume = false,
                source = SOURCE_FIRST_READING,
            )
            // Why: the download takes a moment to show as started, and until then another reader would start it too.
            withTimeoutOrNull(downloadStartTimeout) {
                observeReadingBible().firstOrNull { reading -> !reading.isFirstReadingDownload }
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
