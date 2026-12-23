package com.quare.bibleplanner.core.books.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.quare.bibleplanner.core.books.data.mapper.BibleMapper
import com.quare.bibleplanner.core.books.data.model.BibleVersionsDownloadState
import com.quare.bibleplanner.core.books.data.model.DownloadStateChange
import com.quare.bibleplanner.core.books.domain.model.BibleModel
import com.quare.bibleplanner.core.books.domain.repository.BibleRepository
import com.quare.bibleplanner.core.books.domain.repository.BibleVersionRepository
import com.quare.bibleplanner.core.datastore.write
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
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
            observeSyncedVersionId(),
            observeDownloadState(),
        ) { supportedVersions, selectedVersionId, syncedVersionId, downloadState ->
            val downloadedChaptersMap = downloadState.chapterCounts.associate {
                it.bibleVersionId to it.downloadedChapters
            }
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
                        isWaitingForDownload = !isSelected &&
                            bible.downloadStatus != DownloadStatusModel.Downloaded &&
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

    /*
     * Why: the synced value goes first, since one left behind by the selection would look like another device's pick
     * and undo it, and leaving the screen must not stop between the two. The session may take minutes to settle
     * offline, so the pick doesn't wait for it: it counts as the account's until nobody turns out to be signed in.
     */
    override suspend fun setSelectedVersionId(id: String) {
        val pickedAt = withContext(NonCancellable) {
            /*
             * Why: two quick picks interleaving would leave one version selected and the other one synced. The time is
             * read under the lock too, so the pick written last is also the newest for Last-Write-Wins.
             */
            selectionMutex.withLock {
                val lockedPickedAt = currentTimestampProvider.getCurrentTimestamp()
                syncedPreferenceDao.setLocal(
                    key = SyncedPreferenceKeys.SELECTED_BIBLE_VERSION,
                    value = id,
                    updatedAt = lockedPickedAt,
                )
                writeSelectedVersionId(id)
                lockedPickedAt
            }
        }
        applicationScope.launch {
            // Why: provisional, so the version of the account signed in to later wins over a pick made signed out.
            if (isSignedOut()) {
                syncedPreferenceDao.makeProvisional(
                    key = SyncedPreferenceKeys.SELECTED_BIBLE_VERSION,
                    updatedAt = pickedAt,
                )
            }
        }
    }

    override fun observeSyncedVersionId(): Flow<String?> = syncedPreferenceDao
        .observeValue(SyncedPreferenceKeys.SELECTED_BIBLE_VERSION)
        .distinctUntilChanged()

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
        observeTableInvalidation(DatabaseTables.VERSE_TEXTS)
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
