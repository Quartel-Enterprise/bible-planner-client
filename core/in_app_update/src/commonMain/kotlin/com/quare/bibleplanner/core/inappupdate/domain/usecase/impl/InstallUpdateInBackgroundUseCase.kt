package com.quare.bibleplanner.core.inappupdate.domain.usecase.impl

import com.quare.bibleplanner.core.inappupdate.domain.model.UpdateDownloadState
import com.quare.bibleplanner.core.inappupdate.domain.usecase.InstallDownloadedUpdate
import com.quare.bibleplanner.core.inappupdate.domain.usecase.InstallUpdateInBackground
import com.quare.bibleplanner.core.inappupdate.domain.usecase.IsBackgroundWorkInProgress
import com.quare.bibleplanner.core.inappupdate.domain.usecase.ObserveHasLeftApp
import com.quare.bibleplanner.core.inappupdate.domain.usecase.ObserveUpdateDownloadState
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/*
 * Why: installing kills the app, so it waits for the person to be out of it. What goes on in the
 * background is asked about only once, as they leave or as the download ends: installing the moment someone pauses from
 * the notification would take its controls away as they use them. An install skipped here is tried again the next time
 * they leave, and what is paused by then no longer holds it: a session can stay paused for days.
 *
 * It outlives the screens: on Android up to 11, leaving with Back destroys the activity, and its ViewModels, before the
 * process is reported as in the background.
 */
internal class InstallUpdateInBackgroundUseCase(
    private val observeHasLeftApp: ObserveHasLeftApp,
    private val observeUpdateDownloadState: ObserveUpdateDownloadState,
    private val isBackgroundWorkInProgress: IsBackgroundWorkInProgress,
    private val installDownloadedUpdate: InstallDownloadedUpdate,
    private val applicationScope: ApplicationScope,
) : InstallUpdateInBackground {
    private var watchJob: Job? = null

    override fun invoke() {
        if (watchJob == null) watchJob = applicationScope.launch { installWhenAway() }
    }

    private suspend fun installWhenAway() {
        combine(
            observeHasLeftApp(),
            observeUpdateDownloadState(),
        ) { hasLeftApp, downloadState ->
            hasLeftApp && downloadState == UpdateDownloadState.Downloaded
        }.distinctUntilChanged().collect { isReadyToInstall ->
            if (isReadyToInstall && !isBackgroundWorkInProgress()) installDownloadedUpdate()
        }
    }
}
