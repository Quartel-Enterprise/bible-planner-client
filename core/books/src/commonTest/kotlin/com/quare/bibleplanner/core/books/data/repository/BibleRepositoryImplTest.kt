package com.quare.bibleplanner.core.books.data.repository

import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.quare.bibleplanner.core.books.data.mapper.BibleMapper
import com.quare.bibleplanner.core.books.domain.model.BibleModel
import com.quare.bibleplanner.core.books.domain.model.VersionModel
import com.quare.bibleplanner.core.books.domain.repository.BibleVersionRepository
import com.quare.bibleplanner.core.books.fake.InMemoryPreferencesDataStore
import com.quare.bibleplanner.core.books.fake.ThrowingBibleVersionDao
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatus
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusMapper
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import com.quare.bibleplanner.core.provider.language.domain.provider.LanguageProvider
import com.quare.bibleplanner.core.provider.room.dao.SyncedPreferenceKeys
import com.quare.bibleplanner.core.provider.room.entity.BibleVersionEntity
import com.quare.bibleplanner.core.provider.room.entity.SyncedPreferenceEntity
import com.quare.bibleplanner.core.provider.room.invalidation.TableInvalidationObserver
import com.quare.bibleplanner.core.provider.room.relation.VersionChapterCount
import com.quare.bibleplanner.core.provider.room.testing.FakeSyncedPreferenceDao
import com.quare.bibleplanner.core.provider.room.testing.ThrowingVerseDao
import com.quare.bibleplanner.core.provider.room.utils.DatabaseTables
import com.quare.bibleplanner.core.user.domain.usecase.IsSignedOut
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class BibleRepositoryImplTest {
    private val totalChapters = 1189
    private val contentVersion = "1.0.0"
    private val now = 1_000L
    private val webVersion = VersionModel(
        id = "WEB",
        name = "World English Bible",
        version = contentVersion,
        language = Language.ENGLISH,
        chapters = totalChapters,
        size = null,
    )
    private val kjvVersion = VersionModel(
        id = "KJV",
        name = "King James Version",
        version = contentVersion,
        language = Language.ENGLISH,
        chapters = totalChapters,
        size = null,
    )

    private val versionsInvalidations = MutableSharedFlow<Unit>(replay = 1)

    private lateinit var repository: BibleRepositoryImpl
    private lateinit var bibleVersionDao: StoredBibleVersionDao
    private lateinit var syncedPreferenceDao: FakeSyncedPreferenceDao
    private lateinit var verseDao: CountingVerseDao

    @Test
    fun `GIVEN the app in Portuguese WHEN reading the selected version THEN defaults to the Portuguese version`() =
        runTest {
            // Given
            prepareScenario(appLanguage = Language.PORTUGUESE_BRAZIL)

            // When
            val selectedVersionId = repository.getSelectedVersionIdFlow().first()

            // Then
            assertEquals(
                expected = "A21",
                actual = selectedVersionId,
            )
        }

    @Test
    fun `GIVEN the app in Spanish WHEN reading the selected version THEN defaults to the Spanish version`() = runTest {
        // Given
        prepareScenario(appLanguage = Language.SPANISH)

        // When
        val selectedVersionId = repository.getSelectedVersionIdFlow().first()

        // Then
        assertEquals(
            expected = "RVR1960",
            actual = selectedVersionId,
        )
    }

    @Test
    fun `GIVEN the app in English WHEN reading the selected version THEN defaults to the English version`() = runTest {
        // Given
        prepareScenario(appLanguage = Language.ENGLISH)

        // When
        val selectedVersionId = repository.getSelectedVersionIdFlow().first()

        // Then
        assertEquals(
            expected = "NIV",
            actual = selectedVersionId,
        )
    }

    @Test
    fun `GIVEN a stored selection WHEN reading the selected version THEN keeps it instead of the language default`() =
        runTest {
            // Given
            prepareScenario(
                appLanguage = Language.SPANISH,
                storedVersionId = "KJV",
            )

            // When
            val selectedVersionId = repository.getSelectedVersionIdFlow().first()

            // Then
            assertEquals(
                expected = "KJV",
                actual = selectedVersionId,
            )
        }

    @Test
    fun `GIVEN a new selection WHEN storing it THEN the selected version flow emits it`() = runTest {
        // Given
        prepareScenario(appLanguage = Language.ENGLISH)

        // When
        repository.updateSelectedVersionId("NVI")

        // Then
        assertEquals(
            expected = "NVI",
            actual = repository.getSelectedVersionIdFlow().first(),
        )
    }

    @Test
    fun `GIVEN supported and stored versions WHEN observing the bibles THEN marks the selected one ignoring case`() =
        runTest {
            // Given
            prepareScenario(
                appLanguage = Language.ENGLISH,
                storedVersionId = "kjv",
            )

            // When
            val bibles = repository.getBiblesFlow().first()

            // Then
            assertEquals(
                expected = listOf("WEB" to false, "KJV" to true),
                actual = bibles.map { it.version.id to it.isSelected },
            )
        }

    @Test
    fun `GIVEN downloaded chapter counts WHEN observing the bibles THEN reports each version progress`() = runTest {
        // Given
        prepareScenario(
            appLanguage = Language.ENGLISH,
            storedVersionId = "WEB",
        )

        // When
        val bibles = repository.getBiblesFlow().first()

        // Then
        assertEquals(
            expected = listOf(
                bible(
                    version = webVersion,
                    downloadedChapters = totalChapters,
                    downloadStatus = DownloadStatusModel.Downloaded,
                    isSelected = true,
                ),
                bible(
                    version = kjvVersion,
                    downloadedChapters = 0,
                    downloadStatus = DownloadStatusModel.NotStarted,
                    isSelected = false,
                ),
            ),
            actual = bibles,
        )
    }

    @Test
    fun `GIVEN a download that just finished WHEN its status changes THEN recounts its chapters with it`() = runTest {
        // Given
        prepareScenario(appLanguage = Language.ENGLISH)
        repository.getBiblesFlow().first()
        bibleVersionDao.versions = bibleVersionDao.versions.map { entity ->
            if (entity.id == "KJV") entity.copy(status = DownloadStatus.DONE) else entity
        }
        verseDao.counts = verseDao.counts + VersionChapterCount(
            bibleVersionId = "KJV",
            downloadedChapters = totalChapters,
        )

        // When
        versionsInvalidations.emit(Unit)

        // Then
        val kjv = repository
            .getBiblesFlow()
            .first { bibles ->
                bibles.any { it.version.id == "KJV" && it.downloadStatus == DownloadStatusModel.Downloaded }
            }.single { it.version.id == "KJV" }
        assertEquals(
            expected = totalChapters to false,
            actual = kjv.downloadedChapters to kjv.hasPendingUpdate,
        )
    }

    @Test
    fun `GIVEN version rows rewritten unchanged WHEN observing THEN reuses the last chapter count`() = runTest {
        // Given
        prepareScenario(appLanguage = Language.ENGLISH)
        repository.getBiblesFlow().first()
        val countQueriesBefore = verseDao.countQueries
        val versionReadsBefore = bibleVersionDao.reads

        // When
        versionsInvalidations.emit(Unit)
        runCurrent()

        // Then
        assertEquals(
            expected = (versionReadsBefore + 1) to countQueriesBefore,
            actual = bibleVersionDao.reads to verseDao.countQueries,
        )
    }

    @Test
    fun `GIVEN someone signed in WHEN picking a version THEN selects it here and queues it for the account`() =
        runTest {
            // Given
            prepareScenario(
                appLanguage = Language.ENGLISH,
                storedVersionId = "WEB",
                syncedVersionId = "WEB",
            )

            // When
            repository.updateSelectedVersionId("KJV")

            // Then
            assertEquals("KJV", repository.getSelectedVersionIdFlow().first())
            assertEquals(
                expected = listOf(
                    syncedVersion(
                        versionId = "KJV",
                        updatedAt = now,
                        pendingSync = true,
                    ),
                ),
                actual = syncedPreferenceDao.getPending(),
            )
        }

    @Test
    fun `GIVEN the version of the account WHEN picking it again THEN changes nothing and queues nothing`() = runTest {
        // Given
        prepareScenario(
            appLanguage = Language.ENGLISH,
            storedVersionId = "WEB",
            syncedVersionId = "WEB",
        )

        // When
        val isChange = repository.updateSelectedVersionId("WEB")

        // Then
        assertFalse(isChange)
        assertEquals(emptyList(), syncedPreferenceDao.getPending())
    }

    @Test
    fun `GIVEN a session still loading WHEN picking a version THEN selects it at once and queues it`() = runTest {
        // Given
        prepareScenario(
            appLanguage = Language.ENGLISH,
            isSignedOut = IsSignedOut { awaitCancellation() },
        )

        // When
        repository.updateSelectedVersionId("KJV")
        runCurrent()

        // Then
        assertEquals("KJV", repository.getSelectedVersionIdFlow().first())
        assertEquals(listOf("KJV"), syncedPreferenceDao.getPending().map(SyncedPreferenceEntity::value))
    }

    @Test
    fun `GIVEN nobody signed in WHEN picking twice THEN selects the last one and keeps only it as provisional`() =
        runTest {
            // Given
            prepareScenario(
                appLanguage = Language.ENGLISH,
                isSignedOut = IsSignedOut { true },
            )

            // When
            repository.updateSelectedVersionId("WEB")
            repository.updateSelectedVersionId("KJV")
            runCurrent()

            // Then
            assertEquals("KJV", repository.getSelectedVersionIdFlow().first())
            assertEquals(listOf(provisionalVersion("KJV")), storedSyncedVersions())
        }

    @Test
    fun `GIVEN a version picked signed out WHEN the one of the account arrives THEN the account wins`() = runTest {
        // Given
        prepareScenario(
            appLanguage = Language.ENGLISH,
            isSignedOut = IsSignedOut { true },
        )
        // The screen that picks it closes at once, which cancels its scope.
        launch {
            cancel()
            repository.updateSelectedVersionId("KJV")
        }
        runCurrent()

        // When
        syncedPreferenceDao.applyRemote(
            key = SyncedPreferenceKeys.SELECTED_BIBLE_VERSION,
            value = "WEB",
            remoteUpdatedAt = 1L,
        )

        // Then
        assertEquals("WEB", repository.observeSyncedVersionId().first())
    }

    @Test
    fun `GIVEN a version from another device WHEN applying it THEN selects it here without queueing it`() = runTest {
        // Given
        prepareScenario(
            appLanguage = Language.ENGLISH,
            storedVersionId = "WEB",
            syncedVersionId = "KJV",
        )
        val rowsBefore = syncedPreferenceDao.rows.value

        // When
        repository.applySyncedVersionId("KJV")

        // Then
        assertEquals("KJV", repository.getSelectedVersionIdFlow().first())
        assertEquals(rowsBefore, syncedPreferenceDao.rows.value)
    }

    @Test
    fun `GIVEN a version picked here WHEN clearing it THEN reads in the default and has none to seed`() = runTest {
        // Given
        prepareScenario(
            appLanguage = Language.ENGLISH,
            storedVersionId = "KJV",
        )

        // When
        repository.clearSelectedVersionId()
        repository.seedSyncedVersionId()

        // Then
        assertEquals("NIV", repository.getSelectedVersionIdFlow().first())
        assertNull(repository.observeSyncedVersionId().first())
    }

    @Test
    fun `GIVEN a version picked before the sync existed WHEN seeding THEN offers it as provisional`() = runTest {
        // Given
        prepareScenario(
            appLanguage = Language.ENGLISH,
            storedVersionId = "KJV",
        )

        // When
        repository.seedSyncedVersionId()

        // Then
        assertEquals(listOf(provisionalVersion("KJV")), storedSyncedVersions())
    }

    @Test
    fun `GIVEN an account with a version WHEN seeding THEN keeps the one of the account`() = runTest {
        // Given
        prepareScenario(
            appLanguage = Language.ENGLISH,
            storedVersionId = "KJV",
            syncedVersionId = "WEB",
        )

        // When
        repository.seedSyncedVersionId()

        // Then
        assertEquals("WEB", repository.observeSyncedVersionId().first())
    }

    @Test
    fun `GIVEN only the default of the language WHEN seeding THEN offers nothing`() = runTest {
        // Given
        prepareScenario(appLanguage = Language.ENGLISH)

        // When
        repository.seedSyncedVersionId()

        // Then
        assertNull(repository.observeSyncedVersionId().first())
    }

    @Test
    fun `GIVEN another version synced WHEN observing the bibles THEN marks it as waiting ignoring case`() = runTest {
        // Given
        prepareScenario(
            appLanguage = Language.ENGLISH,
            storedVersionId = "WEB",
            syncedVersionId = "kjv",
        )

        // When
        val bibles = repository.getBiblesFlow().first()

        // Then
        assertEquals(listOf("WEB"), bibles.filter { it.isSelected }.map { it.version.id })
        assertEquals(listOf("KJV"), bibles.filter { it.isWaitingForDownload }.map { it.version.id })
    }

    @Test
    fun `GIVEN the synced version already selected WHEN observing the bibles THEN none is waiting`() = runTest {
        // Given
        prepareScenario(
            appLanguage = Language.ENGLISH,
            storedVersionId = "KJV",
            syncedVersionId = "kjv",
        )

        // When
        val bibles = repository.getBiblesFlow().first()

        // Then
        assertEquals(emptyList(), bibles.filter { it.isWaitingForDownload })
    }

    @Test
    fun `GIVEN a version waiting WHEN picking one here THEN the mark moves off`() = runTest {
        // Given
        prepareScenario(
            appLanguage = Language.ENGLISH,
            storedVersionId = "WEB",
            syncedVersionId = "KJV",
        )
        val waitingBefore = repository.getBiblesFlow().first().count { it.isWaitingForDownload }

        // When
        val isChange = repository.updateSelectedVersionId("WEB")
        runCurrent()

        // Then
        assertTrue(isChange)
        val waitingAfter = repository.getBiblesFlow().first().count { it.isWaitingForDownload }
        assertEquals(1 to 0, waitingBefore to waitingAfter)
    }

    @Test
    fun `GIVEN an account that never touched the switch WHEN observing the sync THEN it is on`() = runTest {
        // Given
        prepareScenario(appLanguage = Language.ENGLISH)

        // When
        val isSyncEnabled = repository.observeSyncEnabled().first()

        // Then
        assertTrue(isSyncEnabled)
    }

    @Test
    fun `GIVEN a switch value that is not a boolean WHEN observing the sync THEN it is on`() = runTest {
        // Given
        prepareScenario(
            appLanguage = Language.ENGLISH,
            syncEnabledValue = "maybe",
        )

        // When
        val isSyncEnabled = repository.observeSyncEnabled().first()

        // Then
        assertTrue(isSyncEnabled)
    }

    @Test
    fun `GIVEN the sync on WHEN another device turns it off THEN it is off here too`() = runTest {
        // Given
        prepareScenario(
            appLanguage = Language.ENGLISH,
            syncEnabledValue = "true",
        )
        val isSyncEnabledBefore = repository.observeSyncEnabled().first()

        // When
        syncedPreferenceDao.applyRemote(
            key = SyncedPreferenceKeys.BIBLE_VERSION_SYNC_ENABLED,
            value = "false",
            remoteUpdatedAt = 1L,
        )

        // Then
        assertEquals(true to false, isSyncEnabledBefore to repository.observeSyncEnabled().first())
    }

    @Test
    fun `GIVEN the sync off WHEN picking another version THEN selects it here and leaves the account as it was`() =
        runTest {
            // Given
            prepareScenario(
                appLanguage = Language.ENGLISH,
                storedVersionId = "WEB",
                syncedVersionId = "WEB",
                syncEnabledValue = "false",
            )
            val rowsBefore = syncedPreferenceDao.rows.value

            // When
            val isChange = repository.updateSelectedVersionId("KJV")
            runCurrent()

            // Then
            assertTrue(isChange)
            assertEquals("KJV", repository.getSelectedVersionIdFlow().first())
            assertEquals(rowsBefore, syncedPreferenceDao.rows.value)
        }

    @Test
    fun `GIVEN the sync off and another version in the account WHEN picking the current one THEN it is no change`() =
        runTest {
            // Given
            prepareScenario(
                appLanguage = Language.ENGLISH,
                storedVersionId = "WEB",
                syncedVersionId = "KJV",
                syncEnabledValue = "false",
            )

            // When
            val isChange = repository.updateSelectedVersionId("WEB")

            // Then
            assertFalse(isChange)
            assertEquals(emptyList(), syncedPreferenceDao.localWrites)
        }

    @Test
    fun `GIVEN the sync off and nothing picked WHEN picking the default of the language THEN it is no change`() =
        runTest {
            // Given
            prepareScenario(
                appLanguage = Language.ENGLISH,
                syncEnabledValue = "false",
            )

            // When
            val isChange = repository.updateSelectedVersionId("NIV")

            // Then
            assertFalse(isChange)
            assertEquals("NIV", repository.getSelectedVersionIdFlow().first())
        }

    @Test
    fun `GIVEN a version picked here WHEN turning the sync off THEN queues only the switch and keeps the version`() =
        runTest {
            // Given
            prepareScenario(
                appLanguage = Language.ENGLISH,
                storedVersionId = "WEB",
                syncedVersionId = "KJV",
            )

            // When
            repository.updateSyncEnabled(false)

            // Then
            assertEquals(listOf(syncSwitch(isEnabled = false)), syncedPreferenceDao.localWrites)
            assertEquals("WEB", repository.getSelectedVersionIdFlow().first())
            assertFalse(repository.observeSyncEnabled().first())
        }

    @Test
    fun `GIVEN a version picked with the sync off WHEN turning it on THEN queues the version before the switch`() =
        runTest {
            // Given
            prepareScenario(
                appLanguage = Language.ENGLISH,
                storedVersionId = "WEB",
                syncedVersionId = "KJV",
                syncEnabledValue = "false",
            )

            // When
            repository.updateSyncEnabled(true)

            // Then
            assertEquals(
                expected = listOf(
                    syncedVersion(
                        versionId = "WEB",
                        updatedAt = now,
                        pendingSync = true,
                    ),
                    syncSwitch(isEnabled = true),
                ),
                actual = syncedPreferenceDao.localWrites,
            )
            assertEquals("WEB", repository.getSelectedVersionIdFlow().first())
        }

    @Test
    fun `GIVEN only the default of the language WHEN turning the sync on THEN it becomes the one of the account`() =
        runTest {
            // Given
            prepareScenario(
                appLanguage = Language.ENGLISH,
                syncedVersionId = "KJV",
                syncEnabledValue = "false",
            )

            // When
            repository.updateSyncEnabled(true)

            // Then
            assertEquals(listOf("NIV", "true"), syncedPreferenceDao.localWrites.map(SyncedPreferenceEntity::value))
            assertEquals("NIV", repository.observeSyncedVersionId().first())
        }

    @Test
    fun `GIVEN a screen that closes right after the tap WHEN turning the sync on THEN still queues both writes`() =
        runTest {
            // Given
            prepareScenario(
                appLanguage = Language.ENGLISH,
                storedVersionId = "WEB",
                syncEnabledValue = "false",
            )

            // When
            launch {
                cancel()
                repository.updateSyncEnabled(true)
            }
            runCurrent()

            // Then
            assertEquals(listOf("WEB", "true"), syncedPreferenceDao.localWrites.map(SyncedPreferenceEntity::value))
        }

    @Test
    fun `GIVEN the sync off and another version in the account WHEN observing the bibles THEN none is waiting`() =
        runTest {
            // Given
            prepareScenario(
                appLanguage = Language.ENGLISH,
                storedVersionId = "WEB",
                syncedVersionId = "KJV",
                syncEnabledValue = "false",
            )

            // When
            val bibles = repository.getBiblesFlow().first()

            // Then
            assertEquals(emptyList(), bibles.filter { it.isWaitingForDownload })
        }

    @Test
    fun `GIVEN a version waiting WHEN turning the sync off THEN it is no longer marked`() = runTest {
        // Given
        prepareScenario(
            appLanguage = Language.ENGLISH,
            storedVersionId = "WEB",
            syncedVersionId = "KJV",
        )
        val waitingBefore = repository.getBiblesFlow().first().count { it.isWaitingForDownload }

        // When
        repository.updateSyncEnabled(false)
        runCurrent()

        // Then
        val waitingAfter = repository.getBiblesFlow().first().count { it.isWaitingForDownload }
        assertEquals(1 to 0, waitingBefore to waitingAfter)
    }

    @Test
    fun `GIVEN the sync already on WHEN turning it on again THEN keeps the version just picked on another device`() =
        runTest {
            // Given
            prepareScenario(
                appLanguage = Language.ENGLISH,
                storedVersionId = "WEB",
                syncedVersionId = "KJV",
            )

            // When
            repository.updateSyncEnabled(true)

            // Then
            assertEquals("KJV", repository.observeSyncedVersionId().first())
        }

    private fun storedSyncedVersions(): List<SyncedPreferenceEntity> = syncedPreferenceDao.rows.value.values
        .toList()

    private fun provisionalVersion(versionId: String): SyncedPreferenceEntity = syncedVersion(
        versionId = versionId,
        updatedAt = 0L,
        pendingSync = false,
    )

    private fun syncedVersion(
        versionId: String,
        updatedAt: Long,
        pendingSync: Boolean,
    ): SyncedPreferenceEntity = SyncedPreferenceEntity(
        key = SyncedPreferenceKeys.SELECTED_BIBLE_VERSION,
        value = versionId,
        updatedAt = updatedAt,
        pendingSync = pendingSync,
    )

    private fun syncSwitch(isEnabled: Boolean): SyncedPreferenceEntity = SyncedPreferenceEntity(
        key = SyncedPreferenceKeys.BIBLE_VERSION_SYNC_ENABLED,
        value = isEnabled.toString(),
        updatedAt = now,
        pendingSync = true,
    )

    private fun bible(
        version: VersionModel,
        downloadedChapters: Int,
        downloadStatus: DownloadStatusModel,
        isSelected: Boolean,
    ): BibleModel = BibleModel(
        version = version,
        downloadedChapters = downloadedChapters,
        downloadStatus = downloadStatus,
        isSelected = isSelected,
        isWaitingForDownload = false,
        hasPendingUpdate = false,
    )

    private fun TestScope.prepareScenario(
        appLanguage: Language,
        storedVersionId: String? = null,
        syncedVersionId: String? = null,
        syncEnabledValue: String? = null,
        isSignedOut: IsSignedOut = IsSignedOut { false },
    ) {
        syncedPreferenceDao = FakeSyncedPreferenceDao(
            initialValues = buildMap {
                syncedVersionId?.let { value -> put(SyncedPreferenceKeys.SELECTED_BIBLE_VERSION, value) }
                syncEnabledValue?.let { value -> put(SyncedPreferenceKeys.BIBLE_VERSION_SYNC_ENABLED, value) }
            },
        )
        val preferences = storedVersionId?.let { versionId ->
            mutablePreferencesOf(stringPreferencesKey("selected_bible_version") to versionId)
        } ?: emptyPreferences()
        versionsInvalidations.tryEmit(Unit)
        bibleVersionDao = StoredBibleVersionDao(
            listOf(
                BibleVersionEntity(
                    id = "WEB",
                    status = DownloadStatus.DONE,
                    totalChapters = totalChapters,
                    contentVersion = contentVersion,
                ),
                BibleVersionEntity(
                    id = "KJV",
                    status = DownloadStatus.NOT_STARTED,
                    totalChapters = totalChapters,
                    contentVersion = contentVersion,
                ),
            ),
        )
        verseDao = CountingVerseDao(
            listOf(
                VersionChapterCount(
                    bibleVersionId = "WEB",
                    downloadedChapters = totalChapters,
                ),
            ),
        )
        repository = BibleRepositoryImpl(
            bibleVersionDao = bibleVersionDao,
            syncedPreferenceDao = syncedPreferenceDao,
            currentTimestampProvider = CurrentTimestampProvider { now },
            isSignedOut = isSignedOut,
            verseDao = verseDao,
            bibleVersionRepository = StubBibleVersionRepository(listOf(webVersion, kjvVersion)),
            bibleMapper = BibleMapper(DownloadStatusMapper()),
            dataStore = InMemoryPreferencesDataStore(preferences),
            languageProvider = FixedLanguageProvider(appLanguage),
            observeTableInvalidation = TableInvalidationObserver { tables ->
                if (DatabaseTables.BIBLE_VERSIONS in tables) versionsInvalidations else flowOf(Unit)
            },
            applicationScope = ApplicationScope(backgroundScope),
        )
    }
}

private class FixedLanguageProvider(
    private val appLanguage: Language,
) : LanguageProvider {
    override fun getDeviceLanguage(): Language = error("Unexpected call")

    override fun getAppLanguage(): Language = appLanguage
}

private class StubBibleVersionRepository(
    private val versions: List<VersionModel>,
) : BibleVersionRepository {
    override suspend fun getVersions(forceRefresh: Boolean): Result<List<VersionModel>> = error("Unexpected call")

    override fun observeLastFailure(): Flow<Throwable?> = flowOf(null)

    override fun observeVersions(): Flow<List<VersionModel>> = flowOf(versions)
}

private class StoredBibleVersionDao(
    var versions: List<BibleVersionEntity>,
) : ThrowingBibleVersionDao() {
    var reads = 0
        private set

    override suspend fun getAllVersions(): List<BibleVersionEntity> {
        reads += 1
        return versions
    }
}

private class CountingVerseDao(
    var counts: List<VersionChapterCount>,
) : ThrowingVerseDao() {
    var countQueries = 0
        private set

    override suspend fun getDownloadedChaptersPerVersion(): List<VersionChapterCount> {
        countQueries += 1
        return counts
    }
}
