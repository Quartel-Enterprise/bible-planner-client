package com.quare.bibleplanner.core.watch.domain.startup

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.books.domain.usecase.InitializeBibleVersionsUseCase
import com.quare.bibleplanner.core.devices.domain.usecase.ObserveDeviceRegistration
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.core.watch.domain.usecase.EndRevokedWatchSession
import com.quare.bibleplanner.core.watch.domain.usecase.KeepUpcomingChaptersDownloaded
import com.quare.bibleplanner.core.watch.domain.usecase.KeepWatchAccount
import com.quare.bibleplanner.core.watch.domain.usecase.KeepWatchSynced
import com.quare.bibleplanner.core.watch.domain.usecase.SeedWatchContent
import com.quare.bibleplanner.core.watch.domain.usecase.SyncConnectedAccount
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// Why: both watches start with it, and each app adds what only it has.
class InitializeWatchContent(
    private val seedWatchContent: SeedWatchContent,
    private val keepWatchAccount: KeepWatchAccount,
    private val endRevokedWatchSession: EndRevokedWatchSession,
    private val observeDeviceRegistration: ObserveDeviceRegistration,
    private val keepWatchSynced: KeepWatchSynced,
    private val syncConnectedAccount: SyncConnectedAccount,
    private val initializeBibleVersions: InitializeBibleVersionsUseCase,
    private val keepUpcomingChaptersDownloaded: KeepUpcomingChaptersDownloaded,
) {
    private val areBibleVersionsReady = MutableStateFlow(false)

    operator fun invoke(coroutineScope: CoroutineScope) {
        coroutineScope.launch {
            // Why: first, since a wipe of the account resets the book rows and what the server sends lands on them.
            seedWatchContent()
            launch { keepWatchAccount() }
            launch { endRevokedWatchSession() }
            launch { observeDeviceRegistration() }
            launch { keepWatchSynced() }
            launch { syncConnectedAccount() }
            launch {
                // Why: first, since a version whose content changed drops the chapters that are already here.
                prepareBibleVersions()
                keepUpcomingChaptersDownloaded()
            }
        }
    }

    // Why: for the download a background refresh makes in a process that may have just started.
    suspend fun awaitBibleVersions() {
        areBibleVersionsReady.first { areReady -> areReady }
    }

    // Why: a failure thrown here would end the syncs launched beside it, and the chapters can do without a newer list.
    private suspend fun prepareBibleVersions() {
        suspendRunCatching { initializeBibleVersions() }
            .onFailure { throwable -> Logger.e(throwable) { "Failed to update the Bible versions" } }
        areBibleVersionsReady.value = true
    }
}
