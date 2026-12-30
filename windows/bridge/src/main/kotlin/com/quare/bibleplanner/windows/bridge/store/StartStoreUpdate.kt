package com.quare.bibleplanner.windows.bridge.store

import com.quare.bibleplanner.core.inappupdate.domain.usecase.StartUpdate
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/*
 * Why: the download takes minutes and the prompt closes once this returns, so it goes on in a scope of its own. Not the
 * application's, whose last work the process waits for when the app closes.
 */
internal class StartStoreUpdate(
    private val queue: StoreRequestQueue,
    private val trackEvent: TrackEvent,
    private val scope: CoroutineScope,
) : StartUpdate {
    private var download: Job? = null

    override suspend fun invoke() {
        if (download?.isActive == true) return
        download = scope.launch {
            val answer = queue.request(createRequest = StoreRequest::Update) as? StoreAnswer.Update
            when (answer?.result) {
                StoreUpdateDownload.Downloaded -> track(AnalyticsEventNames.UPDATE_INSTALL_STARTED)
                StoreUpdateDownload.Failed -> track(AnalyticsEventNames.UPDATE_DOWNLOAD_FAILED)
                StoreUpdateDownload.Declined, null -> Unit
            }
        }
    }

    private fun track(name: String) {
        trackEvent(
            name = name,
            params = emptyMap(),
        )
    }
}
