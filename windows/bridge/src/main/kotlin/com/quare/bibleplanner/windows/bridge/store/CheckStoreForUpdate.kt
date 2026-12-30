package com.quare.bibleplanner.windows.bridge.store

import com.quare.bibleplanner.core.inappupdate.domain.model.UpdateAvailability
import com.quare.bibleplanner.core.inappupdate.domain.usecase.CheckForUpdate
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/*
 * Why: an update whose version the Store doesn't tell goes by the version it would replace, so once the person updates,
 * the next one counts as newer and the prompts start over.
 */
internal class CheckStoreForUpdate(
    private val queue: StoreRequestQueue,
    private val runningVersion: String,
) : CheckForUpdate {
    private val timeout: Duration = 30.seconds

    override suspend fun invoke(): UpdateAvailability {
        val answer = withTimeoutOrNull(timeout) { queue.request(createRequest = StoreRequest::CheckForUpdate) }
            as? StoreAnswer.CheckForUpdate
        return when (answer?.result) {
            StoreUpdateCheck.Available -> UpdateAvailability.Available(
                versionId = answer.version ?: runningVersion,
                versionName = answer.version,
            )

            StoreUpdateCheck.UpToDate -> UpdateAvailability.NotAvailable

            StoreUpdateCheck.Failed, null -> UpdateAvailability.CheckFailed
        }
    }
}
