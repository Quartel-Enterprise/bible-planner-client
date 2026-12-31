package com.quare.bibleplanner.core.covers.data.repository

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.covers.data.datasource.CoverDownloader
import com.quare.bibleplanner.core.covers.data.datasource.CoverFilesLocator
import com.quare.bibleplanner.core.covers.data.datasource.CoverLibrary
import com.quare.bibleplanner.core.covers.data.dto.CoverVersesDto
import com.quare.bibleplanner.core.covers.data.dto.SavedCoversDto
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
    private val locator: CoverFilesLocator,
    private val downloader: CoverDownloader,
    private val getBookSlug: GetEpisodeBookSlug,
    private val currentTimestampProvider: CurrentTimestampProvider,
    private val applicationScope: ApplicationScope,
    private val dispatcher: CoroutineDispatcher,
) : CoverRepository {
    // Why: a list asks for its covers all at once; the first download brings them all, and the others find them there.
    private val downloadMutex = Mutex()
    private val triedAtByKey = mutableMapOf<CoverKey?, Long>()
    private var versionTriedAt: Long? = null
    private val freshFor: Duration = 24.hours

    // Why: offline, each cover of the list would otherwise ask again as it scrolls into view.
    private val retryAfter: Duration = 1.minutes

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
        bring(
            CoverKey(
                kind = CoverKind.BOOK,
                book = "",
            ),
        )
    }

    private suspend fun bring(key: CoverKey) {
        withContext(dispatcher) {
            downloadMutex.withLock {
                val saved = library.getSaved()
                if (saved != null && saved.isFresh() && saved.has(key)) return@withLock
                // Why: every cover needs the address and the version, so when they failed none of them asks again yet.
                if (hasJustTried(null) || hasJustTried(key)) return@withLock
                if (saved == null && versionTriedAt?.isWithin(retryAfter) == true) return@withLock
                val current = downloadOrNull(null) { fetchCurrentVersion(saved) } ?: return@withLock
                if (!current.has(key)) {
                    // Why: noted even when it works, or files that never read back would download over and over.
                    triedAtByKey[key.toTryKey()] = currentTimestampProvider.getCurrentTimestamp()
                    downloadOrNull(key) {
                        downloader.downloadMissing(
                            version = current.version,
                            key = key,
                        )
                        library.update(current.version) { it.with(key) }
                    }
                }
            }
        }
    }

    private fun hasJustTried(key: CoverKey?): Boolean = triedAtByKey[key.toTryKey()]?.isWithin(retryAfter) == true

    // Why: null for what failed, which is told to the log and not to the screens.
    private suspend fun <T> downloadOrNull(
        key: CoverKey?,
        download: suspend () -> T,
    ): T? = suspendRunCatching { download() }
        .onFailure { error ->
            locator.forget()
            triedAtByKey[key.toTryKey()] = currentTimestampProvider.getCurrentTimestamp()
            Logger.w(error) { "The covers couldn't be downloaded" }
        }.getOrNull()

    // Why: what the device has is asked about once a day; meanwhile its version is good while the grant for it is open.
    private suspend fun fetchCurrentVersion(saved: SavedCoversDto?): SavedCoversDto {
        if (saved != null && saved.isFresh() && locator.getOpenVersionOrNull() == saved.version) return saved
        val version = locator.fetchLatest().version
        val checked = if (saved?.version == version) {
            library.update(version) { it.copy(checkedAt = currentTimestampProvider.getCurrentTimestamp()) }
        } else {
            null
        }
        // Why: an app closed right after it moved to this version left the old one behind.
        checked?.let { library.deleteVersionsExcept(it.version) }
        return checked ?: fetchVersion(
            version = version,
            saved = saved,
        )
    }

    // Why: the state moves to the new version only once all its files are there; until then the old one is read.
    private suspend fun fetchVersion(
        version: String,
        saved: SavedCoversDto?,
    ): SavedCoversDto {
        versionTriedAt = currentTimestampProvider.getCurrentTimestamp()
        val downloaded = suspendRunCatching {
            downloader
                .downloadVersion(
                    version = version,
                    previous = saved,
                    checkedAt = currentTimestampProvider.getCurrentTimestamp(),
                ).also { library.save(it) }
        }
        // Why: whichever of the two is not the current one goes: the old version, or what came of the new one.
        library.deleteVersionsExcept(downloaded.getOrDefault(saved)?.version)
        return downloaded.getOrThrow()
    }

    private fun SavedCoversDto.isFresh(): Boolean = checkedAt.isWithin(freshFor)

    // Why: a clock set back since then never keeps the covers from being asked for again.
    private fun Long.isWithin(duration: Duration): Boolean {
        val elapsed = (currentTimestampProvider.getCurrentTimestamp() - this).milliseconds
        return elapsed >= Duration.ZERO && elapsed < duration
    }

    private fun SavedCoversDto.has(key: CoverKey): Boolean = when (key.kind) {
        CoverKind.BOOK -> hasBookCovers
        CoverKind.BOOK_HEADER -> key.book in headerBooks
        CoverKind.SERIES -> hasSeriesCovers
    }

    private fun SavedCoversDto.with(key: CoverKey): SavedCoversDto = when (key.kind) {
        CoverKind.BOOK -> copy(hasBookCovers = true)
        CoverKind.BOOK_HEADER -> copy(headerBooks = headerBooks + key.book)
        CoverKind.SERIES -> copy(hasSeriesCovers = true)
    }

    // Why: the covers of a pack come together, and a wide one that isn't there says nothing about the others.
    private fun CoverKey?.toTryKey(): CoverKey? = if (this?.kind ==
        CoverKind.BOOK_HEADER
    ) {
        this
    } else {
        this?.copy(book = "")
    }

    private fun mapVerses(dto: CoverVersesDto): CoverVerses = CoverVerses(
        chapterNumber = dto.chapter,
        startVerse = dto.startVerse,
        endVerse = dto.endVerse,
    )
}
