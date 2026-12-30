package com.quare.bibleplanner.core.inappupdate.domain.usecase.impl

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.date.HasCooldownElapsedUseCase
import com.quare.bibleplanner.core.inappupdate.domain.UpdatePromptSource
import com.quare.bibleplanner.core.inappupdate.domain.model.UpdateAvailability
import com.quare.bibleplanner.core.inappupdate.domain.usecase.CheckForUpdate
import com.quare.bibleplanner.core.inappupdate.domain.usecase.IsUpdatePromptDue
import com.quare.bibleplanner.core.inappupdate.domain.usecase.RequestUpdatePromptIfNeeded
import com.quare.bibleplanner.core.inappupdate.domain.usecase.ShowUpdatePrompt
import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import kotlinx.coroutines.sync.Mutex
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

internal class RequestUpdatePromptIfNeededUseCase(
    private val checkForUpdate: CheckForUpdate,
    private val isUpdatePromptDue: IsUpdatePromptDue,
    private val showUpdatePrompt: ShowUpdatePrompt,
    private val appForegroundStateHolder: AppForegroundStateHolder,
    private val currentTimestampProvider: CurrentTimestampProvider,
    private val hasCooldownElapsed: HasCooldownElapsedUseCase,
) : RequestUpdatePromptIfNeeded {
    // Why: each return to the app asks, and two checks still under way would both find the prompt due and show it twice.
    private val requestMutex = Mutex()

    // Why: kept in memory, so each run of the app checks at once and finds an update an earlier one downloaded.
    private var lastCheckedAt: Long? = null
    private val checkCooldown: Duration = 1.hours

    override suspend fun invoke() {
        if (!requestMutex.tryLock()) return
        try {
            promptIfDue()
        } finally {
            requestMutex.unlock()
        }
    }

    private suspend fun promptIfDue() {
        val isCheckDue = hasCooldownElapsed(
            lastOccurredAt = lastCheckedAt,
            cooldown = checkCooldown,
        )
        if (!isCheckDue) return
        val availability = checkForUpdate()
        // Why: a prompt nobody saw would count as shown and wait days, so a person who left meanwhile is asked on return.
        val isAnswered = availability != UpdateAvailability.CheckFailed && appForegroundStateHolder.isForeground.value
        if (!isAnswered) return
        lastCheckedAt = currentTimestampProvider.getCurrentTimestamp()
        // Why: a downloaded update restarts the app to install, so it waits for the person to leave the app.
        if (availability is UpdateAvailability.Available && isUpdatePromptDue(availability)) {
            showUpdatePrompt(
                availability = availability,
                source = UpdatePromptSource.STARTUP,
            )
        }
    }
}
