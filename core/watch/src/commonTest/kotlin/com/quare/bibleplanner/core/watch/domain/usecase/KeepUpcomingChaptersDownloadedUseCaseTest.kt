package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.plan.testing.chaptersPassage
import com.quare.bibleplanner.core.plan.testing.planDay
import com.quare.bibleplanner.core.plan.testing.week
import com.quare.bibleplanner.core.todayreading.domain.model.SelectedPlanModel
import com.quare.bibleplanner.core.watch.domain.model.WatchAccountState
import com.quare.bibleplanner.core.watch.fake.FakeWatchAccountRepository
import com.quare.bibleplanner.core.watch.fake.FakeWatchSyncRepository
import com.quare.bibleplanner.core.watch.fake.dayLocation
import com.quare.bibleplanner.core.watch.fake.watchPlan
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A plan of three days, one chapter of Genesis each, with the first one to be read. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class KeepUpcomingChaptersDownloadedUseCaseTest {
    private lateinit var plan: MutableStateFlow<SelectedPlanModel>
    private lateinit var selectedVersionId: MutableStateFlow<String>
    private lateinit var accountRepository: FakeWatchAccountRepository
    private lateinit var watchSyncRepository: FakeWatchSyncRepository
    private lateinit var isOnline: MutableStateFlow<Boolean>
    private lateinit var isServerAnswering: MutableStateFlow<Boolean>
    private var startedDownloads = 0
    private var finishedDownloads = 0

    @Test
    fun `GIVEN a connected account online WHEN it starts THEN downloads once`() = runTest {
        // Given
        prepareScenario()

        // When
        runCurrent()

        // Then
        assertEquals(1, finishedDownloads)
    }

    @Test
    fun `GIVEN a watch without an account WHEN it starts THEN downloads nothing`() = runTest {
        // Given
        prepareScenario(accountState = WatchAccountState.NEVER_CONNECTED)

        // When
        runCurrent()

        // Then
        assertEquals(0, startedDownloads)
    }

    @Test
    fun `GIVEN a watch without an account WHEN one is connected THEN downloads`() = runTest {
        // Given
        prepareScenario(accountState = WatchAccountState.NEVER_CONNECTED)
        runCurrent()

        // When
        accountRepository.setState(WatchAccountState.CONNECTED)
        runCurrent()

        // Then
        assertEquals(1, finishedDownloads)
    }

    @Test
    fun `GIVEN an account that never synced WHEN its first sync ends THEN downloads only then`() = runTest {
        // Given
        prepareScenario(lastSyncTimestamp = null)
        runCurrent()
        val downloadsBeforeSync = startedDownloads

        // When
        watchSyncRepository.setLastSyncTimestamp(SYNC_TIMESTAMP)
        runCurrent()

        // Then
        assertEquals(0, downloadsBeforeSync)
        assertEquals(1, finishedDownloads)
    }

    @Test
    fun `GIVEN an account whose session ended WHEN the plan changes THEN downloads nothing`() = runTest {
        // Given
        prepareScenario(accountState = WatchAccountState.ENDED)
        runCurrent()

        // When
        plan.value = planAt(dayNumber = 2)
        runCurrent()

        // Then
        assertEquals(0, startedDownloads)
    }

    @Test
    fun `GIVEN an offline watch WHEN it starts THEN downloads nothing`() = runTest {
        // Given
        prepareScenario(isOnline = false)

        // When
        runCurrent()

        // Then
        assertEquals(0, startedDownloads)
    }

    @Test
    fun `GIVEN an offline watch WHEN the network returns THEN downloads`() = runTest {
        // Given
        prepareScenario(isOnline = false)
        runCurrent()

        // When
        isOnline.value = true
        runCurrent()

        // Then
        assertEquals(1, finishedDownloads)
    }

    @Test
    fun `GIVEN the upcoming chapters downloaded WHEN another day comes next THEN downloads again`() = runTest {
        // Given
        prepareScenario()
        runCurrent()

        // When
        plan.value = planAt(dayNumber = 2)
        runCurrent()

        // Then
        assertEquals(2, finishedDownloads)
    }

    @Test
    fun `GIVEN the upcoming chapters downloaded WHEN a mark leaves the same day next THEN downloads nothing more`() =
        runTest {
            // Given
            prepareScenario()
            runCurrent()

            // When
            plan.value = plan.value.copy(status = plan.value.status.copy(readDays = 1))
            runCurrent()

            // Then
            assertEquals(1, startedDownloads)
        }

    @Test
    fun `GIVEN the upcoming chapters downloaded WHEN the version changes THEN downloads again`() = runTest {
        // Given
        prepareScenario()
        runCurrent()

        // When
        selectedVersionId.value = "NVI"
        runCurrent()

        // Then
        assertEquals(2, finishedDownloads)
    }

    @Test
    fun `GIVEN a finished plan WHEN it starts THEN downloads nothing`() = runTest {
        // Given
        prepareScenario(nextDayNumber = null)

        // When
        runCurrent()

        // Then
        assertEquals(0, startedDownloads)
    }

    @Test
    fun `GIVEN a download under way WHEN the version changes THEN drops it and downloads the new one`() = runTest {
        // Given
        prepareScenario()
        isServerAnswering.value = false
        runCurrent()

        // When
        selectedVersionId.value = "NVI"
        runCurrent()
        isServerAnswering.value = true
        runCurrent()

        // Then
        assertEquals(2, startedDownloads)
        assertEquals(1, finishedDownloads)
    }

    private fun planAt(dayNumber: Int?): SelectedPlanModel = watchPlan(
        weeks = listOf(
            week(
                number = 1,
                days = (1..3).map { number ->
                    planDay(
                        number = number,
                        passages = listOf(
                            chaptersPassage(
                                bookId = BookId.GEN,
                                chapterNumbers = number..number,
                            ),
                        ),
                    )
                },
            ),
        ),
        nextDay = dayNumber?.let { number ->
            dayLocation(
                weekNumber = 1,
                dayNumber = number,
            )
        },
    )

    private fun TestScope.prepareScenario(
        nextDayNumber: Int? = 1,
        accountState: WatchAccountState = WatchAccountState.CONNECTED,
        isOnline: Boolean = true,
        lastSyncTimestamp: Long? = SYNC_TIMESTAMP,
    ) {
        plan = MutableStateFlow(planAt(nextDayNumber))
        selectedVersionId = MutableStateFlow("ACF")
        accountRepository = FakeWatchAccountRepository(accountState)
        watchSyncRepository = FakeWatchSyncRepository(lastSyncTimestamp)
        this@KeepUpcomingChaptersDownloadedUseCaseTest.isOnline = MutableStateFlow(isOnline)
        isServerAnswering = MutableStateFlow(true)
        val keepUpcomingChaptersDownloaded = KeepUpcomingChaptersDownloadedUseCase(
            observeUpcomingChapters = {
                combine(
                    plan,
                    selectedVersionId,
                    SelectedPlanModel::toUpcomingChapters,
                )
            },
            watchAccountRepository = accountRepository,
            watchSyncRepository = watchSyncRepository,
            networkConnectivityObserver = { this@KeepUpcomingChaptersDownloadedUseCaseTest.isOnline },
            downloadUpcomingChapters = { _ ->
                startedDownloads++
                isServerAnswering.first { isAnswering -> isAnswering }
                finishedDownloads++
            },
        )
        backgroundScope.launch { keepUpcomingChaptersDownloaded() }
    }

    private companion object {
        const val SYNC_TIMESTAMP = 1_000L
    }
}
