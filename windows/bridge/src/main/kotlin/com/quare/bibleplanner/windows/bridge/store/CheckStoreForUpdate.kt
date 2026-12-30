package com.quare.bibleplanner.windows.bridge.store

import com.quare.bibleplanner.core.inappupdate.domain.model.UpdateAvailability
import com.quare.bibleplanner.core.inappupdate.domain.usecase.CheckForUpdate
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal class CheckStoreForUpdate(
    private val queue: StoreRequestQueue,
) : CheckForUpdate {
    private val timeout: Duration = 30.seconds

    override suspend fun invoke(): UpdateAvailability {
        val answer = withTimeoutOrNull(timeout) { queue.request(createRequest = StoreRequest::CheckForUpdate) }
            as? StoreAnswer.CheckForUpdate
        return when (answer?.result) {
            StoreUpdateCheck.Available -> UpdateAvailability.Available(
                versionId = answer.version ?: UNKNOWN_VERSION_ID,
                versionName = answer.version,
            )

            StoreUpdateCheck.UpToDate -> UpdateAvailability.NotAvailable

            StoreUpdateCheck.Failed, null -> UpdateAvailability.CheckFailed
        }
    }

    private companion object {
        // Why: below every real one, so the first version the Store does tell counts as newer and is prompted for.
        const val UNKNOWN_VERSION_ID = "0"
    }
}
