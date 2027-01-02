package com.quare.bibleplanner.core.episodes.domain.coordinator

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import kotlinx.coroutines.Job

/*
 * Why: the platform keeps the app running while a download is under way (a worker on Android, a background task on
 * iOS), so leaving the app doesn't cut it off. onExpired runs when that time ends first; the download then stops
 * and resumes from its bytes later.
 */
interface EpisodeDownloadKeeper {
    fun keep(
        key: EpisodeDownloadKeyModel,
        download: Job,
        onExpired: suspend () -> Unit,
    )

    // Why: a cancelled download never resumes, so whatever the platform kept for it goes.
    fun forget(key: EpisodeDownloadKeyModel)
}
