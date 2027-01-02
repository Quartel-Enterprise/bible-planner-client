package com.quare.bibleplanner.core.episodes.domain.coordinator

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel

/*
 * Why: what the platform shows of a download outside the app (the Live Activity on iOS). The functions that suspend
 * return once it is shown, or given up on, since iOS may suspend the app as soon as the download ends.
 * Between a dismissal and the next showStarted nothing else shows the download, whose last progress may still arrive.
 */
interface EpisodeDownloadNotifier {
    suspend fun showStarted(key: EpisodeDownloadKeyModel)

    fun showProgress(
        key: EpisodeDownloadKeyModel,
        progress: Float,
    )

    // Why: a download stopped with its bytes kept, which goes on later: out of background time, or of connection.
    suspend fun showPaused(key: EpisodeDownloadKeyModel)

    suspend fun showComplete(key: EpisodeDownloadKeyModel)

    suspend fun showFailed(key: EpisodeDownloadKeyModel)

    suspend fun dismiss(key: EpisodeDownloadKeyModel)

    /*
     * Why: what an earlier launch left up may be of a download that no longer goes on. How one ended stays, since iOS
     * also launches the app in the background, with nobody there to have seen it.
     */
    suspend fun keepOnly(keys: Set<EpisodeDownloadKeyModel>)

    // Why: how a download ended goes too, once its episode is no longer on the device.
    suspend fun dismissAll()
}
