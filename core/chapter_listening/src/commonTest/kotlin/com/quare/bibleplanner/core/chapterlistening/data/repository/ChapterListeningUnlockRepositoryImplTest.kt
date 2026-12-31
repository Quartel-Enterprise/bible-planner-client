package com.quare.bibleplanner.core.chapterlistening.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.quare.bibleplanner.core.chapterlistening.data.dto.ListeningAccountStatusDto
import com.quare.bibleplanner.core.chapterlistening.data.dto.ListeningAccountStatusRequestDto
import com.quare.bibleplanner.core.chapterlistening.data.dto.ListeningAccountUnlockDto
import com.quare.bibleplanner.core.chapterlistening.data.mapper.ListeningAccountStatusMapper
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningAllowanceModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningDayStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningUnlockModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningUnlockSource
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ListeningDateProvider
import com.quare.bibleplanner.core.daystudy.domain.mapper.BookIdWireNameMapper
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.toInstant
import kotlinx.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

internal class ChapterListeningUnlockRepositoryImplTest {
    private val today = LocalDate(
        year = 2026,
        month = 10,
        day = 4,
    )
    private val tomorrow = LocalDate(
        year = 2026,
        month = 10,
        day = 5,
    )
    private val genesisOne = ChapterLocationModel(
        bookId = BookId.GEN,
        chapterNumber = 1,
    )
    private val johnThree = ChapterLocationModel(
        bookId = BookId.JHN,
        chapterNumber = 3,
    )
    private val psalmOne = ChapterLocationModel(
        bookId = BookId.PSA,
        chapterNumber = 1,
    )
    private val genesisOnAccount = ListeningAccountUnlockDto(
        book = "GENESIS",
        chapter = 1,
        source = "free",
    )
    private val johnOnAccount = ListeningAccountUnlockDto(
        book = "JOHN",
        chapter = 3,
        source = "rewarded",
    )
    private val psalmOnAccount = ListeningAccountUnlockDto(
        book = "PSALMS",
        chapter = 1,
        source = "free",
    )
    private val unknownBookOnAccount = ListeningAccountUnlockDto(
        book = "TOBIT",
        chapter = 1,
        source = "free",
    )
    private var now = today
    private var userId: String? = USER_ID
    private lateinit var repository: ChapterListeningUnlockRepositoryImpl
    private lateinit var statusRequests: MutableList<ListeningAccountStatusRequestDto>

    @Test
    fun `GIVEN chapters unlocked today WHEN reading today THEN returns them`() = runTest {
        // Given
        prepareScenario()
        now = today
        repository.addUnlock(
            chapter = genesisOne,
            source = ListeningUnlockSource.FREE,
        )
        now = today
        repository.addUnlock(
            chapter = johnThree,
            source = ListeningUnlockSource.FREE,
        )

        // When
        now = today
        val unlocked = findUnlockedChapters()

        // Then
        assertEquals(setOf(genesisOne, johnThree), unlocked)
    }

    @Test
    fun `GIVEN chapters unlocked yesterday WHEN reading today THEN returns none`() = runTest {
        // Given
        prepareScenario()
        now = today
        repository.addUnlock(
            chapter = genesisOne,
            source = ListeningUnlockSource.FREE,
        )

        // When
        now = tomorrow
        val unlocked = findUnlockedChapters()

        // Then
        assertTrue(unlocked.isEmpty())
    }

    @Test
    fun `GIVEN an unlock from another day WHEN unlocking today THEN starts the set over`() = runTest {
        // Given
        prepareScenario()
        now = today
        repository.addUnlock(
            chapter = genesisOne,
            source = ListeningUnlockSource.FREE,
        )

        // When
        now = tomorrow
        repository.addUnlock(
            chapter = johnThree,
            source = ListeningUnlockSource.FREE,
        )

        // Then
        assertEquals(setOf(johnThree), findUnlockedChapters())
    }

    @Test
    fun `GIVEN a damaged stored entry WHEN reading THEN skips it`() = runTest {
        // Given
        prepareScenario(
            storedDate = today.toString(),
            storedChapters = setOf("GEN:1", "NOPE:2", "GEN:x"),
        )

        // When
        now = today
        val unlocked = findUnlockedChapters()

        // Then
        assertEquals(setOf(genesisOne), unlocked)
    }

    @Test
    fun `GIVEN a chapter unlocked with a video WHEN reading THEN tells how and that the account does not know it`() =
        runTest {
            // Given
            prepareScenario()
            repository.addUnlock(
                chapter = genesisOne,
                source = ListeningUnlockSource.REWARDED,
            )

            // When
            val unlocks = repository.loadTodayUnlocks()

            // Then
            assertEquals(
                listOf(
                    createUnlock(
                        chapter = genesisOne,
                        source = ListeningUnlockSource.REWARDED,
                        isKnownByAccount = false,
                    ),
                ),
                unlocks,
            )
        }

    @Test
    fun `GIVEN unlocks of one account WHEN another account signs in THEN it sees none of them`() = runTest {
        // Given
        prepareScenario()
        repository.addUnlock(
            chapter = genesisOne,
            source = ListeningUnlockSource.FREE,
        )

        // When
        userId = OTHER_USER_ID
        val unlocked = findUnlockedChapters()

        // Then
        assertTrue(unlocked.isEmpty())
    }

    @Test
    fun `GIVEN unlocks of another account WHEN unlocking a chapter THEN keeps those of each account apart`() = runTest {
        // Given
        prepareScenario()
        repository.addUnlock(
            chapter = genesisOne,
            source = ListeningUnlockSource.FREE,
        )

        // When
        userId = OTHER_USER_ID
        repository.addUnlock(
            chapter = johnThree,
            source = ListeningUnlockSource.FREE,
        )

        // Then
        assertEquals(setOf(johnThree), findUnlockedChapters())
        userId = USER_ID
        assertEquals(setOf(genesisOne), findUnlockedChapters())
    }

    @Test
    fun `GIVEN a record of an older version WHEN reading THEN it is a video unlock the account does not know`() =
        runTest {
            // Given
            prepareScenario(
                storedDate = today.toString(),
                storedChapters = setOf("JHN:3"),
            )

            // When
            val unlocks = repository.loadTodayUnlocks()

            // Then
            assertEquals(
                listOf(
                    createUnlock(
                        chapter = johnThree,
                        source = ListeningUnlockSource.REWARDED,
                        isKnownByAccount = false,
                    ),
                ),
                unlocks,
            )
        }

    @Test
    fun `GIVEN a record of an older version WHEN unlocking another chapter THEN keeps both for the account`() =
        runTest {
            // Given
            prepareScenario(
                storedDate = today.toString(),
                storedChapters = setOf("JHN:3"),
            )

            // When
            repository.addUnlock(
                chapter = genesisOne,
                source = ListeningUnlockSource.REWARDED,
            )

            // Then
            assertEquals(setOf(genesisOne, johnThree), findUnlockedChapters())
            userId = OTHER_USER_ID
            assertTrue(findUnlockedChapters().isEmpty())
        }

    @Test
    fun `GIVEN a chapter already unlocked WHEN unlocking it another way THEN keeps one entry with the newest source`() =
        runTest {
            // Given
            prepareScenario()
            repository.addUnlock(
                chapter = genesisOne,
                source = ListeningUnlockSource.FREE,
            )

            // When
            repository.addUnlock(
                chapter = genesisOne,
                source = ListeningUnlockSource.REWARDED,
            )

            // Then
            val unlock = repository.loadTodayUnlocks().single()
            assertEquals(genesisOne, unlock.chapter)
            assertEquals(ListeningUnlockSource.REWARDED, unlock.source)
        }

    @Test
    fun `GIVEN two unlocks WHEN confirming one THEN only that one is known by the account`() = runTest {
        // Given
        prepareScenario()
        prepareTwoUnlocks()

        // When
        repository.confirmUnlock(genesisOne)

        // Then
        assertEquals(
            setOf(
                createUnlock(
                    chapter = genesisOne,
                    source = ListeningUnlockSource.FREE,
                    isKnownByAccount = true,
                ),
                createUnlock(
                    chapter = johnThree,
                    source = ListeningUnlockSource.REWARDED,
                    isKnownByAccount = false,
                ),
            ),
            repository.loadTodayUnlocks().toSet(),
        )
    }

    @Test
    fun `GIVEN two unlocks WHEN removing one THEN keeps the other`() = runTest {
        // Given
        prepareScenario()
        prepareTwoUnlocks()

        // When
        repository.removeUnlock(genesisOne)

        // Then
        assertEquals(setOf(johnThree), findUnlockedChapters())
    }

    @Test
    fun `GIVEN two unlocks WHEN giving the free one back THEN keeps the other`() = runTest {
        // Given
        prepareScenario()
        prepareTwoUnlocks()

        // When
        repository.giveBackFreeUnlock(genesisOne)

        // Then
        assertEquals(setOf(johnThree), findUnlockedChapters())
    }

    @Test
    fun `GIVEN an unlock the account knows WHEN giving it back THEN keeps it`() = runTest {
        // Given
        prepareScenario()
        prepareTwoUnlocks()
        repository.confirmUnlock(genesisOne)

        // When
        repository.giveBackFreeUnlock(genesisOne)

        // Then
        assertEquals(setOf(genesisOne, johnThree), findUnlockedChapters())
    }

    @Test
    fun `GIVEN a chapter unlocked with a video WHEN giving it back THEN keeps it`() = runTest {
        // Given
        prepareScenario()
        prepareTwoUnlocks()

        // When
        repository.giveBackFreeUnlock(johnThree)

        // Then
        assertEquals(setOf(genesisOne, johnThree), findUnlockedChapters())
    }

    @Test
    fun `GIVEN a chapter that played untold WHEN giving it back THEN keeps it untold`() = runTest {
        // Given
        prepareScenario()
        prepareTwoUnlocks()
        repository.markUnlockPlayed(genesisOne)

        // When
        repository.giveBackFreeUnlock(genesisOne)

        // Then
        assertEquals(
            createUnlock(
                chapter = genesisOne,
                source = ListeningUnlockSource.FREE,
                isKnownByAccount = false,
            ),
            repository.loadTodayUnlocks().find { unlock -> unlock.chapter == genesisOne },
        )
    }

    @Test
    fun `GIVEN a chapter that played WHEN taking its unlock again THEN it still cannot be given back`() = runTest {
        // Given
        prepareScenario()
        prepareTwoUnlocks()
        repository.markUnlockPlayed(genesisOne)

        // When
        repository.reclaimUnlock(genesisOne)
        repository.giveBackFreeUnlock(genesisOne)

        // Then
        assertEquals(setOf(genesisOne, johnThree), findUnlockedChapters())
    }

    @Test
    fun `GIVEN an unlock given back WHEN taking it again THEN it counts again untold`() = runTest {
        // Given
        prepareScenario()
        prepareTwoUnlocks()
        repository.giveBackFreeUnlock(genesisOne)

        // When
        repository.reclaimUnlock(genesisOne)

        // Then
        assertEquals(
            createUnlock(
                chapter = genesisOne,
                source = ListeningUnlockSource.FREE,
                isKnownByAccount = false,
            ),
            repository.loadTodayUnlocks().find { unlock -> unlock.chapter == genesisOne },
        )
    }

    @Test
    fun `GIVEN an unlock the account knows WHEN it plays THEN the account still knows it`() = runTest {
        // Given
        prepareScenario()
        prepareTwoUnlocks()
        repository.confirmUnlock(genesisOne)

        // When
        repository.markUnlockPlayed(genesisOne)

        // Then
        assertEquals(
            createUnlock(
                chapter = genesisOne,
                source = ListeningUnlockSource.FREE,
                isKnownByAccount = true,
            ),
            repository.loadTodayUnlocks().find { unlock -> unlock.chapter == genesisOne },
        )
    }

    @Test
    fun `GIVEN an unlimited account WHEN giving an unlock back THEN it stays unlimited`() = runTest {
        // Given
        prepareScenario(fetchStatus = { createStatus(emptyList()).copy(isUnlimited = true) })
        repository.fetchAccountStatus()

        // When
        repository.giveBackFreeUnlock(genesisOne)

        // Then
        assertTrue(repository.loadIsUnlimitedToday())
    }

    @Test
    fun `GIVEN a device in Sao Paulo WHEN asking the server THEN sends its offset and returns the day`() = runTest {
        // Given
        prepareScenario(fetchStatus = { createStatus(listOf(genesisOnAccount)) })

        // When
        val status = repository.fetchAccountStatus()

        // Then
        assertEquals(listOf(ListeningAccountStatusRequestDto(utcOffsetMinutes = -180)), statusRequests)
        assertEquals(
            ListeningDayStatusModel(
                isUnlimited = false,
                rewardedRemainingToday = 2,
                freeRemainingToday = 0,
                allowance = ListeningAllowanceModel(
                    hasRewardedUnlocks = true,
                    hasFreeUnlocks = true,
                ),
                unlockedChapters = setOf(genesisOne),
            ),
            status,
        )
    }

    @Test
    fun `GIVEN unlocks made on another device WHEN asking the server THEN stores them as known by the account`() =
        runTest {
            // Given
            prepareScenario(
                fetchStatus = { createStatus(listOf(genesisOnAccount, johnOnAccount)) },
            )

            // When
            repository.fetchAccountStatus()

            // Then
            assertEquals(
                setOf(
                    createUnlock(
                        chapter = genesisOne,
                        source = ListeningUnlockSource.FREE,
                        isKnownByAccount = true,
                    ),
                    createUnlock(
                        chapter = johnThree,
                        source = ListeningUnlockSource.REWARDED,
                        isKnownByAccount = true,
                    ),
                ),
                repository.loadTodayUnlocks().toSet(),
            )
        }

    @Test
    fun `GIVEN an unlock confirmed while the server answers WHEN asking THEN keeps it beside the others`() = runTest {
        // Given
        prepareScenario(
            fetchStatus = {
                repository.confirmUnlock(genesisOne)
                createStatus(listOf(psalmOnAccount))
            },
        )
        prepareTwoUnlocks()

        // When
        repository.fetchAccountStatus()

        // Then
        assertEquals(
            setOf(
                createUnlock(
                    chapter = psalmOne,
                    source = ListeningUnlockSource.FREE,
                    isKnownByAccount = true,
                ),
                createUnlock(
                    chapter = genesisOne,
                    source = ListeningUnlockSource.FREE,
                    isKnownByAccount = true,
                ),
                createUnlock(
                    chapter = johnThree,
                    source = ListeningUnlockSource.REWARDED,
                    isKnownByAccount = false,
                ),
            ),
            repository.loadTodayUnlocks().toSet(),
        )
    }

    @Test
    fun `GIVEN an unlimited account WHEN asking the server THEN remembers it for that account and day`() = runTest {
        // Given
        prepareScenario(fetchStatus = { createStatus(emptyList()).copy(isUnlimited = true) })

        // When
        repository.fetchAccountStatus()

        // Then
        assertTrue(repository.loadIsUnlimitedToday())
        userId = OTHER_USER_ID
        assertFalse(repository.loadIsUnlimitedToday())
        userId = USER_ID
        now = tomorrow
        assertFalse(repository.loadIsUnlimitedToday())
    }

    @Test
    fun `GIVEN an account remembered as unlimited WHEN the server refuses a chapter THEN it no longer is`() = runTest {
        // Given
        prepareScenario(fetchStatus = { createStatus(emptyList()).copy(isUnlimited = true) })
        repository.fetchAccountStatus()

        // When
        repository.removeUnlock(genesisOne)

        // Then
        assertFalse(repository.loadIsUnlimitedToday())
    }

    @Test
    fun `GIVEN an untold unlock the account already has WHEN asking the server THEN keeps one entry marked known`() =
        runTest {
            // Given
            prepareScenario(fetchStatus = { createStatus(listOf(genesisOnAccount)) })
            repository.addUnlock(
                chapter = genesisOne,
                source = ListeningUnlockSource.FREE,
            )

            // When
            repository.fetchAccountStatus()

            // Then
            assertEquals(
                listOf(
                    createUnlock(
                        chapter = genesisOne,
                        source = ListeningUnlockSource.FREE,
                        isKnownByAccount = true,
                    ),
                ),
                repository.loadTodayUnlocks(),
            )
        }

    @Test
    fun `GIVEN a book this version does not know WHEN asking the server THEN stores only the others`() = runTest {
        // Given
        prepareScenario(
            fetchStatus = { createStatus(listOf(unknownBookOnAccount, johnOnAccount)) },
        )

        // When
        val status = repository.fetchAccountStatus()

        // Then
        assertEquals(setOf(johnThree), status?.unlockedChapters)
        assertEquals(setOf(johnThree), findUnlockedChapters())
    }

    @Test
    fun `GIVEN no connection WHEN asking the server THEN has no answer and leaves the record alone`() = runTest {
        // Given
        prepareScenario(fetchStatus = { throw IOException("offline") })
        prepareTwoUnlocks()
        repository.confirmUnlock(genesisOne)
        val unlocksBefore = repository.loadTodayUnlocks()

        // When
        val status = repository.fetchAccountStatus()

        // Then
        assertNull(status)
        assertEquals(unlocksBefore, repository.loadTodayUnlocks())
    }

    @Test
    fun `GIVEN a device that cannot save WHEN asking the server THEN still returns the answer`() = runTest {
        // Given
        prepareScenario(
            fetchStatus = { createStatus(listOf(genesisOnAccount)) },
            isWriteFailing = true,
        )

        // When
        val status = repository.fetchAccountStatus()

        // Then
        assertEquals(setOf(genesisOne), status?.unlockedChapters)
    }

    @Test
    fun `GIVEN the caller was cancelled WHEN asking the server THEN lets the cancellation through`() = runTest {
        // Given
        prepareScenario(fetchStatus = { throw CancellationException("cancelled") })

        // When
        val result = runCatching { repository.fetchAccountStatus() }

        // Then
        assertIs<CancellationException>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN a server that never answers WHEN asking for the day THEN gives up after five seconds`() = runTest {
        // Given
        prepareScenario(fetchStatus = { awaitCancellation() })

        // When
        val status = repository.fetchAccountStatus()

        // Then
        assertNull(status)
        assertEquals(5_000L, testScheduler.currentTime)
    }

    @Test
    fun `GIVEN a switch of account while the server answers WHEN asking THEN ignores the day of the other one`() =
        runTest {
            // Given
            prepareScenario(
                fetchStatus = {
                    userId = OTHER_USER_ID
                    createStatus(listOf(genesisOnAccount))
                },
            )

            // When
            val status = repository.fetchAccountStatus()

            // Then
            assertNull(status)
            assertEquals(emptySet(), findUnlockedChapters())
        }

    @Test
    fun `GIVEN midnight passing while the server answers WHEN asking THEN ignores the unlocks of yesterday`() =
        runTest {
            // Given
            prepareScenario(
                fetchStatus = {
                    now = tomorrow
                    createStatus(listOf(genesisOnAccount))
                },
            )

            // When
            val status = repository.fetchAccountStatus()

            // Then
            assertNull(status)
            assertEquals(emptySet(), findUnlockedChapters())
        }

    @Test
    fun `GIVEN no one signed in WHEN unlocking THEN leaves nothing for the next account`() = runTest {
        // Given
        prepareScenario()
        userId = null

        // When
        repository.addUnlock(
            chapter = genesisOne,
            source = ListeningUnlockSource.FREE,
        )

        // Then
        userId = OTHER_USER_ID
        assertEquals(emptySet(), findUnlockedChapters())
    }

    private suspend fun findUnlockedChapters(): Set<ChapterLocationModel> =
        repository.loadTodayUnlocks().map { unlock -> unlock.chapter }.toSet()

    private suspend fun prepareTwoUnlocks() {
        repository.addUnlock(
            chapter = genesisOne,
            source = ListeningUnlockSource.FREE,
        )
        repository.addUnlock(
            chapter = johnThree,
            source = ListeningUnlockSource.REWARDED,
        )
    }

    @Test
    fun `GIVEN a question on its way WHEN another one is asked THEN both take the same answer`() = runTest {
        // Given
        val isAnswering = MutableStateFlow(false)
        prepareScenario(
            fetchStatus = {
                isAnswering.first { it }
                createStatus(listOf(genesisOnAccount))
            },
        )

        // When
        val first = async { repository.fetchAccountStatus() }
        val second = async { repository.fetchAccountStatus() }
        runCurrent()
        isAnswering.value = true

        // Then
        assertEquals(setOf(genesisOne), first.await()?.unlockedChapters)
        assertEquals(first.await(), second.await())
        assertEquals(1, statusRequests.size)
    }

    @Test
    fun `GIVEN a server that does not answer WHEN two questions wait THEN both give up together`() = runTest {
        // Given
        prepareScenario(fetchStatus = { awaitCancellation() })

        // When
        val first = async { repository.fetchAccountStatus() }
        val second = async { repository.fetchAccountStatus() }
        advanceTimeBy(5.seconds)
        runCurrent()

        // Then
        assertTrue(second.isCompleted)
        assertNull(first.await())
        assertNull(second.await())
        assertEquals(1, statusRequests.size)
    }

    @Test
    fun `GIVEN an answer already given WHEN asking again THEN asks the server again`() = runTest {
        // Given
        prepareScenario(fetchStatus = { createStatus(emptyList()) })
        repository.fetchAccountStatus()

        // When
        repository.fetchAccountStatus()

        // Then
        assertEquals(2, statusRequests.size)
    }

    @Test
    fun `GIVEN a question on its way WHEN another account asks THEN it gets an answer of its own`() = runTest {
        // Given
        val isAnswering = MutableStateFlow(false)
        prepareScenario(
            fetchStatus = {
                isAnswering.first { it }
                createStatus(listOf(genesisOnAccount))
            },
        )
        val first = async { repository.fetchAccountStatus() }
        runCurrent()
        userId = OTHER_USER_ID

        // When
        val second = async { repository.fetchAccountStatus() }
        runCurrent()
        isAnswering.value = true

        // Then
        assertNull(first.await())
        assertEquals(setOf(genesisOne), second.await()?.unlockedChapters)
        assertEquals(2, statusRequests.size)
    }

    @Test
    fun `GIVEN two questions WHEN the one being answered is given up THEN the other asks the server`() = runTest {
        // Given
        val isAnswering = MutableStateFlow(false)
        prepareScenario(
            fetchStatus = {
                isAnswering.first { it }
                createStatus(listOf(genesisOnAccount))
            },
        )
        val first = async { repository.fetchAccountStatus() }
        val second = async { repository.fetchAccountStatus() }
        runCurrent()

        // When
        first.cancel()
        isAnswering.value = true

        // Then
        assertEquals(setOf(genesisOne), second.await()?.unlockedChapters)
        assertEquals(2, statusRequests.size)
    }

    private fun createUnlock(
        chapter: ChapterLocationModel,
        source: ListeningUnlockSource,
        isKnownByAccount: Boolean,
    ): ListeningUnlockModel = ListeningUnlockModel(
        chapter = chapter,
        source = source,
        isKnownByAccount = isKnownByAccount,
    )

    private fun createStatus(unlocks: List<ListeningAccountUnlockDto>): ListeningAccountStatusDto =
        ListeningAccountStatusDto(
            isUnlimited = false,
            freeDailyLimit = 1,
            freeRemainingToday = 0,
            rewardedDailyLimit = 3,
            rewardedRemainingToday = 2,
            unlockedChapters = unlocks,
        )

    private fun prepareScenario(
        storedDate: String? = null,
        storedChapters: Set<String> = emptySet(),
        fetchStatus: suspend () -> ListeningAccountStatusDto = { error("unused") },
        isWriteFailing: Boolean = false,
    ) {
        val preferences = if (storedDate == null) {
            emptyPreferences()
        } else {
            mutablePreferencesOf(
                stringPreferencesKey("listening_unlock_date") to storedDate,
                stringSetPreferencesKey("listening_unlocked_chapters") to storedChapters,
            )
        }
        val dataStore = FakePreferencesDataStore(preferences)
        now = today
        userId = USER_ID
        statusRequests = mutableListOf()
        repository = ChapterListeningUnlockRepositoryImpl(
            dataStore = if (isWriteFailing) ReadOnlyDataStore(dataStore) else dataStore,
            remoteDataSource = { request ->
                statusRequests += request
                fetchStatus()
            },
            accountStatusMapper = ListeningAccountStatusMapper(BookIdWireNameMapper()),
            // 9:00 in Sao Paulo, which is noon in UTC.
            dateProvider = ListeningDateProvider(
                currentTimestampProvider = {
                    LocalDateTime(now, LocalTime(12, 0)).toInstant(UtcOffset.ZERO).toEpochMilliseconds()
                },
                localDateTimeProvider = { LocalDateTime(now, LocalTime(9, 0)) },
            ),
            getAuthenticatedUserId = { userId },
        )
    }

    private companion object {
        const val USER_ID = "user-1"
        const val OTHER_USER_ID = "user-2"
    }
}

private class ReadOnlyDataStore(
    delegate: DataStore<Preferences>,
) : DataStore<Preferences> by delegate {
    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences =
        throw IOException("No space left on device")
}
