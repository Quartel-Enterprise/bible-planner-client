package com.quare.bibleplanner.core.books.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.books.data.mapper.BibleMapper
import com.quare.bibleplanner.core.books.data.model.BibleVersionsDownloadState
import com.quare.bibleplanner.core.books.data.model.DownloadStateChange
import com.quare.bibleplanner.core.books.domain.findVersionToSwitchTo
import com.quare.bibleplanner.core.books.domain.model.BibleModel
import com.quare.bibleplanner.core.books.domain.repository.BibleRepository
import com.quare.bibleplanner.core.books.domain.repository.BibleVersionRepository
import com.quare.bibleplanner.core.datastore.write
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.provider.language.domain.provider.LanguageProvider
import com.quare.bibleplanner.core.provider.room.dao.BibleVersionDao
import com.quare.bibleplanner.core.provider.room.dao.SyncedPreferenceDao
import com.quare.bibleplanner.core.provider.room.dao.SyncedPreferenceKeys
import com.quare.bibleplanner.core.provider.room.dao.VerseDao
import com.quare.bibleplanner.core.provider.room.invalidation.TableInvalidationObserver
import com.quare.bibleplanner.core.provider.room.utils.DatabaseTables
import com.quare.bibleplanner.core.user.domain.usecase.IsSignedOut
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.core.utils.throttleLatest
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.runningFold
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/*
 * Why: DataStore holds the version this device reads in and SyncedPreferenceDao the account's. They are apart so a
 * device keeps its text while it has not downloaded the version picked on another one.
 */
internal class BibleRepositoryImpl(
    private val verseDao: VerseDao,
    private val dataStore: DataStore<Preferences>,
    private val languageProvider: LanguageProvider,
    private val observeTableInvalidation: TableInvalidationObserver,
    private val bibleVersionDao: BibleVersionDao,
    private val syncedPreferenceDao: SyncedPreferenceDao,
    private val currentTimestampProvider: CurrentTimestampProvider,
    private val isSignedOut: IsSignedOut,
    private val applicationScope: ApplicationScope,
    bibleVersionRepository: BibleVersionRepository,
    bibleMapper: BibleMapper,
) : BibleRepository {
    private val bibleVersionKey = stringPreferencesKey(BIBLE_VERSION_KEY)
    private val selectionMutex = Mutex()

    /*
     * Why: counting downloaded chapters walks every verse and a download writes thousands
     * of times; recounting per write made the app stutter, so it is throttled.
     */
    private val downloadedChaptersThrottle: Duration = 1.seconds

    private val sharedBiblesFlow: Flow<List<BibleModel>> by lazy {
        combine(
            bibleVersionRepository.observeVersions(),
            getSelectedVersionIdFlow(),
            observeFollowedVersionId(),
            observeDownloadState(),
        ) { supportedVersions, selectedVersionId, syncedVersionId, downloadState ->
            val downloadedChaptersMap = downloadState.chapterCounts.associate {
                it.bibleVersionId to it.downloadedChapters
            }
            val isSyncedVersionWaiting = syncedVersionId != null &&
                downloadState.versions.findVersionToSwitchTo(
                    syncedVersionId = syncedVersionId,
                    selectedVersionId = selectedVersionId,
                ) == null
            bibleMapper
                .map(
                    dataBaseVersions = downloadState.versions,
                    supportedVersions = supportedVersions,
                    downloadedChaptersMap = downloadedChaptersMap,
                ).map { bible ->
                    val isSelected = bible.version.id.equals(
                        other = selectedVersionId,
                        ignoreCase = true,
                    )
                    bible.copy(
                        isSelected = isSelected,
                        isWaitingForDownload = isSyncedVersionWaiting &&
                            !isSelected &&
                            bible.version.id.equals(
                                other = syncedVersionId,
                                ignoreCase = true,
                            ),
                    )
                }
        }.distinctUntilChanged()
            .shareIn(
                scope = applicationScope,
                started = SharingStarted.WhileSubscribed(SHARING_STOP_TIMEOUT_MILLIS),
                replay = 1,
            )
    }

    /*
     * Why: shared because every screen showing a version subscribes; otherwise each one
     * pays for its own remote listing and chapter count.
     */
    override fun getBiblesFlow(): Flow<List<BibleModel>> = sharedBiblesFlow

    override fun getSelectedVersionIdFlow(): Flow<String> = dataStore.data
        .map { preferences -> preferences[bibleVersionKey] ?: getDefaultVersion() }
        .distinctUntilChanged()

    // Why: leaving the screen must not stop between the writes, nor before a signed-out pick is marked as one.
    override suspend fun updateSelectedVersionId(id: String): Boolean = withContext(NonCancellable) {
        // Why: two quick picks interleaving would leave one version selected and the other one synced.
        selectionMutex.withLock { pickVersion(id) }
    }

    private suspend fun pickVersion(id: String): Boolean {
        val storedVersionId = dataStore.data.first()[bibleVersionKey]
        if (!observeSyncEnabled().first()) {
            writeSelectedVersionId(id)
            return (storedVersionId ?: getDefaultVersion()) != id
        }
        val syncedVersionId = observeSyncedVersionId().first()
        // Why: writing the same pick again would push it with a newer time, over one just made on another device.
        if (storedVersionId == id && syncedVersionId == id) return false
        val isChange = (storedVersionId ?: getDefaultVersion()) != id || (syncedVersionId ?: id) != id
        val pickedAt = currentTimestampProvider.getCurrentTimestamp()
        // Why: the synced value goes first; one left behind would look like another device's pick and undo this one.
        syncedPreferenceDao.setLocal(
            key = SyncedPreferenceKeys.SELECTED_BIBLE_VERSION,
            value = id,
            updatedAt = pickedAt,
        )
        writeSelectedVersionId(id)
        applicationScope.launch { makeProvisionalIfSignedOut(pickedAt) }
        return isChange
    }

    /*
     * Why: provisional, so the version of the account signed in to later wins over a pick made signed out. The session
     * may take minutes to settle offline, so the pick doesn't wait for this: until then it counts as the account's.
     */
    private suspend fun makeProvisionalIfSignedOut(pickedAt: Long) {
        suspendRunCatching {
            if (isSignedOut()) {
                syncedPreferenceDao.makeProvisional(
                    key = SyncedPreferenceKeys.SELECTED_BIBLE_VERSION,
                    updatedAt = pickedAt,
                )
            }
        }.onFailure { throwable -> Logger.e(throwable) { "Could not mark the signed-out Bible version pick" } }
    }

    override fun observeSyncedVersionId(): Flow<String?> = syncedPreferenceDao
        .observeValue(SyncedPreferenceKeys.SELECTED_BIBLE_VERSION)
        .distinctUntilChanged()

    override fun observeSyncEnabled(): Flow<Boolean> = syncedPreferenceDao
        .observeValue(SyncedPreferenceKeys.BIBLE_VERSION_SYNC_ENABLED)
        .map { value -> value?.toBooleanStrictOrNull() != false }
        .distinctUntilChanged()

    override fun observeFollowedVersionId(): Flow<String?> = combine(
        observeSyncedVersionId(),
        observeSyncEnabled(),
    ) { syncedVersionId, isSyncEnabled ->
        syncedVersionId.takeIf { isSyncEnabled }
    }.distinctUntilChanged()

    override suspend fun updateSyncEnabled(isEnabled: Boolean): Boolean = withContext(NonCancellable) {
        selectionMutex.withLock { writeSyncEnabled(isEnabled) }
    }

    private suspend fun writeSyncEnabled(isEnabled: Boolean): Boolean {
        // Why: a second tap would push this device's version again, over one just picked on another device.
        if (observeSyncEnabled().first() == isEnabled) return false
        val now = currentTimestampProvider.getCurrentTimestamp()
        // Why: the version goes first, or with the sync already on this device would move to the account's old one.
        if (isEnabled) {
            syncedPreferenceDao.setLocal(
                key = SyncedPreferenceKeys.SELECTED_BIBLE_VERSION,
                value = getSelectedVersionIdFlow().first(),
                updatedAt = now,
            )
        }
        syncedPreferenceDao.setLocal(
            key = SyncedPreferenceKeys.BIBLE_VERSION_SYNC_ENABLED,
            value = isEnabled.toString(),
            updatedAt = now,
        )
        return true
    }

    override suspend fun applySyncedVersionId(id: String) {
        writeSelectedVersionId(id)
    }

    override suspend fun seedSyncedVersionId() {
        val pickedVersionId = dataStore.data.first()[bibleVersionKey] ?: return
        syncedPreferenceDao.seedProvisional(
            key = SyncedPreferenceKeys.SELECTED_BIBLE_VERSION,
            value = pickedVersionId,
        )
    }

    override suspend fun clearSelectedVersionId() {
        dataStore.edit { preferences -> preferences.remove(bibleVersionKey) }
    }

    private suspend fun writeSelectedVersionId(id: String) {
        dataStore.write(
            key = bibleVersionKey,
            value = id,
        )
    }

    /*
     * Why: reading the statuses and the chapter counts apart let a version show done with a count
     * from before its last chapters, flashing "Update available" when a download finished. A changed
     * version row recounts right away, and statuses are read first, so a done version comes with
     * every chapter written before it. Rewrites that change no row, such as the version sync on every
     * launch, reuse the last count instead of walking every verse again.
     */
    private fun observeDownloadState(): Flow<BibleVersionsDownloadState> = merge(
        // Why: the chapter counts leave out the outdated chapters, so a mark changes them as a text does.
        observeTableInvalidation(DatabaseTables.VERSE_TEXTS, DatabaseTables.OUTDATED_CHAPTERS)
            .throttleLatest(downloadedChaptersThrottle)
            .map { DownloadStateChange.VERSE_TEXTS },
        observeTableInvalidation(DatabaseTables.BIBLE_VERSIONS).map { DownloadStateChange.VERSIONS },
    ).runningFold(initial = null) { previous: BibleVersionsDownloadState?, change ->
        val versions = bibleVersionDao.getAllVersions()
        val isCountCurrent = previous != null &&
            change == DownloadStateChange.VERSIONS &&
            previous.versions == versions
        BibleVersionsDownloadState(
            versions = versions,
            chapterCounts = if (isCountCurrent) {
                previous.chapterCounts
            } else {
                verseDao.getDownloadedChaptersPerVersion()
            },
        )
    }.filterNotNull()
        .distinctUntilChanged()

    private fun getDefaultVersion(): String = when (languageProvider.getAppLanguage()) {
        Language.PORTUGUESE_BRAZIL -> "A21"
        Language.SPANISH -> "RVR1960"
        Language.ENGLISH -> "NIV"
    }

    companion object {
        private const val BIBLE_VERSION_KEY = "selected_bible_version"
        private const val SHARING_STOP_TIMEOUT_MILLIS = 5_000L
    }
}
