package com.quare.bibleplanner.core.inappupdate.domain.usecase.impl

import com.quare.bibleplanner.core.inappupdate.domain.UpdatePromptSource
import com.quare.bibleplanner.core.inappupdate.domain.model.UpdateAvailability
import com.quare.bibleplanner.core.inappupdate.domain.usecase.CheckForUpdate
import com.quare.bibleplanner.core.inappupdate.domain.usecase.IsUpdatePromptDue
import com.quare.bibleplanner.core.inappupdate.domain.usecase.RequestUpdatePromptIfNeeded
import com.quare.bibleplanner.core.inappupdate.domain.usecase.ShowUpdatePrompt
import kotlinx.coroutines.sync.Mutex

internal class RequestUpdatePromptIfNeededUseCase(
    private val checkForUpdate: CheckForUpdate,
    private val isUpdatePromptDue: IsUpdatePromptDue,
    private val showUpdatePrompt: ShowUpdatePrompt,
) : RequestUpdatePromptIfNeeded {
    // Why: each return to the app asks, and two checks still under way would both find the prompt due and show it twice.
    private val requestMutex = Mutex()

    override suspend fun invoke() {
        if (!requestMutex.tryLock()) return
        try {
            promptIfDue()
        } finally {
            requestMutex.unlock()
        }
    }

    private suspend fun promptIfDue() {
        // Why: a downloaded update restarts the app to install, so it waits for the person to leave the app.
        val availability = checkForUpdate() as? UpdateAvailability.Available ?: return
        if (isUpdatePromptDue(availability)) {
            showUpdatePrompt(
                availability = availability,
                source = UpdatePromptSource.STARTUP,
            )
        }
    }
}
