package com.quare.bibleplanner.wear.startup

import com.quare.bibleplanner.core.books.domain.usecase.InitializeBibleVersionsUseCase
import com.quare.bibleplanner.core.books.domain.usecase.InitializeBooksIfNeededUseCase
import com.quare.bibleplanner.core.books.domain.usecase.ObserveSelectedVersionSync
import com.quare.bibleplanner.core.devices.domain.usecase.ObserveDeviceRegistration
import com.quare.bibleplanner.core.plan.domain.usecase.EnsureDefaultPlanStartDateUseCase
import com.quare.bibleplanner.core.sync.domain.usecase.ObserveSync
import com.quare.bibleplanner.core.watch.domain.usecase.EndRevokedWatchSession
import com.quare.bibleplanner.core.watch.domain.usecase.KeepUpcomingChaptersDownloaded
import com.quare.bibleplanner.core.watch.domain.usecase.KeepWatchAccount
import com.quare.bibleplanner.core.watch.domain.usecase.KeepWatchSynced
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch

internal class InitializeWearContent(
    private val initializeBooksIfNeeded: InitializeBooksIfNeededUseCase,
    private val ensureDefaultPlanStartDate: EnsureDefaultPlanStartDateUseCase,
    private val keepWatchSynced: KeepWatchSynced,
    private val observeSync: ObserveSync,
    private val keepWatchAccount: KeepWatchAccount,
    private val endRevokedWatchSession: EndRevokedWatchSession,
    private val observeDeviceRegistration: ObserveDeviceRegistration,
    private val observeSelectedVersionSync: ObserveSelectedVersionSync,
    private val initializeBibleVersions: InitializeBibleVersionsUseCase,
    private val keepUpcomingChaptersDownloaded: KeepUpcomingChaptersDownloaded,
) {
    operator fun invoke(coroutineScope: CoroutineScope) {
        coroutineScope.launch {
            listOf(
                launch { initializeBooksIfNeeded() },
                launch { ensureDefaultPlanStartDate() },
            ).joinAll()
            // Why: all after the book rows exist: a wipe of the account resets them, and what the server sends lands on them.
            launch { keepWatchAccount() }
            launch { endRevokedWatchSession() }
            launch { observeDeviceRegistration() }
            launch { observeSelectedVersionSync() }
            launch {
                // Why: first, since a version whose content changed drops the chapters that are already here.
                initializeBibleVersions()
                keepUpcomingChaptersDownloaded()
            }
            launch { keepWatchSynced() }
            launch { observeSync() }
        }
    }
}
