package com.quare.bibleplanner.core.episodes.domain.coordinator

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadEventModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadResultModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeDownloadRepository
import com.quare.bibleplanner.core.episodes.fake.FakeEpisodeDownloadKeeper
import com.quare.bibleplanner.core.episodes.fake.FakeEpisodeDownloadNotifier
import com.quare.bibleplanner.core.episodes.fake.FakeEpisodeDownloadRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

// What the coordinator shows of its downloads outside the app; the rest of it is in EpisodeDownloadCoordinatorImplTest.
@OptIn(ExperimentalCoroutinesApi::class)
internal class EpisodeDownloadCoordinatorNotifierTest {
    private val stopTimeout = 300.milliseconds
    private val key = EpisodeDownloadKeyModel(
        bookId = BookId.GEN,
        episode = 3,
        language = Language.PORTUGUESE_BRAZIL,
    )
    private val otherKey = key.copy(episode = 4)
    private lateinit var coordinator: EpisodeDownloadCoordinatorImpl
    private lateinit var keeper: FakeEpisodeDownloadKeeper
    private lateinit var notifier: FakeEpisodeDownloadNotifier
    private lateinit var tracked: MutableList<String>
    private lateinit var events: MutableList<EpisodeDownloadEventModel>

    // What the repository did and what was shown, in one order.
    private lateinit var log: MutableList<String>

    @Test
    fun `GIVEN files left by an earlier launch WHEN a download starts THEN shows it after the cleanup`() = runTest {
        // Given
        prepareScenario()

        // When
        coordinator.start(key)
        runCurrent()

        // Then
        assertEquals(
            listOf(
                "removeOrphans",
                "started GEN 3",
            ),
            log,
        )
    }

    @Test
    fun `GIVEN a cancelled download still cleaning up WHEN starting it again THEN shows it only after the cleanup`() =
        runTest {
            // Given
            val stopGate = CompletableDeferred<Unit>()
            prepareScenario(
                download = { _, _ -> stopAfter(stopGate) },
                interrupted = listOf(key),
            )
            coordinator.start(key)
            runCurrent()
            coordinator.cancel(key)
            coordinator.start(key)
            runCurrent()
            val shownBeforeCleanup = log.toList()

            // When
            stopGate.complete(Unit)
            runCurrent()

            // Then
            assertEquals(
                listOf(
                    "removeOrphans",
                    "started GEN 3",
                    "dismissed GEN 3",
                ),
                shownBeforeCleanup,
            )
            assertEquals(
                listOf(
                    "removeOrphans",
                    "started GEN 3",
                    "dismissed GEN 3",
                    "stopped",
                    "discardInterrupted $key",
                    "started GEN 3",
                ),
                log,
            )
        }

    @Test
    fun `GIVEN a running download WHEN it reports the same percents again THEN shows each whole percent once`() =
        runTest {
            // Given
            prepareScenario(
                download = { _, onProgress ->
                    listOf(0.101f, 0.102f, 0.104f, 0.11f, 0.25f, 0.25f).forEach(onProgress)
                    awaitCancellation()
                },
            )

            // When
            coordinator.start(key)
            runCurrent()

            // Then
            assertEquals(
                listOf(
                    "removeOrphans",
                    "started GEN 3",
                    "progress GEN 3 0.1",
                    "progress GEN 3 0.11",
                    "progress GEN 3 0.25",
                ),
                log,
            )
        }

    @Test
    fun `GIVEN a download that succeeds WHEN it finishes THEN shows it complete`() = runTest {
        // Given
        prepareScenario(download = { downloadKey, _ -> success(downloadKey) })

        // When
        coordinator.start(key)
        runCurrent()

        // Then
        assertEquals(
            listOf(
                "removeOrphans",
                "started GEN 3",
                "complete GEN 3",
            ),
            log,
        )
    }

    @Test
    fun `GIVEN a server refusal WHEN the download finishes THEN shows it failed`() = runTest {
        // Given
        prepareScenario(download = { _, _ -> EpisodeDownloadResultModel.Failed(EpisodeFailureModel.SERVER_TROUBLE) })

        // When
        coordinator.start(key)
        runCurrent()

        // Then
        assertEquals(
            listOf(
                "removeOrphans",
                "started GEN 3",
                "failed GEN 3",
            ),
            log,
        )
    }

    @Test
    fun `GIVEN no room on the device WHEN the download finishes THEN shows it failed`() = runTest {
        // Given
        prepareScenario(download = { _, _ -> EpisodeDownloadResultModel.NoStorage })

        // When
        coordinator.start(key)
        runCurrent()

        // Then
        assertEquals(
            listOf(
                "removeOrphans",
                "started GEN 3",
                "failed GEN 3",
            ),
            log,
        )
    }

    @Test
    fun `GIVEN a started download WHEN the connection is lost THEN shows it paused and still reports it`() = runTest {
        // Given
        prepareScenario(download = { _, _ -> EpisodeDownloadResultModel.Failed(EpisodeFailureModel.NO_CONNECTION) })

        // When
        coordinator.start(key)
        runCurrent()

        // Then
        assertEquals(
            listOf(
                "removeOrphans",
                "started GEN 3",
                "paused GEN 3",
            ),
            log,
        )
        assertEquals(listOf("episode_download_failed"), tracked)
        assertEquals(
            listOf<EpisodeDownloadEventModel>(
                EpisodeDownloadEventModel.Failed(
                    key = key,
                    isNoStorage = false,
                ),
            ),
            events,
        )
    }

    @Test
    fun `GIVEN a resumed download WHEN the connection is lost THEN shows it paused and reports nothing`() = runTest {
        // Given
        prepareScenario(
            download = { _, _ -> EpisodeDownloadResultModel.Failed(EpisodeFailureModel.NO_CONNECTION) },
            interrupted = listOf(key),
        )

        // When
        coordinator.resumeInterrupted()
        runCurrent()

        // Then
        assertEquals(
            listOf(
                "removeOrphans",
                "keepOnly",
                "started GEN 3",
                "paused GEN 3",
            ),
            log,
        )
        assertEquals(emptyList(), tracked)
        assertEquals(emptyList(), events)
    }

    @Test
    fun `GIVEN a resumed download WHEN the server refuses it THEN shows it failed and reports it`() = runTest {
        // Given
        prepareScenario(
            download = { _, _ -> EpisodeDownloadResultModel.Failed(EpisodeFailureModel.SERVER_TROUBLE) },
            interrupted = listOf(key),
        )

        // When
        coordinator.resumeInterrupted()
        runCurrent()

        // Then
        assertEquals(
            listOf(
                "removeOrphans",
                "keepOnly",
                "started GEN 3",
                "failed GEN 3",
            ),
            log,
        )
        assertEquals(listOf("episode_download_failed"), tracked)
    }

    @Test
    fun `GIVEN a running download WHEN the background time expires THEN shows it paused once it stopped`() = runTest {
        // Given
        val stopGate = CompletableDeferred<Unit>()
        prepareScenario(
            download = { _, _ -> stopAfter(stopGate) },
            interrupted = listOf(key),
        )
        coordinator.start(key)
        runCurrent()

        // When
        backgroundScope.launch { keeper.expire(key) }
        runCurrent()
        stopGate.complete(Unit)
        runCurrent()

        // Then
        assertEquals(
            listOf(
                "removeOrphans",
                "started GEN 3",
                "stopped",
                "paused GEN 3",
            ),
            log,
        )
    }

    @Test
    fun `GIVEN a download that does not stop WHEN the background time expires THEN shows it paused after 300 ms`() =
        runTest {
            // Given
            val stopGate = CompletableDeferred<Unit>()
            prepareScenario(
                download = { _, _ -> stopAfter(stopGate) },
                interrupted = listOf(key),
            )
            coordinator.start(key)
            runCurrent()

            // When
            backgroundScope.launch { keeper.expire(key) }
            advanceTimeBy(stopTimeout)
            val shownBeforeTimeout = log.toList()
            runCurrent()

            // Then
            assertEquals(
                listOf(
                    "removeOrphans",
                    "started GEN 3",
                ),
                shownBeforeTimeout,
            )
            assertEquals(
                listOf(
                    "removeOrphans",
                    "started GEN 3",
                    "paused GEN 3",
                ),
                log,
            )
        }

    @Test
    fun `GIVEN a download started again while it stops WHEN the stopped one ends THEN does not show it paused`() =
        runTest {
            // Given
            val stopGate = CompletableDeferred<Unit>()
            var downloads = 0
            prepareScenario(
                download = { _, _ ->
                    downloads++
                    if (downloads == 1) stopAfter(stopGate)
                    awaitCancellation()
                },
            )
            coordinator.start(key)
            runCurrent()
            backgroundScope.launch { keeper.expire(key) }
            runCurrent()
            coordinator.start(key)
            runCurrent()

            // When
            stopGate.complete(Unit)
            runCurrent()

            // Then
            assertEquals(
                listOf(
                    "removeOrphans",
                    "started GEN 3",
                    "stopped",
                    "started GEN 3",
                ),
                log,
            )
        }

    @Test
    fun `GIVEN a download started again while it stops WHEN the new one fails THEN it stays shown as failed`() =
        runTest {
            // Given
            val stopGate = CompletableDeferred<Unit>()
            var downloads = 0
            prepareScenario(
                download = { _, _ ->
                    downloads++
                    if (downloads == 1) stopAfter(stopGate)
                    EpisodeDownloadResultModel.Failed(EpisodeFailureModel.SERVER_TROUBLE)
                },
            )
            coordinator.start(key)
            runCurrent()
            backgroundScope.launch { keeper.expire(key) }
            runCurrent()
            coordinator.start(key)
            runCurrent()

            // When
            stopGate.complete(Unit)
            runCurrent()

            // Then
            assertEquals(
                listOf(
                    "removeOrphans",
                    "started GEN 3",
                    "stopped",
                    "started GEN 3",
                    "failed GEN 3",
                ),
                log,
            )
        }

    @Test
    fun `GIVEN a download stopping for lack of time WHEN cancelling it THEN nothing shows it after the dismissal`() =
        runTest {
            // Given
            val stopGate = CompletableDeferred<Unit>()
            prepareScenario(
                download = { _, _ -> stopAfter(stopGate) },
                interrupted = listOf(key),
            )
            coordinator.start(key)
            runCurrent()
            backgroundScope.launch { keeper.expire(key) }
            runCurrent()

            // When
            coordinator.cancel(key)
            stopGate.complete(Unit)
            runCurrent()

            // Then
            assertEquals("dismissed GEN 3", log.last { entry -> entry.endsWith("GEN 3") })
        }

    @Test
    fun `GIVEN a pause still being shown WHEN cancelling the download THEN nothing shows it afterwards`() = runTest {
        // Given
        prepareScenario()
        val isPauseShown = CompletableDeferred<Unit>()
        notifier.beforeEndShown = { isPauseShown.await() }
        coordinator.start(key)
        runCurrent()
        backgroundScope.launch { keeper.expire(key) }
        runCurrent()

        // When
        coordinator.cancel(key)
        runCurrent()
        isPauseShown.complete(Unit)
        runCurrent()

        // Then
        assertEquals(listOf("dismissed GEN 3", "discardInterrupted $key"), log.takeLast(2))
    }

    @Test
    fun `GIVEN a download that just got its last byte WHEN the background time expires THEN shows it complete`() =
        runTest {
            // Given
            prepareScenario(
                download = { downloadKey, _ ->
                    try {
                        awaitCancellation()
                    } catch (_: CancellationException) {
                        // As one that ends right when it is stopped, too late for the stop to change anything.
                        success(downloadKey)
                    }
                },
            )
            coordinator.start(key)
            runCurrent()

            // When
            backgroundScope.launch { keeper.expire(key) }
            runCurrent()

            // Then
            assertEquals("complete GEN 3", log.last())
            assertFalse(log.any { entry -> entry.startsWith("paused") })
            assertEquals(listOf("episode_download_completed"), tracked)
        }

    @Test
    fun `GIVEN a pause still being shown WHEN starting the download again THEN shows the start after the pause`() =
        runTest {
            // Given
            prepareScenario()
            val isPauseShown = CompletableDeferred<Unit>()
            notifier.beforeEndShown = { isPauseShown.await() }
            coordinator.start(key)
            runCurrent()
            backgroundScope.launch { keeper.expire(key) }
            runCurrent()

            // When
            coordinator.start(key)
            runCurrent()
            val shownMeanwhile = log.toList()
            isPauseShown.complete(Unit)
            runCurrent()

            // Then
            assertEquals(1, shownMeanwhile.count { entry -> entry.startsWith("started") })
            assertEquals(listOf("paused GEN 3", "started GEN 3"), log.takeLast(2))
        }

    @Test
    fun `GIVEN a finished download WHEN its background time expires THEN does not show it paused`() = runTest {
        // Given
        prepareScenario(download = { downloadKey, _ -> success(downloadKey) })
        coordinator.start(key)
        runCurrent()

        // When
        keeper.expire(key)
        runCurrent()

        // Then
        assertEquals(
            listOf(
                "removeOrphans",
                "started GEN 3",
                "complete GEN 3",
            ),
            log,
        )
    }

    @Test
    fun `GIVEN a running download WHEN cancelling it THEN dismisses it at once and after its bytes went`() = runTest {
        // Given
        val stopGate = CompletableDeferred<Unit>()
        prepareScenario(
            download = { _, _ -> stopAfter(stopGate) },
            interrupted = listOf(key),
        )
        stopGate.complete(Unit)
        coordinator.start(key)
        runCurrent()

        // When
        coordinator.cancel(key)
        runCurrent()

        // Then
        assertEquals(
            listOf(
                "removeOrphans",
                "started GEN 3",
                "stopped",
                "dismissed GEN 3",
                "discardInterrupted $key",
            ),
            log,
        )
    }

    @Test
    fun `GIVEN a cancelled download WHEN it still reports progress THEN nothing shows it again`() = runTest {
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
        runCurrent()

        // When
        gate.complete(Unit)
        runCurrent()

        // Then
        assertEquals(
            listOf(
                "removeOrphans",
                "started GEN 3",
                "dismissed GEN 3",
                "discardInterrupted $key",
            ),
            log,
        )
    }

    @Test
    fun `GIVEN a paused download WHEN cancelling it THEN dismisses it at once and after its bytes went`() = runTest {
        // Given
        prepareScenario(interrupted = listOf(key))
        coordinator.start(key)
        runCurrent()
        keeper.expire(key)
        runCurrent()

        // When
        coordinator.cancel(key)
        runCurrent()

        // Then
        assertEquals(
            listOf(
                "removeOrphans",
                "started GEN 3",
                "paused GEN 3",
                "dismissed GEN 3",
                "discardInterrupted $key",
            ),
            log,
        )
    }

    @Test
    fun `GIVEN a dismissal that takes a while WHEN cancelling and waiting THEN returns after the dismissal`() =
        runTest {
            // Given
            val dismissalGate = CompletableDeferred<Unit>()
            prepareScenario()
            coordinator.start(key)
            runCurrent()
            notifier.beforeEndShown = dismissalGate::await

            // When
            val waiting = backgroundScope.launch { coordinator.cancelAndWait(key) }
            runCurrent()
            val isWaitingForDismissal = waiting.isActive
            dismissalGate.complete(Unit)
            runCurrent()

            // Then
            assertTrue(isWaitingForDismissal)
            assertTrue(waiting.isCompleted)
            assertEquals("dismissed GEN 3", log.last { entry -> entry.endsWith("GEN 3") })
        }

    @Test
    fun `GIVEN an interrupted download and one under way WHEN resuming THEN keeps only both before it resumes`() =
        runTest {
            // Given
            prepareScenario(interrupted = listOf(otherKey))
            coordinator.start(key)
            runCurrent()

            // When
            coordinator.resumeInterrupted()
            runCurrent()

            // Then
            assertEquals(
                listOf(
                    setOf(
                        key,
                        otherKey,
                    ),
                ),
                notifier.kept,
            )
            assertEquals(
                listOf(
                    "removeOrphans",
                    "started GEN 3",
                    "keepOnly",
                    "started GEN 4",
                ),
                log,
            )
        }

    @Test
    fun `GIVEN no download left WHEN resuming THEN keeps nothing of what was shown`() = runTest {
        // Given
        prepareScenario()

        // When
        coordinator.resumeInterrupted()
        runCurrent()

        // Then
        assertEquals(listOf(emptySet()), notifier.kept)
    }

    @Test
    fun `GIVEN interrupted downloads that cannot be read WHEN resuming THEN takes nothing away and shows nothing`() =
        runTest {
            // Given
            prepareScenario(fetchInterrupted = { error("disk") })

            // When
            coordinator.resumeInterrupted()
            runCurrent()

            // Then
            assertEquals(listOf("removeOrphans"), log)
        }

    @Test
    fun `GIVEN a stopped download wiped before it resumed WHEN resuming THEN shows nothing of it`() = runTest {
        // Given
        prepareScenario(fetchInterrupted = { listOf(key) })

        // When
        coordinator.resumeInterrupted()
        runCurrent()

        // Then
        assertEquals(
            listOf(
                "removeOrphans",
                "keepOnly",
            ),
            log,
        )
    }

    @Test
    fun `GIVEN a resumed download waiting for a cancelled one WHEN the cancel ends THEN shows nothing of it`() =
        runTest {
            // Given
            val stopGate = CompletableDeferred<Unit>()
            prepareScenario(
                download = { _, _ -> stopAfter(stopGate) },
                interrupted = listOf(key),
            )
            coordinator.start(key)
            runCurrent()
            coordinator.cancel(key)
            coordinator.resumeInterrupted()
            runCurrent()

            // When
            stopGate.complete(Unit)
            runCurrent()

            // Then
            assertEquals(
                listOf(
                    "removeOrphans",
                    "started GEN 3",
                    "dismissed GEN 3",
                    "keepOnly",
                    "stopped",
                    "discardInterrupted $key",
                ),
                log,
            )
        }

    @Test
    fun `GIVEN an end that takes a while to show WHEN the download ends THEN clears its progress without waiting`() =
        runTest {
            // Given
            prepareScenario(download = { downloadKey, _ -> success(downloadKey) })
            notifier.beforeEndShown = { awaitCancellation() }

            // When
            coordinator.start(key)
            runCurrent()

            // Then
            assertEquals(emptyMap(), coordinator.progressByKey.value)
            assertFalse("complete GEN 3" in log)
        }

    @Test
    fun `GIVEN a platform without downloads WHEN starting one THEN shows nothing`() = runTest {
        // Given
        prepareScenario(isSupported = false)

        // When
        coordinator.start(key)
        runCurrent()

        // Then
        assertEquals(listOf("removeOrphans"), log)
    }

    @Test
    fun `GIVEN a platform without downloads WHEN resuming THEN shows nothing`() = runTest {
        // Given
        prepareScenario(
            isSupported = false,
            interrupted = listOf(key),
        )

        // When
        coordinator.resumeInterrupted()
        runCurrent()

        // Then
        assertEquals(listOf("removeOrphans"), log)
    }

    // A download that, once cancelled, stops only when the gate opens.
    private suspend fun stopAfter(gate: CompletableDeferred<Unit>): Nothing = try {
        awaitCancellation()
    } finally {
        withContext(NonCancellable) { gate.await() }
        log += "stopped"
    }

    private fun success(downloadKey: EpisodeDownloadKeyModel): EpisodeDownloadResultModel =
        EpisodeDownloadResultModel.Success(
            EpisodeDownloadModel(
                key = downloadKey,
                version = 1,
                sizeBytes = 1_000L,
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
    ) {
        log = mutableListOf()
        val fake = FakeEpisodeDownloadRepository(
            isSupported = isSupported,
            calls = log,
        )
        fake.downloadBehavior = download
        fake.interrupted.value = interrupted
        keeper = FakeEpisodeDownloadKeeper()
        notifier = FakeEpisodeDownloadNotifier(shown = log)
        tracked = mutableListOf()
        coordinator = EpisodeDownloadCoordinatorImpl(
            applicationScope = ApplicationScope(backgroundScope),
            repository = object : EpisodeDownloadRepository by fake {
                override suspend fun fetchInterrupted(): List<EpisodeDownloadKeyModel> =
                    fetchInterrupted?.invoke() ?: fake.fetchInterrupted()
            },
            keeper = keeper,
            notifier = notifier,
            trackEvent = { name, _ -> tracked += name },
        )
        events = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { coordinator.events.collect(events::add) }
    }
}
