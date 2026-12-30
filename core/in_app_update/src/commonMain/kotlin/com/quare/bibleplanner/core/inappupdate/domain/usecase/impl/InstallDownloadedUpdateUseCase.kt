package com.quare.bibleplanner.core.inappupdate.domain.usecase.impl

import com.quare.bibleplanner.core.inappupdate.domain.usecase.CompleteUpdateInstall
import com.quare.bibleplanner.core.inappupdate.domain.usecase.InstallDownloadedUpdate
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import kotlinx.coroutines.flow.MutableStateFlow

internal class InstallDownloadedUpdateUseCase(
    private val completeUpdateInstall: CompleteUpdateInstall,
    private val trackEvent: TrackEvent,
) : InstallDownloadedUpdate {
    /*
     * Why: a successful install kills the process, so getting here again in the same process means the
     * last attempt didn't go through and this is a retry of the same download, not a new install. The manual check and
     * the background install run on different threads.
     */
    private val hasTrackedInstall = MutableStateFlow(false)

    override suspend fun invoke() {
        val isFirstInstall = hasTrackedInstall.compareAndSet(
            expect = false,
            update = true,
        )
        if (isFirstInstall) {
            trackEvent(
                name = AnalyticsEventNames.UPDATE_INSTALL_STARTED,
                params = emptyMap(),
            )
        }
        completeUpdateInstall()
    }
}
