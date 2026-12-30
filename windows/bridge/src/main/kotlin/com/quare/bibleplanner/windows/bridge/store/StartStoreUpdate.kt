package com.quare.bibleplanner.windows.bridge.store

import com.quare.bibleplanner.core.inappupdate.domain.usecase.IsBackgroundWorkInProgress
import com.quare.bibleplanner.core.inappupdate.domain.usecase.StartUpdate
import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/*
 * Why: the download takes minutes and the prompt closes once this returns, so it goes on in a scope of its own. Not the
 * application's, whose last work the process waits for when the app closes.
 */
internal class StartStoreUpdate(
    private val queue: StoreRequestQueue,
    private val isBackgroundWorkInProgress: IsBackgroundWorkInProgress,
    private val appForegroundStateHolder: AppForegroundStateHolder,
    private val trackEvent: TrackEvent,
    private val scope: CoroutineScope,
) : StartUpdate {
    private val installRetryInterval: Duration = 2.seconds
    private var update: Job? = null

    override suspend fun invoke() {
        if (update?.isActive == true) return
        update = scope.launch {
            val answer = queue.request(createRequest = StoreRequest::Update) as? StoreAnswer.Update
            when (answer?.result) {
                StoreUpdateDownload.Downloaded -> installOnceIdle()
                StoreUpdateDownload.Failed -> track(AnalyticsEventNames.UPDATE_DOWNLOAD_FAILED)
                StoreUpdateDownload.Declined, null -> Unit
            }
        }
    }

    /*
     * Why: installing closes the app, and the download took minutes: by now the person may be listening, waiting for a
     * study or somewhere else, where Windows' question would come up over another app.
     */
    private suspend fun installOnceIdle() {
        while (!appForegroundStateHolder.isForeground.value || isBackgroundWorkInProgress()) delay(installRetryInterval)
        track(AnalyticsEventNames.UPDATE_INSTALL_STARTED)
        queue.request(createRequest = StoreRequest::Install)
    }

    private fun track(name: String) {
        trackEvent(
            name = name,
            params = emptyMap(),
        )
    }
}
