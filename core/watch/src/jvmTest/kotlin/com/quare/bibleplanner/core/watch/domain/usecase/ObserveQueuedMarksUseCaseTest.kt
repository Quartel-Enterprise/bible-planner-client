package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.plan.testing.InMemoryBibleDatabase
import com.quare.bibleplanner.core.provider.room.entity.DayEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveQueuedMarksUseCaseTest {
    private val testDispatcher = StandardTestDispatcher()

    private lateinit var database: InMemoryBibleDatabase
    private lateinit var isOnline: MutableStateFlow<Boolean>
    private lateinit var queuedMarks: List<Int?>

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun `GIVEN pending marks WHEN the watch is online THEN there is no count`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            isOnline = true,
            pendingDays = 3,
        )

        // When
        runCurrent()

        // Then
        assertEquals(listOf<Int?>(null), queuedMarks)
    }

    @Test
    fun `GIVEN pending and sent marks WHEN the watch is offline THEN counts only the pending days`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                isOnline = false,
                pendingDays = 2,
            )

            // When
            runCurrent()

            // Then
            assertEquals(listOf<Int?>(2), queuedMarks)
        }

    @Test
    fun `GIVEN no pending mark WHEN the watch is offline THEN counts zero`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            isOnline = false,
            pendingDays = 0,
        )

        // When
        runCurrent()

        // Then
        assertEquals(listOf<Int?>(0), queuedMarks)
    }

    @Test
    fun `GIVEN an offline watch WHEN another day is marked THEN the count grows`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            isOnline = false,
            pendingDays = 1,
        )
        runCurrent()

        // When
        insertDay(
            dayNumber = 2,
            isPending = true,
        )
        runCurrent()

        // Then
        assertEquals(listOf<Int?>(1, 2), queuedMarks)
    }

    @Test
    fun `GIVEN pending marks WHEN the network drops and returns THEN the count appears and goes away`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                isOnline = true,
                pendingDays = 2,
            )
            runCurrent()

            // When
            isOnline.value = false
            runCurrent()
            isOnline.value = true
            runCurrent()

            // Then
            assertEquals(listOf(null, 2, null), queuedMarks)
        }

    private suspend fun insertDay(
        dayNumber: Int,
        isPending: Boolean,
    ) {
        database.database.dayDao().insertDay(
            DayEntity(
                id = 0,
                weekNumber = 1,
                dayNumber = dayNumber,
                readingPlanType = ReadingPlanType.CHRONOLOGICAL.name,
                isRead = true,
                readTimestamp = 1_000L,
                notes = null,
                metaUpdatedAt = 1_000L,
                isMetaPendingSync = isPending,
            ),
        )
    }

    private suspend fun TestScope.prepareScenario(
        isOnline: Boolean,
        pendingDays: Int,
    ) {
        database = InMemoryBibleDatabase(testDispatcher)
        (1..pendingDays).forEach { dayNumber ->
            insertDay(
                dayNumber = dayNumber,
                isPending = true,
            )
        }
        insertDay(
            dayNumber = 7,
            isPending = false,
        )
        this@ObserveQueuedMarksUseCaseTest.isOnline = MutableStateFlow(isOnline)
        val observeQueuedMarks = ObserveQueuedMarksUseCase(
            dayDao = database.database.dayDao(),
            networkConnectivityObserver = { this@ObserveQueuedMarksUseCaseTest.isOnline },
        )
        queuedMarks = mutableListOf<Int?>().also { collected ->
            backgroundScope.launch { observeQueuedMarks().collect(collected::add) }
        }
    }
}
