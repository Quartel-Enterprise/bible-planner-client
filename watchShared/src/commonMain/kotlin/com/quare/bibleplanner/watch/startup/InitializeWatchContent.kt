package com.quare.bibleplanner.watch.startup

import com.quare.bibleplanner.core.devices.domain.usecase.ObserveDeviceRegistration
import com.quare.bibleplanner.core.watch.domain.usecase.EndRevokedWatchSession
import com.quare.bibleplanner.core.watch.domain.usecase.KeepWatchAccount
import com.quare.bibleplanner.core.watch.domain.usecase.KeepWatchSynced
import com.quare.bibleplanner.core.watch.domain.usecase.SeedWatchContent
import com.quare.bibleplanner.core.watch.domain.usecase.SyncConnectedAccount
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal class InitializeWatchContent(
    private val seedWatchContent: SeedWatchContent,
    private val keepWatchAccount: KeepWatchAccount,
    private val endRevokedWatchSession: EndRevokedWatchSession,
    private val observeDeviceRegistration: ObserveDeviceRegistration,
    private val keepWatchSynced: KeepWatchSynced,
    private val syncConnectedAccount: SyncConnectedAccount,
) {
    operator fun invoke(coroutineScope: CoroutineScope) {
        coroutineScope.launch {
            // Why: first, since a wipe of the account resets the book rows and what the server sends lands on them.
            seedWatchContent()
            launch { keepWatchAccount() }
            launch { endRevokedWatchSession() }
            launch { observeDeviceRegistration() }
            launch { keepWatchSynced() }
            launch { syncConnectedAccount() }
        }
    }
}
