package com.quare.bibleplanner.core.episodes.domain.coordinator

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadEventModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadResultModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeDownloadRepository
import com.quare.bibleplanner.core.episodes.fake.FakeEpisodeDownloadRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class EpisodeDownloadCoordinatorImplTest {
    private val key = EpisodeDownloadKeyModel(
        bookId = BookId.GEN,
        episode = 3,
        language = Language.PORTUGUESE_BRAZIL,
    )
    private lateinit var coordinator: EpisodeDownloadCoordinatorImpl
    private lateinit var repository: FakeEpisodeDownloadRepository
    private lateinit var tracked: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var events: MutableList<EpisodeDownloadEventModel>
    private lateinit var calls: MutableList<String>
    private lateinit var keeper: FakeEpisodeDownloadKeeper

    @Test
    fun `GIVEN an episode WHEN starting its download THEN adds it to the progress at 0`() = runTest {
        // Given
        prepareScenario()

        // When
        coordinator.start(key)

        // Then
        assertEquals(mapOf(key to 0f), coordinator.progressByKey.value)
    }

    @Test
    fun `GIVEN a running download WHEN it reports progress THEN the progress follows it`() = runTest {
        // Given
        prepareScenario(
            download = { _, onProgress ->
                onProgress(0.4f)
                awaitCancellation()
            },
        )

        // When
        coordinator.start(key)
        runCurrent()

        // Then
        assertEquals(mapOf(key to 0.4f), coordinator.progressByKey.value)
    }

    @Test
    fun `GIVEN a running download WHEN it reports progress within one percent THEN publishes it once`() = runTest {
        // Given
        prepareScenario(
            download = { _, onProgress ->
                onProgress(0.401f)
                onProgress(0.402f)
                onProgress(0.404f)
                awaitCancellation()
            },
        )
        val published = mutableListOf<Map<EpisodeDownloadKeyModel, Float>>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            coordinator.progressByKey.collect { value -> published += value }
        }

        // When
        coordinator.start(key)
        runCurrent()

        // Then
        assertEquals(
            listOf<Map<EpisodeDownloadKeyModel, Float>>(
                emptyMap(),
                mapOf(key to 0f),
                mapOf(key to 0.4f),
            ),
            published,
        )
    }

    @Test
    fun `GIVEN files left by an earlier launch WHEN the first download starts THEN removes them first`() = runTest {
        // Given
        prepareScenario()

        // When
        coordinator.start(key)
        runCurrent()

        // Then
        assertEquals(listOf("removeOrphans"), calls)
        assertEquals(listOf(key), repository.downloadRequests)
    }

    @Test
    fun `GIVEN a running download WHEN starting the same episode again THEN answers that nothing started`() = runTest {
        // Given
        prepareScenario()
        val isFirstStarted = coordinator.start(key)
        runCurrent()

        // When
        val isSecondStarted = coordinator.start(key)

        // Then
        assertTrue(isFirstStarted)
        assertFalse(isSecondStarted)
    }

    @Test
    fun `GIVEN a running download WHEN starting the same episode again THEN downloads it only once`() = runTest {
        // Given
        prepareScenario()
        coordinator.start(key)
        runCurrent()

        // When
        coordinator.start(key)
        runCurrent()

        // Then
        assertEquals(listOf(key), repository.downloadRequests)
    }

    @Test
    fun `GIVEN a download that succeeds WHEN it finishes THEN tracks it completed with its whole megabytes`() =
        runTest {
            // Given
            prepareScenario(download = { downloadKey, _ -> success(downloadKey) })

            // When
            coordinator.start(key)
            runCurrent()

            // Then
            assertEquals(
                listOf<Pair<String, Map<String, Any>>>(
                    "episode_download_completed" to mapOf(
                        "book_id" to "gen",
                        "episode_number" to 3,
                        "language" to "pt-BR",
                        "size_mb" to 5,
                    ),
                ),
                tracked,
            )
        }

    @Test
    fun `GIVEN a download that succeeds WHEN it finishes THEN emits nothing and leaves the progress`() = runTest {
        // Given
        prepareScenario(download = { downloadKey, _ -> success(downloadKey) })

        // When
        coordinator.start(key)
        runCurrent()

        // Then
        assertTrue(events.isEmpty())
        assertEquals(emptyMap(), coordinator.progressByKey.value)
    }

    @Test
    fun `GIVEN a download that fails WHEN it finishes THEN tracks the failure reason and emits Failed`() = runTest {
        // Given
        prepareScenario(
            download = { _, _ -> EpisodeDownloadResultModel.Failed(EpisodeFailureModel.NO_CONNECTION) },
        )

        // When
        coordinator.start(key)
        runCurrent()

        // Then
        assertEquals(
            listOf<Pair<String, Map<String, Any>>>(
                "episode_download_failed" to mapOf(
                    "book_id" to "gen",
                    "episode_number" to 3,
                    "language" to "pt-BR",
                    "reason" to "no_connection",
                ),
            ),
            tracked,
        )
        assertEquals(
            listOf<EpisodeDownloadEventModel>(
                EpisodeDownloadEventModel.Failed(
                    key = key,
                    isNoStorage = false,
                ),
            ),
            events,
        )
        assertEquals(emptyMap(), coordinator.progressByKey.value)
    }

    @Test
    fun `GIVEN no room on the device WHEN the download finishes THEN tracks no_storage and emits Failed`() = runTest {
        // Given
        prepareScenario(download = { _, _ -> EpisodeDownloadResultModel.NoStorage })

        // When
        coordinator.start(key)
        runCurrent()

        // Then
        assertEquals(
            listOf<Pair<String, Map<String, Any>>>(
                "episode_download_failed" to mapOf(
                    "book_id" to "gen",
                    "episode_number" to 3,
                    "language" to "pt-BR",
                    "reason" to "no_storage",
                ),
            ),
            tracked,
        )
        assertEquals(
            listOf<EpisodeDownloadEventModel>(
                EpisodeDownloadEventModel.Failed(
                    key = key,
                    isNoStorage = true,
                ),
            ),
            events,
        )
    }

    @Test
    fun `GIVEN a running download WHEN cancelling it THEN clears its progress at once`() = runTest {
        // Given
        prepareScenario()
        coordinator.start(key)
        runCurrent()

        // When
        coordinator.cancel(key)

        // Then
        assertEquals(emptyMap(), coordinator.progressByKey.value)
    }

    @Test
    fun `GIVEN a running download WHEN cancelling it THEN stops it without tracking or emitting anything`() = runTest {
        // Given
        var isStopped = false
        prepareScenario(
            download = { _, _ ->
                try {
                    awaitCancellation()
                } finally {
                    isStopped = true
                }
            },
        )
        coordinator.start(key)
        runCurrent()

        // When
        coordinator.cancel(key)
        runCurrent()

        // Then
        assertTrue(isStopped)
        assertEquals(emptyList(), tracked)
        assertEquals(emptyList(), events)
    }

    @Test
    fun `GIVEN a cancelled download that still reports progress WHEN it reports THEN stays out of the progress`() =
        runTest {
            // Given
            val gate = CompletableDeferred<Unit>()
            prepareScenario(
                download = { _, onProgress ->
                    withContext(NonCancellable) {
                        gate.await()
                        onProgress(0.7f)
                    }
                    awaitCancellation()
                },
            )
            coordinator.start(key)
            runCurrent()
            coordinator.cancel(key)

            // When
            gate.complete(Unit)
            runCurrent()

            // Then
            assertEquals(emptyMap(), coordinator.progressByKey.value)
        }

    @Test
    fun `GIVEN a download started again after a cancel WHEN the cancelled one ends THEN keeps the new one`() = runTest {
        // Given
        val firstGate = CompletableDeferred<Unit>()
        var calls = 0
        prepareScenario(
            download = { _, onProgress ->
                calls++
                if (calls == 1) {
                    withContext(NonCancellable) { firstGate.await() }
                } else {
                    onProgress(0.5f)
                }
                awaitCancellation()
            },
        )
        coordinator.start(key)
        runCurrent()
        coordinator.cancel(key)
        coordinator.start(key)
        runCurrent()

        // When
        firstGate.complete(Unit)
        runCurrent()

        // Then
        assertEquals(mapOf(key to 0.5f), coordinator.progressByKey.value)
        assertEquals(
            listOf(
                key,
                key,
            ),
            repository.downloadRequests,
        )
    }

    @Test
    fun `GIVEN a download started again after a cancel WHEN the new one finishes THEN reports its result`() = runTest {
        // Given
        val secondGate = CompletableDeferred<Unit>()
        var calls = 0
        prepareScenario(
            download = { downloadKey, _ ->
                calls++
                if (calls == 1) awaitCancellation()
                secondGate.await()
                success(downloadKey)
            },
        )
        coordinator.start(key)
        runCurrent()
        coordinator.cancel(key)
        coordinator.start(key)
        runCurrent()

        // When
        secondGate.complete(Unit)
        runCurrent()

        // Then
        assertEquals(listOf("episode_download_completed"), tracked.map { (name, _) -> name })
        assertEquals(emptyMap(), coordinator.progressByKey.value)
    }

    @Test
    fun `GIVEN a cancelled download still cleaning up WHEN starting it again THEN waits before downloading`() =
        runTest {
            // Given
            val cleanupGate = CompletableDeferred<Unit>()
            prepareScenario(
                download = { _, _ ->
                    try {
                        awaitCancellation()
                    } finally {
                        withContext(NonCancellable) { cleanupGate.await() }
                    }
                },
            )
            coordinator.start(key)
            runCurrent()
            coordinator.cancel(key)

            // When
            coordinator.start(key)
            runCurrent()

            // Then
            assertEquals(listOf(key), repository.downloadRequests)
            cleanupGate.complete(Unit)
            runCurrent()
            assertEquals(
                listOf(
                    key,
                    key,
                ),
                repository.downloadRequests,
            )
        }

    @Test
    fun `GIVEN a download cleaning up after a cancel WHEN cancelling and waiting THEN returns once it is done`() =
        runTest {
            // Given
            val cleanupGate = CompletableDeferred<Unit>()
            prepareScenario(
                download = { _, _ ->
                    try {
                        awaitCancellation()
                    } finally {
                        withContext(NonCancellable) { cleanupGate.await() }
                    }
                },
            )
            coordinator.start(key)
            runCurrent()

            // When
            val waiting = backgroundScope.launch { coordinator.cancelAndWait(key) }
            runCurrent()

            // Then
            assertTrue(waiting.isActive)
            cleanupGate.complete(Unit)
            runCurrent()
            assertTrue(waiting.isCompleted)
        }

    @Test
    fun `GIVEN no download of an episode WHEN cancelling it THEN changes nothing`() = runTest {
        // Given
        prepareScenario()

        // When
        coordinator.cancel(key)

        // Then
        assertEquals(emptyMap(), coordinator.progressByKey.value)
        assertEquals(emptyList(), tracked)
    }

    @Test
    fun `GIVEN a paused download WHEN cancelling it THEN discards its kept bytes and forgets it`() = runTest {
        // Given
        prepareScenario(interrupted = listOf(key))
        coordinator.start(key)
        runCurrent()
        keeper.expire(key)
        runCurrent()

        // When
        coordinator.cancelAndWait(key)

        // Then
        assertEquals(emptyList(), repository.interrupted.value)
        assertEquals(listOf(key), keeper.forgotten)
        assertEquals(1, calls.count { call -> call == "discardInterrupted $key" })
    }

    @Test
    fun `GIVEN a download cancelled twice WHEN starting it again THEN no discard runs after it starts`() = runTest {
        // Given
        prepareScenario(
            download = { _, _ ->
                calls += "download"
                awaitCancellation()
            },
            interrupted = listOf(key),
        )
        coordinator.start(key)
        runCurrent()
        coordinator.cancel(key)
        coordinator.cancel(key)

        // When
        coordinator.start(key)
        runCurrent()

        // Then
        assertEquals("download", calls.last())
    }

    @Test
    fun `GIVEN a cancel still discarding WHEN the worker runs the stopped download THEN downloads nothing`() = runTest {
        // Given
        prepareScenario(interrupted = listOf(key))
        coordinator.start(key)
        runCurrent()
        coordinator.cancel(key)

        // When
        coordinator.runInterrupted(key)

        // Then
        assertEquals(listOf(key), repository.downloadRequests)
        assertEquals(emptyMap(), coordinator.progressByKey.value)
    }

    @Test
    fun `GIVEN a platform without downloads WHEN starting one THEN does nothing`() = runTest {
        // Given
        prepareScenario(isSupported = false)

        // When
        coordinator.start(key)
        runCurrent()

        // Then
        assertEquals(emptyMap(), coordinator.progressByKey.value)
        assertEquals(emptyList(), repository.downloadRequests)
    }

    @Test
    fun `GIVEN an episode WHEN starting its download THEN asks the keeper to keep it running`() = runTest {
        // Given
        prepareScenario()

        // When
        coordinator.start(key)

        // Then
        assertEquals(listOf(key), keeper.kept.map { (keptKey, _) -> keptKey })
    }

    @Test
    fun `GIVEN a running download WHEN starting the same episode again THEN asks the keeper only once`() = runTest {
        // Given
        prepareScenario()
        coordinator.start(key)
        runCurrent()

        // When
        coordinator.start(key)

        // Then
        assertEquals(1, keeper.kept.size)
    }

    @Test
    fun `GIVEN a platform without downloads WHEN starting one THEN asks the keeper nothing`() = runTest {
        // Given
        prepareScenario(isSupported = false)

        // When
        coordinator.start(key)

        // Then
        assertEquals(emptyList(), keeper.kept)
    }

    @Test
    fun `GIVEN a running download WHEN the background time expires THEN stops it and clears its progress`() = runTest {
        // Given
        prepareScenario()
        coordinator.start(key)
        runCurrent()
        val job = keeper.kept.single().second

        // When
        keeper.expire(key)
        runCurrent()

        // Then
        assertTrue(job.isCancelled)
        assertEquals(emptyMap(), coordinator.progressByKey.value)
    }

    @Test
    fun `GIVEN a running download WHEN the background time expires THEN keeps its bytes to resume from`() = runTest {
        // Given
        prepareScenario(interrupted = listOf(key))
        coordinator.start(key)
        runCurrent()

        // When
        keeper.expire(key)
        runCurrent()

        // Then
        assertEquals(listOf("removeOrphans"), calls)
        assertEquals(listOf(key), repository.interrupted.value)
        assertEquals(emptyList(), keeper.forgotten)
        assertEquals(emptyList(), tracked)
        assertEquals(emptyList(), events)
    }

    @Test
    fun `GIVEN a download paused by the keeper WHEN starting it again THEN downloads it again`() = runTest {
        // Given
        prepareScenario()
        coordinator.start(key)
        runCurrent()
        keeper.expire(key)
        runCurrent()

        // When
        val isStarted = coordinator.start(key)
        runCurrent()

        // Then
        assertTrue(isStarted)
        assertEquals(
            listOf(
                key,
                key,
            ),
            repository.downloadRequests,
        )
    }

    @Test
    fun `GIVEN a restarted download WHEN the time of the cancelled one expires THEN keeps the new one`() = runTest {
        // Given
        prepareScenario()
        coordinator.start(key)
        runCurrent()
        coordinator.cancel(key)
        runCurrent()
        coordinator.start(key)
        runCurrent()
        val newJob = keeper.kept.last().second

        // When
        keeper.expireAt(0)
        runCurrent()

        // Then
        assertTrue(newJob.isActive)
        assertEquals(mapOf(key to 0f), coordinator.progressByKey.value)
    }

    @Test
    fun `GIVEN a running download WHEN cancelling it THEN asks the keeper to forget it`() = runTest {
        // Given
        prepareScenario()
        coordinator.start(key)
        runCurrent()

        // When
        coordinator.cancel(key)

        // Then
        assertEquals(listOf(key), keeper.forgotten)
    }

    @Test
    fun `GIVEN a running download WHEN cancelling it THEN discards its kept bytes once it has stopped`() = runTest {
        // Given
        prepareScenario(
            download = { _, _ ->
                try {
                    awaitCancellation()
                } finally {
                    calls += "stopped"
                }
            },
            interrupted = listOf(key),
        )
        coordinator.start(key)
        runCurrent()

        // When
        coordinator.cancel(key)
        runCurrent()

        // Then
        assertEquals(
            listOf(
                "removeOrphans",
                "stopped",
                "discardInterrupted $key",
            ),
            calls,
        )
        assertEquals(emptyList(), repository.interrupted.value)
    }

    @Test
    fun `GIVEN a running download WHEN cancelling and waiting THEN returns after its bytes were discarded`() = runTest {
        // Given
        prepareScenario(interrupted = listOf(key))
        coordinator.start(key)
        runCurrent()

        // When
        coordinator.cancelAndWait(key)

        // Then
        assertTrue("discardInterrupted $key" in calls)
    }

    @Test
    fun `GIVEN a cancelled download WHEN starting it again THEN downloads only after the discard`() = runTest {
        // Given
        prepareScenario(
            download = { _, _ ->
                calls += "download"
                awaitCancellation()
            },
        )
        coordinator.start(key)
        runCurrent()
        coordinator.cancel(key)

        // When
        coordinator.start(key)
        runCurrent()

        // Then
        assertEquals(
            listOf(
                "removeOrphans",
                "download",
                "discardInterrupted $key",
                "download",
            ),
            calls,
        )
    }

    @Test
    fun `GIVEN stopped downloads WHEN resuming them THEN downloads each after the launch cleanup`() = runTest {
        // Given
        val otherKey = key.copy(episode = 4)
        prepareScenario(
            download = { downloadKey, _ ->
                calls += "download $downloadKey"
                awaitCancellation()
            },
            interrupted = listOf(
                key,
                otherKey,
            ),
        )

        // When
        coordinator.resumeInterrupted()
        runCurrent()

        // Then
        assertEquals(
            listOf(
                "removeOrphans",
                "download $key",
                "download $otherKey",
            ),
            calls,
        )
        assertEquals(
            mapOf(
                key to 0f,
                otherKey to 0f,
            ),
            coordinator.progressByKey.value,
        )
    }

    @Test
    fun `GIVEN a stopped download that succeeds WHEN resuming it THEN tracks only its completion`() = runTest {
        // Given
        prepareScenario(
            download = { downloadKey, _ -> success(downloadKey) },
            interrupted = listOf(key),
        )

        // When
        coordinator.resumeInterrupted()
        runCurrent()

        // Then
        assertEquals(listOf("episode_download_completed"), tracked.map { (name, _) -> name })
    }

    @Test
    fun `GIVEN episodes switched off WHEN resuming the stopped downloads THEN keeps them waiting`() = runTest {
        // Given
        prepareScenario(
            interrupted = listOf(key),
            isEpisodesEnabled = false,
        )

        // When
        coordinator.resumeInterrupted()
        runCurrent()

        // Then
        assertEquals(emptyList(), repository.downloadRequests)
        assertEquals(listOf(key), repository.interrupted.value)
    }

    @Test
    fun `GIVEN episodes switched off WHEN the worker runs a stopped download THEN downloads nothing`() = runTest {
        // Given
        prepareScenario(
            interrupted = listOf(key),
            isEpisodesEnabled = false,
        )

        // When
        val isStillInterrupted = coordinator.runInterrupted(key)

        // Then
        assertEquals(emptyList(), repository.downloadRequests)
        assertFalse(isStillInterrupted)
    }

    @Test
    fun `GIVEN a stopped download without a connection WHEN resuming it THEN reports nothing`() = runTest {
        // Given
        prepareScenario(
            download = { _, _ -> EpisodeDownloadResultModel.Failed(EpisodeFailureModel.NO_CONNECTION) },
            interrupted = listOf(key),
        )

        // When
        coordinator.resumeInterrupted()
        runCurrent()

        // Then
        assertEquals(listOf(key), repository.downloadRequests)
        assertEquals(emptyList(), tracked)
        assertTrue(events.isEmpty())
        assertEquals(emptyMap(), coordinator.progressByKey.value)
    }

    @Test
    fun `GIVEN a stopped download cancelled before it resumed WHEN resuming it THEN downloads nothing`() = runTest {
        // Given
        prepareScenario(fetchInterrupted = { listOf(key) })

        // When
        coordinator.resumeInterrupted()
        runCurrent()

        // Then
        assertEquals(emptyList(), repository.downloadRequests)
        assertEquals(emptyMap(), coordinator.progressByKey.value)
        assertEquals(emptyList(), tracked)
    }

    @Test
    fun `GIVEN the stopped downloads cannot be read WHEN resuming them THEN downloads nothing`() = runTest {
        // Given
        prepareScenario(fetchInterrupted = { error("disk") })

        // When
        coordinator.resumeInterrupted()
        runCurrent()

        // Then
        assertEquals(emptyList(), repository.downloadRequests)
    }

    @Test
    fun `GIVEN a platform without downloads WHEN resuming the stopped ones THEN downloads nothing`() = runTest {
        // Given
        prepareScenario(
            isSupported = false,
            interrupted = listOf(key),
        )

        // When
        coordinator.resumeInterrupted()
        runCurrent()

        // Then
        assertEquals(emptyList(), repository.downloadRequests)
    }

    @Test
    fun `GIVEN a stopped download WHEN running it THEN downloads it and returns once it finished`() = runTest {
        // Given
        val gate = CompletableDeferred<Unit>()
        prepareScenario(
            download = { downloadKey, _ ->
                gate.await()
                success(downloadKey)
            },
            interrupted = listOf(key),
        )
        val running = backgroundScope.launch { coordinator.runInterrupted(key) }
        runCurrent()
        val isActiveWhileDownloading = running.isActive

        // When
        gate.complete(Unit)
        runCurrent()

        // Then
        assertTrue(isActiveWhileDownloading)
        assertEquals(listOf(key), repository.downloadRequests)
        assertTrue(running.isCompleted)
    }

    @Test
    fun `GIVEN no stopped download and none running WHEN running it THEN returns without downloading`() = runTest {
        // Given
        prepareScenario()

        // When
        val isStillInterrupted = coordinator.runInterrupted(key)

        // Then
        assertEquals(emptyList(), repository.downloadRequests)
        assertEquals(emptyMap(), coordinator.progressByKey.value)
        assertFalse(isStillInterrupted)
    }

    @Test
    fun `GIVEN a stopped download that loses the connection again WHEN running it THEN tells it is still stopped`() =
        runTest {
            // Given
            prepareScenario(
                download = { _, _ -> EpisodeDownloadResultModel.Failed(EpisodeFailureModel.NO_CONNECTION) },
                interrupted = listOf(key),
            )

            // When
            val isStillInterrupted = coordinator.runInterrupted(key)

            // Then
            assertEquals(listOf(key), repository.downloadRequests)
            assertTrue(isStillInterrupted)
        }

    @Test
    fun `GIVEN a download under way WHEN running the stopped one THEN waits for it without downloading twice`() =
        runTest {
            // Given
            val gate = CompletableDeferred<Unit>()
            prepareScenario(
                download = { downloadKey, _ ->
                    gate.await()
                    success(downloadKey)
                },
                interrupted = listOf(key),
            )
            coordinator.start(key)
            runCurrent()
            val running = backgroundScope.launch { coordinator.runInterrupted(key) }
            runCurrent()
            val isActiveWhileDownloading = running.isActive

            // When
            gate.complete(Unit)
            runCurrent()

            // Then
            assertTrue(isActiveWhileDownloading)
            assertEquals(listOf(key), repository.downloadRequests)
            assertTrue(running.isCompleted)
        }

    @Test
    fun `GIVEN a download started again while running it WHEN the first ends THEN waits for the new one too`() =
        runTest {
            // Given
            val secondGate = CompletableDeferred<Unit>()
            var downloads = 0
            prepareScenario(
                download = { downloadKey, _ ->
                    downloads++
                    if (downloads == 1) awaitCancellation()
                    secondGate.await()
                    success(downloadKey)
                },
            )
            coordinator.start(key)
            runCurrent()
            val running = backgroundScope.launch { coordinator.runInterrupted(key) }
            runCurrent()
            coordinator.cancel(key)
            coordinator.start(key)
            runCurrent()
            val isActiveAfterFirstEnded = running.isActive

            // When
            secondGate.complete(Unit)
            runCurrent()

            // Then
            assertTrue(isActiveAfterFirstEnded)
            assertTrue(running.isCompleted)
        }

    @Test
    fun `GIVEN a platform without downloads WHEN running a stopped one THEN downloads nothing`() = runTest {
        // Given
        prepareScenario(
            isSupported = false,
            interrupted = listOf(key),
        )

        // When
        coordinator.runInterrupted(key)

        // Then
        assertEquals(emptyList(), repository.downloadRequests)
    }

    private fun success(downloadKey: EpisodeDownloadKeyModel): EpisodeDownloadResultModel =
        EpisodeDownloadResultModel.Success(
            EpisodeDownloadModel(
                key = downloadKey,
                version = 1,
                sizeBytes = FIVE_AND_A_HALF_MEGABYTES,
                downloadedAtEpochMillis = 1_000L,
            ),
        )

    private fun TestScope.prepareScenario(
        isSupported: Boolean = true,
        download: suspend (EpisodeDownloadKeyModel, (Float) -> Unit) -> EpisodeDownloadResultModel = { _, _ ->
            awaitCancellation()
        },
        interrupted: List<EpisodeDownloadKeyModel> = emptyList(),
        fetchInterrupted: (suspend () -> List<EpisodeDownloadKeyModel>)? = null,
        isEpisodesEnabled: Boolean = true,
    ) {
        calls = mutableListOf()
        repository = FakeEpisodeDownloadRepository(
            isSupported = isSupported,
            calls = calls,
        )
        repository.downloadBehavior = download
        repository.interrupted.value = interrupted
        val fake = repository
        keeper = FakeEpisodeDownloadKeeper()
        tracked = mutableListOf()
        val trackedEvents = tracked
        coordinator = EpisodeDownloadCoordinatorImpl(
            applicationScope = ApplicationScope(backgroundScope),
            repository = if (fetchInterrupted == null) {
                fake
            } else {
                object : EpisodeDownloadRepository by fake {
                    override suspend fun fetchInterrupted(): List<EpisodeDownloadKeyModel> = fetchInterrupted()
                }
            },
            keeper = keeper,
            observeIsEpisodesEnabled = { flowOf(isEpisodesEnabled) },
            trackEvent = { name, params -> trackedEvents += name to params },
        )
        events = mutableListOf()
        val collected = events
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { coordinator.events.collect(collected::add) }
    }

    private companion object {
        const val FIVE_AND_A_HALF_MEGABYTES = 5L * 1024 * 1024 + 512 * 1024
    }
}

private class FakeEpisodeDownloadKeeper : EpisodeDownloadKeeper {
    val kept = mutableListOf<Pair<EpisodeDownloadKeyModel, Job>>()
    val forgotten = mutableListOf<EpisodeDownloadKeyModel>()
    private val expirations = mutableListOf<() -> Unit>()

    override fun keep(
        key: EpisodeDownloadKeyModel,
        download: Job,
        onExpired: () -> Unit,
    ) {
        kept += key to download
        expirations += onExpired
    }

    override fun forget(key: EpisodeDownloadKeyModel) {
        forgotten += key
    }

    fun expire(key: EpisodeDownloadKeyModel) {
        expireAt(kept.indexOfLast { (keptKey, _) -> keptKey == key })
    }

    fun expireAt(index: Int) {
        expirations[index]()
    }
}
