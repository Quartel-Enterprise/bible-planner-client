package com.quare.bibleplanner.core.watch.domain.startup

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class InitializeWatchContentTest {
    private val runningJobs = mutableSetOf<String>()
    private lateinit var initializeWatchContent: InitializeWatchContent

    @Test
    fun `GIVEN Bible versions that fail to update WHEN the app starts THEN every other job goes on`() = runTest {
        // Given
        prepareScenario(initializeBibleVersions = { error("database closed") })

        // When
        initializeWatchContent(backgroundScope)
        runCurrent()

        // Then
        assertEquals(
            expected = setOf("account", "session", "device", "sync", "firstSync", "chapters"),
            actual = runningJobs,
        )
    }

    @Test
    fun `GIVEN Bible versions still updating WHEN awaiting them THEN waits until they are done`() = runTest {
        // Given
        val versionsUpdate = CompletableDeferred<Unit>()
        prepareScenario(initializeBibleVersions = versionsUpdate::await)
        initializeWatchContent(backgroundScope)

        // When
        val wait = async { initializeWatchContent.awaitBibleVersions() }
        runCurrent()
        val isDoneBefore = wait.isCompleted
        versionsUpdate.complete(Unit)
        runCurrent()

        // Then
        assertFalse(isDoneBefore)
        assertTrue(wait.isCompleted)
    }

    private suspend fun keepRunning(job: String) {
        runningJobs += job
        try {
            awaitCancellation()
        } finally {
            runningJobs -= job
        }
    }

    private fun prepareScenario(initializeBibleVersions: suspend () -> Unit) {
        initializeWatchContent = InitializeWatchContent(
            seedWatchContent = {},
            keepWatchAccount = { keepRunning("account") },
            endRevokedWatchSession = { keepRunning("session") },
            observeDeviceRegistration = { keepRunning("device") },
            keepWatchSynced = { keepRunning("sync") },
            syncConnectedAccount = { keepRunning("firstSync") },
            initializeBibleVersions = initializeBibleVersions,
            keepUpcomingChaptersDownloaded = { keepRunning("chapters") },
        )
    }
}
