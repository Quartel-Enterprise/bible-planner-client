package com.quare.bibleplanner.core.episodes.data.repository

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodeCatalogStore
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodeOfflineSource
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodeSeriesFetcher
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodesRemoteDataSource
import com.quare.bibleplanner.core.episodes.data.dto.SeriesDto
import com.quare.bibleplanner.core.episodes.data.dto.TimelineDto
import com.quare.bibleplanner.core.episodes.data.exception.EpisodeDownloadException
import com.quare.bibleplanner.core.episodes.data.mapper.BookSlugMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeFailureMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeLanguageMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeMediaBuilder
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeUrlBuilder
import com.quare.bibleplanner.core.episodes.data.mapper.SeriesMapper
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeCatalogResultModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeImageModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaResultModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesResultModel
import com.quare.bibleplanner.core.episodes.domain.model.isFreeEpisodeNumber
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodesRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.prostatus.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.core.user.domain.usecase.GetAuthenticatedUserId
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

internal class EpisodesRepositoryImpl(
    private val remoteDataSource: EpisodesRemoteDataSource,
    private val seriesFetcher: EpisodeSeriesFetcher,
    private val accessRequester: EpisodeAccessRequester,
    private val offlineSource: EpisodeOfflineSource,
    private val catalogStore: EpisodeCatalogStore,
    private val applicationScope: ApplicationScope,
    private val currentTimestampProvider: CurrentTimestampProvider,
    private val getAuthenticatedUserId: GetAuthenticatedUserId,
    private val observeIsProUser: ObserveIsProUser,
    private val bookSlugMapper: BookSlugMapper,
    private val languageMapper: EpisodeLanguageMapper,
    private val seriesMapper: SeriesMapper,
    private val mediaBuilder: EpisodeMediaBuilder,
    private val urlBuilder: EpisodeUrlBuilder,
    private val failureMapper: EpisodeFailureMapper,
    private val json: Json,
) : EpisodesRepository {
    // Why: the published plan changes only when an episode is published, and the server caches it for as long.
    private val seriesLifetime: Duration = 5.minutes

    // Why: a grant is renewed this long before it expires, so a file requested right after never meets an expired one.
    private val grantRenewalMargin: Duration = 10.minutes

    private val failuresSkippingBookCall = setOf(
        EpisodeFailureModel.NO_CONNECTION,
        EpisodeFailureModel.NO_ANSWER,
        EpisodeFailureModel.SLOW_NETWORK,
        EpisodeFailureModel.CAPTIVE_PORTAL,
        EpisodeFailureModel.WRONG_CLOCK,
        EpisodeFailureModel.APP_CHECK_REJECTED,
    )

    private val mutex = Mutex()

    // Why: two screens asking for the same episode at once share one grant instead of each asking the function.
    private val grantFetchMutex = Mutex()
    private val catalogFetchMutex = Mutex()
    private val seriesCache = mutableMapOf<BookId, CachedResult<EpisodeSeriesResultModel>>()
    private var catalogCache: CachedResult<EpisodeCatalogResultModel.Success>? = null
    private val grants = mutableMapOf<EpisodeGrantKey, EpisodeGrant>()

    override suspend fun fetchCatalog(): EpisodeCatalogResultModel = loadPublishedCatalog().getOrElse { throwable ->
        EpisodeCatalogResultModel.Failed(
            failure = failureMapper.toFailure(throwable),
            offlineSeries = findAllOfflineSeries(),
        )
    }

    // Why: the tab, a book's page and the player asking at once share one catalog call instead of each making one.
    private suspend fun loadPublishedCatalog(): Result<EpisodeCatalogResultModel.Success> {
        findFreshCatalogOrNull()?.let { cached -> return Result.success(cached) }
        return catalogFetchMutex.withLock { fetchPublishedCatalog() }
    }

    private suspend fun findFreshCatalogOrNull(): EpisodeCatalogResultModel.Success? {
        val now = currentTimestampProvider.getCurrentTimestamp()
        return mutex
            .withLock { catalogCache }
            ?.takeIf { cached -> cached.isFresh(now, seriesLifetime) }
            ?.result
    }

    // Why: a mapping failure becomes a failed catalog, as a failed call does, instead of reaching the screen.
    private suspend fun fetchPublishedCatalog(): Result<EpisodeCatalogResultModel.Success> = suspendRunCatching {
        // Why: a caller that waited for another's call reads the catalog it brought instead of asking again.
        findFreshCatalogOrNull() ?: storeCatalog(
            dtos = remoteDataSource.fetchCatalog(),
            now = currentTimestampProvider.getCurrentTimestamp(),
        )
    }

    private suspend fun storeCatalog(
        dtos: List<SeriesDto>,
        now: Long,
    ): EpisodeCatalogResultModel.Success {
        val dtosByBookId = dtos
            .mapNotNull { dto -> bookSlugMapper.fromSlug(dto.book)?.let { bookId -> bookId to dto } }
            .toMap()
        // Why: stored under the slug playing and downloading look it up by, whatever case the server wrote.
        dtosByBookId.forEach { (bookId, dto) ->
            seriesFetcher.store(
                bookSlug = bookSlugMapper.toSlug(bookId),
                series = dto,
            )
        }
        val seriesByBookId = dtosByBookId.mapValues { (bookId, dto) ->
            seriesMapper.toModel(
                bookId = bookId,
                dto = dto,
            )
        }
        val result = EpisodeCatalogResultModel.Success(BookId.entries.mapNotNull(seriesByBookId::get))
        // Why: a book's screen opened from the catalog reads its series, or its absence, without asking again.
        mutex.withLock {
            catalogCache = CachedResult(
                result = result,
                fetchedAtEpochMillis = now,
            )
            BookId.entries.forEach { bookId ->
                seriesCache[bookId] = CachedResult(
                    result = seriesByBookId[bookId]?.let(EpisodeSeriesResultModel::Success)
                        ?: EpisodeSeriesResultModel.NotPublished,
                    fetchedAtEpochMillis = now,
                )
            }
        }
        // Why: whoever waits for the catalog doesn't wait for the disk.
        applicationScope.launch { catalogStore.save(dtos) }
        return result
    }

    override suspend fun findSavedSeriesOrNull(bookId: BookId): EpisodeSeriesResultModel? {
        mutex.withLock { seriesCache[bookId] }?.let { cached -> return cached.result }
        val catalog = catalogStore.findOrNull() ?: return null
        val dto = catalog.find { series -> bookSlugMapper.fromSlug(series.book) == bookId }
            ?: return EpisodeSeriesResultModel.NotPublished
        return suspendRunCatching {
            EpisodeSeriesResultModel.Success(
                seriesMapper.toModel(
                    bookId = bookId,
                    dto = dto,
                ),
            )
        }.getOrNull()
    }

    override suspend fun fetchSeries(bookId: BookId): EpisodeSeriesResultModel {
        val result = fetchPublishedSeries(bookId)
        if (result !is EpisodeSeriesResultModel.Failed) return result
        // Why: a book with downloads keeps the series it was downloaded with, so it opens offline too.
        return findOfflineSeriesOrNull(bookId) ?: result
    }

    override suspend fun fetchPublishedSeries(bookId: BookId): EpisodeSeriesResultModel {
        val now = currentTimestampProvider.getCurrentTimestamp()
        mutex
            .withLock { seriesCache[bookId] }
            ?.takeIf { cached -> cached.isFresh(now, seriesLifetime) }
            ?.let { cached -> return cached.result }
        // Why: one catalog call answers every book, so browsing books doesn't ask the function once per book.
        val catalogFailure = loadPublishedCatalog().fold(
            onSuccess = {
                mutex.withLock { seriesCache[bookId] }?.let { cached -> return cached.result }
                null
            },
            onFailure = { throwable -> failureMapper.toFailure(throwable) },
        )
        /*
         * Why: with no connection, or with App Check refusing the app, the book's own call would fail the same way, so
         * it isn't made.
         */
        val result: EpisodeSeriesResultModel = if (catalogFailure != null &&
            catalogFailure in failuresSkippingBookCall
        ) {
            EpisodeSeriesResultModel.Failed(catalogFailure)
        } else {
            fetchBookSeries(bookId)
        }
        // Why: most books have no series, so "not published" is kept as long as a series, not asked for each visit.
        if (result !is EpisodeSeriesResultModel.Failed) {
            mutex.withLock {
                seriesCache[bookId] = CachedResult(
                    result = result,
                    fetchedAtEpochMillis = now,
                )
            }
        }
        return result
    }

    private suspend fun fetchBookSeries(bookId: BookId): EpisodeSeriesResultModel = suspendRunCatching {
        seriesMapper.toModel(
            bookId = bookId,
            dto = seriesFetcher.fetchSeries(bookSlugMapper.toSlug(bookId)),
        )
    }.fold(
        onSuccess = EpisodeSeriesResultModel::Success,
        onFailure = { throwable ->
            val failure = failureMapper.toFailure(throwable)
            if (failure == EpisodeFailureModel.NOT_FOUND) {
                EpisodeSeriesResultModel.NotPublished
            } else {
                EpisodeSeriesResultModel.Failed(failure)
            }
        },
    )

    // Why: read side by side, so the tab offline doesn't wait on 66 reads one after another.
    private suspend fun findAllOfflineSeries(): List<EpisodeSeriesModel> = coroutineScope {
        BookId.entries
            .map { bookId -> async { findOfflineSeriesOrNull(bookId)?.series } }
            .awaitAll()
            .filterNotNull()
    }

    override suspend fun fetchEpisodeMedia(
        bookId: BookId,
        episode: Int,
        language: Language,
    ): EpisodeMediaResultModel {
        findDownloadedMediaOrNull(
            bookId = bookId,
            episode = episode,
            language = language,
        )?.let { media ->
            // Why: a download of a Pro episode plays only with Pro, as the app last knew it, as streaming it does.
            val isAllowed = isFreeEpisodeNumber(episode) || observeIsProUser().first()
            if (isAllowed) return EpisodeMediaResultModel.Success(media)
            val failure = if (getAuthenticatedUserId() == null) {
                EpisodeFailureModel.LOGIN_REQUIRED
            } else {
                EpisodeFailureModel.PRO_REQUIRED
            }
            return EpisodeMediaResultModel.Failed(failure)
        }
        val key = EpisodeGrantKey(
            userId = getAuthenticatedUserId(),
            bookId = bookId,
            episode = episode,
            language = language,
        )
        val firstAttempt = suspendRunCatching { loadMedia(key) }
        // Why: a grant the Worker refuses (a rotated secret, a clock far off) is dropped and asked for again once.
        val result = if (firstAttempt.exceptionOrNull()?.isRefusedGrant() == true) {
            mutex.withLock { grants.remove(key) }
            suspendRunCatching { loadMedia(key) }
        } else {
            firstAttempt
        }
        return result.fold(
            onSuccess = EpisodeMediaResultModel::Success,
            onFailure = { throwable -> EpisodeMediaResultModel.Failed(failureMapper.toFailure(throwable)) },
        )
    }

    override suspend fun discardDownloadedMedia(
        bookId: BookId,
        episode: Int,
        language: Language,
    ) {
        suspendRunCatching {
            offlineSource.discardMedia(
                bookId = bookId,
                episode = episode,
                language = language,
            )
        }.onFailure { throwable -> Logger.w(throwable) { "Could not drop the unreadable downloaded episode" } }
    }

    /*
     * Why: a download that can't be read (a disk error) streams instead of failing the episode, and one of a version
     * the server replaced streams the new one while the old stays until the person downloads it again.
     */
    private suspend fun findDownloadedMediaOrNull(
        bookId: BookId,
        episode: Int,
        language: Language,
    ): EpisodeMediaModel? = suspendRunCatching {
        offlineSource.findMediaOrNull(
            bookId = bookId,
            episode = episode,
            language = language,
            fetchPublishedVersion = {
                suspendRunCatching {
                    seriesFetcher
                        .fetchSeries(bookSlugMapper.toSlug(bookId))
                        .episodes
                        .find { published -> published.number == episode }
                        ?.version
                }.getOrNull()
            },
        )
    }.onFailure { throwable -> Logger.w(throwable) { "Could not read the downloaded episode, streaming it" } }
        .getOrNull()

    private suspend fun loadMedia(key: EpisodeGrantKey): EpisodeMediaModel = coroutineScope {
        // Why: read beside the grant and the timeline, so the saved plan's disk read adds nothing to the wait.
        val drawing = async { findDrawingOrNull(key) }
        val grant = fetchGrant(key)
        val languageDirectory = urlBuilder.buildLanguageDirectory(
            baseUrl = grant.baseUrl,
            languageTag = languageMapper.toTag(key.language),
        )
        val signUrl: (String) -> String = { url ->
            urlBuilder.withGrant(
                url = url,
                grant = grant.grant,
            )
        }
        val timelineDto = json.decodeFromString(
            TimelineDto.serializer(),
            remoteDataSource.downloadText(
                signUrl(
                    urlBuilder.resolve(
                        directory = languageDirectory,
                        relativePath = TIMELINE_FILE,
                    ),
                ),
            ),
        )
        val media = mediaBuilder.build(
            dto = timelineDto,
            languageDirectory = languageDirectory,
            expiresAtEpochMillis = grant.expiresAtEpochMillis,
            audioFilePath = null,
            signUrl = signUrl,
        )
        // Why: the system player shows the drawing the lists do; without one, the painted thumbnail the timeline names.
        media.copy(thumbnail = drawing.await() ?: media.thumbnail)
    }

    // Why: read from what the device already has, so an episode never waits on the published plan to play.
    private suspend fun findDrawingOrNull(key: EpisodeGrantKey): EpisodeImageModel? {
        val result = findSavedSeriesOrNull(key.bookId) as? EpisodeSeriesResultModel.Success
        return result
            ?.series
            ?.episodes
            ?.find { episode -> episode.number == key.episode }
            ?.drawingUrl
            ?.let { url ->
                EpisodeImageModel(
                    url = url,
                    cacheKey = url,
                )
            }
    }

    private suspend fun findOfflineSeriesOrNull(bookId: BookId): EpisodeSeriesResultModel.Success? =
        suspendRunCatching {
            offlineSource.findSeriesOrNull(bookSlugMapper.toSlug(bookId))?.let { dto ->
                EpisodeSeriesResultModel.Success(
                    seriesMapper.toModel(
                        bookId = bookId,
                        dto = dto,
                    ),
                )
            }
        }.getOrNull()

    private suspend fun fetchGrant(key: EpisodeGrantKey): EpisodeGrant = grantFetchMutex.withLock {
        val now = currentTimestampProvider.getCurrentTimestamp()
        mutex
            .withLock { grants[key] }
            ?.takeIf { grant -> grant.expiresAtEpochMillis - now > grantRenewalMargin.inWholeMilliseconds }
            ?.let { grant -> return@withLock grant }
        val grant = accessRequester.requestGrant(
            bookId = key.bookId,
            episode = key.episode,
            language = key.language,
        )
        mutex.withLock { grants[key] = grant }
        grant
    }

    private fun Throwable.isRefusedGrant(): Boolean =
        this is EpisodeDownloadException && (statusCode == UNAUTHORIZED_STATUS || statusCode == FORBIDDEN_STATUS)

    private companion object {
        const val TIMELINE_FILE = "timeline.json"
        const val UNAUTHORIZED_STATUS = 401
        const val FORBIDDEN_STATUS = 403
    }
}
