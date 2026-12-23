package com.quare.bibleplanner.wear.startup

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
import com.quare.bibleplanner.wear.glance.RefreshWearGlances
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal class InitializeWearContent(
    private val seedWatchContent: SeedWatchContent,
    private val refreshWearGlances: RefreshWearGlances,
    private val keepWatchSynced: KeepWatchSynced,
    private val syncConnectedAccount: SyncConnectedAccount,
    private val keepWatchAccount: KeepWatchAccount,
    private val endRevokedWatchSession: EndRevokedWatchSession,
    private val observeDeviceRegistration: ObserveDeviceRegistration,
    private val initializeBibleVersions: InitializeBibleVersionsUseCase,
    private val keepUpcomingChaptersDownloaded: KeepUpcomingChaptersDownloaded,
) {
    operator fun invoke(coroutineScope: CoroutineScope) {
        coroutineScope.launch {
            // Why: first, since a wipe of the account resets the book rows and what the server sends lands on them.
            seedWatchContent()
            launch { keepWatchAccount() }
            launch { endRevokedWatchSession() }
            launch { observeDeviceRegistration() }
            launch {
                /*
                 * Why: first, since a version whose content changed drops the chapters that are already here. A failure
                 * thrown here would end the syncs launched beside it.
                 */
                suspendRunCatching { initializeBibleVersions() }
                    .onFailure { throwable -> Logger.e(throwable) { "Failed to update the Bible versions" } }
                keepUpcomingChaptersDownloaded()
            }
            launch { refreshWearGlances() }
            launch { keepWatchSynced() }
            launch { syncConnectedAccount() }
        }
    }
}
