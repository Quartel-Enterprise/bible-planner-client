package com.quare.bibleplanner.core.covers.data.repository

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.covers.data.datasource.CoverDownloader
import com.quare.bibleplanner.core.covers.data.datasource.CoverFilesSource
import com.quare.bibleplanner.core.covers.data.datasource.CoverLibrary
import com.quare.bibleplanner.core.covers.data.dto.CoverVersesDto
import com.quare.bibleplanner.core.covers.data.dto.SavedCoversDto
import com.quare.bibleplanner.core.covers.data.model.CoverFilesLocation
import com.quare.bibleplanner.core.covers.data.model.CoverKey
import com.quare.bibleplanner.core.covers.domain.model.BookCoverVerses
import com.quare.bibleplanner.core.covers.domain.model.CoverAnimation
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.covers.domain.model.CoverVerses
import com.quare.bibleplanner.core.covers.domain.repository.CoverRepository
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.episodes.domain.usecase.GetEpisodeBookSlug
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
internal class CoverRepositoryImpl(
    private val library: CoverLibrary,
    private val source: CoverFilesSource,
    private val downloader: CoverDownloader,
    private val getBookSlug: GetEpisodeBookSlug,
    private val currentTimestampProvider: CurrentTimestampProvider,
    private val applicationScope: ApplicationScope,
    private val dispatcher: CoroutineDispatcher,
) : CoverRepository {
    // Why: a list asks for its covers all at once; the first download brings them all, and the others find them there.
    private val downloadMutex = Mutex()
    private val failedAtByKey = mutableMapOf<CoverKey?, Long>()
    private var latestLocation: CoverFilesLocation? = null
    private val freshFor: Duration = 24.hours

    // Why: offline, each cover of the list would otherwise ask again as it scrolls into view.
    private val retryAfter: Duration = 1.minutes
    private val grantMargin: Duration = 1.minutes

    /*
     * Why: the download runs in the app's scope, so a cover that scrolls out of view doesn't cut the one the whole list
     * is waiting for.
     */
    override fun observeCover(
        bookId: BookId,
        kind: CoverKind,
    ): Flow<CoverAnimation?> {
        val key = CoverKey(
            kind = kind,
            book = getBookSlug(bookId),
        )
        return library
            .observeSaved()
            .onStart { applicationScope.launch { bring(key) } }
            .map { saved -> saved?.takeIf { it.has(key) }?.version }
            .distinctUntilChanged()
            .mapLatest { version ->
                version?.let {
                    library.readCoverOrNull(
                        version = it,
                        key = key,
                    )
                }
            }.flowOn(dispatcher)
    }

    override fun observeVerses(bookId: BookId): Flow<BookCoverVerses?> = library
        .observeSaved()
        .map { saved -> saved?.version }
        .distinctUntilChanged()
        .mapLatest { version ->
            version?.let { library.readIndexOrNull(it) }?.get(getBookSlug(bookId))?.let { verses ->
                BookCoverVerses(
                    scene = verses.scene.map(::mapVerses),
                    finale = verses.finale.map(::mapVerses),
                )
            }
        }.flowOn(dispatcher)

    override suspend fun refresh() {
        bring(null)
    }

    // Why: no key stands for the list's covers, which every version comes with.
    private suspend fun bring(key: CoverKey?) {
        withContext(dispatcher) {
            downloadMutex.withLock {
                val saved = library.getSaved()
                if (saved != null && saved.isFresh() && (key == null || saved.has(key))) return@withLock
                // Why: every cover needs the address and the version, so when they failed none of them asks again yet.
                if (hasJustFailed(null) || hasJustFailed(key)) return@withLock
                val location = downloadOrNull(null) { fetchLocation(saved) } ?: return@withLock
                val current = downloadOrNull(null) {
                    updateVersion(
                        location = location,
                        saved = saved,
                    )
                } ?: return@withLock
                if (key != null && !current.has(key)) {
                    downloadOrNull(key) {
                        library.save(
                            downloader.downloadMissing(
                                location = location,
                                saved = current,
                                key = key,
                            ),
                        )
                    }
                }
            }
        }
    }

    private fun hasJustFailed(key: CoverKey?): Boolean = failedAtByKey[key.toFailureKey()]?.isWithin(retryAfter) == true

    // Why: null for what failed, which is told to the log and not to the screens.
    private suspend fun <T : Any> downloadOrNull(
        key: CoverKey?,
        download: suspend () -> T,
    ): T? = suspendRunCatching { download() }
        .onSuccess { failedAtByKey.remove(key.toFailureKey()) }
        .onFailure { error ->
            // Why: the grant may be what failed, so the next try asks for another one.
            latestLocation = null
            failedAtByKey[key.toFailureKey()] = currentTimestampProvider.getCurrentTimestamp()
            Logger.w(error) { "The covers couldn't be downloaded" }
        }.getOrNull()

    private suspend fun updateVersion(
        location: CoverFilesLocation,
        saved: SavedCoversDto?,
    ): SavedCoversDto = when {
        saved?.version != location.version -> fetchVersion(
            location = location,
            saved = saved,
        )

        saved.isFresh() -> saved

        else -> saved.copy(checkedAt = currentTimestampProvider.getCurrentTimestamp()).also { library.save(it) }
    }

    // Why: the state moves to the new version only once all its files are there; until then the old one is read.
    private suspend fun fetchVersion(
        location: CoverFilesLocation,
        saved: SavedCoversDto?,
    ): SavedCoversDto {
        val downloaded = downloader.downloadVersion(
            location = location,
            previous = saved,
            checkedAt = currentTimestampProvider.getCurrentTimestamp(),
        )
        library.save(downloaded)
        // Why: what is left of the old version only takes space, so failing to delete it doesn't undo the new one.
        suspendRunCatching { library.deleteOtherVersions(downloaded.version) }
            .onFailure { error -> Logger.w(error) { "The old covers couldn't be deleted" } }
        return downloaded
    }

    // Why: the wide covers come one by one, so the same grant serves them while it lasts.
    private suspend fun fetchLocation(saved: SavedCoversDto?): CoverFilesLocation {
        val isCheckDue = saved?.isFresh() != true
        return latestLocation?.takeIf { !isCheckDue && it.version == saved.version && it.isOpen() }
            ?: source.fetchLatest().also { latestLocation = it }
    }

    private fun CoverFilesLocation.isOpen(): Boolean = expiresAtEpochMillis == null ||
        (expiresAtEpochMillis - currentTimestampProvider.getCurrentTimestamp()).milliseconds > grantMargin

    private fun SavedCoversDto.isFresh(): Boolean = checkedAt.isWithin(freshFor)

    // Why: a clock set back since then never keeps the covers from being asked for again.
    private fun Long.isWithin(duration: Duration): Boolean {
        val elapsed = (currentTimestampProvider.getCurrentTimestamp() - this).milliseconds
        return elapsed >= Duration.ZERO && elapsed < duration
    }

    private fun SavedCoversDto.has(key: CoverKey): Boolean = when (key.kind) {
        CoverKind.BOOK -> true
        CoverKind.BOOK_HEADER -> key.book in headerBooks
        CoverKind.SERIES -> hasSeriesCovers
    }

    // Why: the covers of a pack fail together, and a wide one that isn't there says nothing about the others.
    private fun CoverKey?.toFailureKey(): CoverKey? = when (this?.kind) {
        null, CoverKind.BOOK -> null
        CoverKind.BOOK_HEADER -> this
        CoverKind.SERIES -> copy(book = "")
    }

    private fun mapVerses(dto: CoverVersesDto): CoverVerses = CoverVerses(
        chapterNumber = dto.chapter,
        startVerse = dto.startVerse,
        endVerse = dto.endVerse,
    )
}
