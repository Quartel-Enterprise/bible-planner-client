package com.quare.bibleplanner.core.watch.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningAllowanceModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningDayStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningUnlockModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningUnlockSource
import com.quare.bibleplanner.core.chapterlistening.domain.repository.ChapterListeningUnlockRepository
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class WatchProStatusRepositoryImplTest {
    private var now = 1_700_000_000_000L
    private lateinit var server: FakeListeningStatusServer
    private lateinit var repository: WatchProStatusRepositoryImpl

    @Test
    fun `GIVEN an account with Pro WHEN asking for the first time THEN it is Pro`() = runTest {
        // Given
        prepareScenario(isPro = true)

        // When
        val isPro = repository.fetchIsPro()

        // Then
        assertTrue(isPro)
    }

    @Test
    fun `GIVEN a free account WHEN asking for the first time THEN it is not Pro`() = runTest {
        // Given
        prepareScenario(isPro = false)

        // When
        val isPro = repository.fetchIsPro()

        // Then
        assertFalse(isPro)
    }

    @Test
    fun `GIVEN an account never known WHEN the server cannot say THEN it is not Pro`() = runTest {
        // Given
        prepareScenario(isPro = null)

        // When
        val isPro = repository.fetchIsPro()

        // Then
        assertFalse(isPro)
    }

    @Test
    fun `GIVEN an account known as Pro days ago WHEN the server cannot say THEN it is still Pro`() = runTest {
        // Given
        prepareScenario(isPro = true)
        repository.fetchIsPro()
        advanceClock(3.days)
        server.isPro = null

        // When
        val isPro = repository.fetchIsPro()

        // Then
        assertTrue(isPro)
    }

    @Test
    fun `GIVEN an account known as Pro days ago WHEN the server says it is free THEN it is not Pro anymore`() =
        runTest {
            // Given
            prepareScenario(isPro = true)
            repository.fetchIsPro()
            advanceClock(3.days)
            server.isPro = false

            // When
            val isPro = repository.fetchIsPro()

            // Then
            assertFalse(isPro)
        }

    @Test
    fun `GIVEN an account known as Pro WHEN asking again within the hour THEN keeps it without asking the server`() =
        runTest {
            // Given
            prepareScenario(isPro = true)
            repository.fetchIsPro()
            advanceClock(59.minutes)

            // When
            val isPro = repository.fetchIsPro()

            // Then
            assertTrue(isPro)
            assertEquals(1, server.requests)
        }

    @Test
    fun `GIVEN a free account asked about just now WHEN asking again THEN does not ask the server`() = runTest {
        // Given
        prepareScenario(isPro = false)
        repository.fetchIsPro()
        advanceClock(59.seconds)

        // When
        val isPro = repository.fetchIsPro()

        // Then
        assertFalse(isPro)
        assertEquals(1, server.requests)
    }

    @Test
    fun `GIVEN someone who subscribed on the phone WHEN asking a minute later THEN it is Pro`() = runTest {
        // Given
        prepareScenario(isPro = false)
        repository.fetchIsPro()
        server.isPro = true
        advanceClock(1.minutes)

        // When
        val isPro = repository.fetchIsPro()

        // Then
        assertTrue(isPro)
    }

    @Test
    fun `GIVEN an old answer WHEN observing THEN shows it at once and then the one of the server`() = runTest {
        // Given
        prepareScenario(isPro = true)
        repository.fetchIsPro()
        advanceClock(3.days)
        server.isPro = false
        server.isAnswering.value = false

        // When
        val answers = observeAnswers()
        runCurrent()
        val answersWhileAsking = answers.toList()
        server.isAnswering.value = true
        runCurrent()

        // Then
        assertEquals(listOf(true), answersWhileAsking)
        assertEquals(listOf(true, false), answers)
    }

    @Test
    fun `GIVEN someone with Pro WHEN observing and the server cannot say THEN stays Pro`() = runTest {
        // Given
        prepareScenario(isPro = true)
        repository.fetchIsPro()
        advanceClock(3.days)
        server.isPro = null

        // When
        val answers = observeAnswers()
        runCurrent()

        // Then
        assertEquals(listOf(true), answers)
    }

    @Test
    fun `GIVEN someone with Pro WHEN the watch signs out THEN whoever observes sees it is not Pro`() = runTest {
        // Given
        prepareScenario(isPro = true)
        val answers = observeAnswers()
        runCurrent()

        // When
        server.isPro = null
        repository.clear()
        runCurrent()

        // Then
        assertFalse(answers.last())
        assertFalse(repository.fetchIsPro())
    }

    @Test
    fun `GIVEN a free account that signed out WHEN one with Pro signs in THEN asks the server right away`() = runTest {
        // Given
        prepareScenario(isPro = false)
        repository.fetchIsPro()
        repository.clear()
        server.isPro = true

        // When
        val isPro = repository.fetchIsPro()

        // Then
        assertTrue(isPro)
    }

    @Test
    fun `GIVEN an old answer WHEN loading it THEN answers with it without asking the server`() = runTest {
        // Given
        prepareScenario(isPro = true)
        repository.fetchIsPro()
        advanceClock(3.days)
        server.isPro = false

        // When
        val isPro = repository.loadIsPro()

        // Then
        assertTrue(isPro)
        assertEquals(1, server.requests)
    }

    @Test
    fun `GIVEN a store that can not be written WHEN asking THEN it is not Pro and nothing fails`() = runTest {
        // Given
        prepareScenario(
            isPro = true,
            isWriteFailing = true,
        )

        // When
        val isPro = repository.fetchIsPro()

        // Then
        assertFalse(isPro)
        assertEquals(1, server.requests)
    }

    private fun advanceClock(duration: Duration) {
        now += duration.inWholeMilliseconds
    }

    private fun TestScope.observeAnswers(): List<Boolean> = mutableListOf<Boolean>().also { answers ->
        backgroundScope.launch { repository.observeIsPro().collect(answers::add) }
    }

    // With a null isPro the server can't say, as when the watch is offline or signed out.
    private fun prepareScenario(
        isPro: Boolean?,
        isWriteFailing: Boolean = false,
    ) {
        val dataStore = FakePreferencesDataStore(emptyPreferences())
        server = FakeListeningStatusServer(isPro)
        repository = WatchProStatusRepositoryImpl(
            dataStore = if (isWriteFailing) ReadOnlyDataStore(dataStore) else dataStore,
            unlockRepository = server,
            currentTimestampProvider = { now },
        )
    }
}

private class ReadOnlyDataStore(
    delegate: DataStore<Preferences>,
) : DataStore<Preferences> by delegate {
    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
        throw IOException("No space left on device")
}

private class FakeListeningStatusServer(
    var isPro: Boolean?,
) : ChapterListeningUnlockRepository {
    val isAnswering = MutableStateFlow(true)
    var requests = 0
        private set

    override suspend fun fetchAccountStatus(): ListeningDayStatusModel? {
        requests++
        isAnswering.first { isAnswering -> isAnswering }
        return isPro?.let { isUnlimited ->
            ListeningDayStatusModel(
                isUnlimited = isUnlimited,
                rewardedRemainingToday = 0,
                freeRemainingToday = 1,
                allowance = ListeningAllowanceModel(
                    hasRewardedUnlocks = false,
                    hasFreeUnlocks = true,
                ),
                unlockedChapters = emptySet(),
            )
        }
    }

    override suspend fun loadTodayUnlocks(): List<ListeningUnlockModel> = error("unused")

    override suspend fun loadIsUnlimitedToday(): Boolean = error("unused")

    override suspend fun addUnlock(
        chapter: ChapterLocationModel,
        source: ListeningUnlockSource,
    ): Unit = error("unused")

    override suspend fun confirmUnlock(chapter: ChapterLocationModel): Unit = error("unused")

    override suspend fun removeUnlock(chapter: ChapterLocationModel): Unit = error("unused")

    override suspend fun markUnlockPlayed(chapter: ChapterLocationModel): Unit = error("unused")

    override suspend fun giveBackFreeUnlock(chapter: ChapterLocationModel): Unit = error("unused")

    override suspend fun reclaimUnlock(chapter: ChapterLocationModel): Unit = error("unused")
}
