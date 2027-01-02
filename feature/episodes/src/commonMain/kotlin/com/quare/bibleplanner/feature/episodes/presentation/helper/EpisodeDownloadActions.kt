package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.usecase.CancelEpisodeDownload
import com.quare.bibleplanner.core.episodes.domain.usecase.DeleteAllEpisodeDownloads
import com.quare.bibleplanner.core.episodes.domain.usecase.DeleteEpisodeDownload
import com.quare.bibleplanner.core.episodes.domain.usecase.StartEpisodeDownload
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.locale.toLocaleTag

/*
 * Why: the series' rows, the player and the series' downloads list start, stop and remove downloads alike, and track
 * them alike, and so does the cancel button iOS shows outside the app.
 */
class EpisodeDownloadActions internal constructor(
    private val accessGate: EpisodeAccessGate,
    private val startEpisodeDownload: StartEpisodeDownload,
    private val cancelEpisodeDownload: CancelEpisodeDownload,
    private val deleteEpisodeDownload: DeleteEpisodeDownload,
    private val deleteAllEpisodeDownloads: DeleteAllEpisodeDownloads,
    private val trackEvent: TrackEvent,
) {
    suspend fun download(
        key: EpisodeDownloadKeyModel,
        isPro: Boolean,
    ) {
        val isAllowed = accessGate.requestDownloadAccess(
            bookId = key.bookId,
            episodeNumber = key.episode,
            isPro = isPro,
        )
        // Why: a tap on a download already under way starts nothing, so it isn't counted as a start.
        if (!isAllowed || !startEpisodeDownload(key)) return
        trackEvent(
            name = AnalyticsEventNames.EPISODE_DOWNLOAD_STARTED,
            params = key.toParams(),
        )
    }

    fun cancel(key: EpisodeDownloadKeyModel) {
        trackCancelled(key)
        cancelEpisodeDownload(key)
    }

    // Why: for who cancels it another way, such as the Live Activity's button on iOS, which waits for the cancel.
    fun trackCancelled(key: EpisodeDownloadKeyModel) {
        trackEvent(
            name = AnalyticsEventNames.EPISODE_DOWNLOAD_CANCELLED,
            params = key.toParams(),
        )
    }

    // Why: source is the screen whose row or player removed it: the series or the player.
    suspend fun delete(
        key: EpisodeDownloadKeyModel,
        source: String,
    ) {
        trackEvent(
            name = AnalyticsEventNames.EPISODE_DOWNLOAD_DELETED,
            params = key.toParams() + (AnalyticsParams.SOURCE to source),
        )
        deleteEpisodeDownload(key)
    }

    // Why: the list's own delete is tracked from its event, which carries the whole download.
    suspend fun deleteFromList(key: EpisodeDownloadKeyModel) {
        deleteEpisodeDownload(key)
    }

    // Why: the downloads under way are removed too, each counted as cancelled and in the total.
    suspend fun deleteAll(downloadedCount: Int) {
        val cancelled = deleteAllEpisodeDownloads()
        cancelled.forEach(::trackCancelled)
        trackEvent(
            name = AnalyticsEventNames.EPISODE_DOWNLOADS_DELETED_ALL,
            params = mapOf(AnalyticsParams.COUNT to downloadedCount + cancelled.size),
        )
    }

    private fun EpisodeDownloadKeyModel.toParams(): Map<String, Any> = mapOf(
        AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
        AnalyticsParams.EPISODE_NUMBER to episode,
        AnalyticsParams.LANGUAGE to language.toLocaleTag(),
    )
}
