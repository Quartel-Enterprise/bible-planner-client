package com.quare.bibleplanner.core.episodes.domain.coordinator

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadEventModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

// Why: a download outlives the screen that started it, so it runs on the application's scope.
interface EpisodeDownloadCoordinator {
    val isSupported: Boolean
    val progressByKey: StateFlow<Map<EpisodeDownloadKeyModel, Float>>
    val events: Flow<EpisodeDownloadEventModel>

    // Why: false when nothing started (the platform keeps no downloads, or this one is already under way).
    fun start(key: EpisodeDownloadKeyModel): Boolean

    fun cancel(key: EpisodeDownloadKeyModel)

    // Why: returns once the cancelled download removed its files, so a delete after it can't race them.
    suspend fun cancelAndWait(key: EpisodeDownloadKeyModel)

    // Why: the downloads the app stopped in the middle go on, at every launch and on iOS on coming back.
    fun resumeInterrupted()

    /*
     * Why: Android's worker resumes the key's stopped download, if any, and returns once none of it is under way,
     * telling whether it is still stopped (it lost the connection), so the worker tries again once it's back.
     */
    suspend fun runInterrupted(key: EpisodeDownloadKeyModel): Boolean
}
