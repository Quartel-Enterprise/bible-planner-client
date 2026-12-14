package com.quare.bibleplanner.core.episodes.data.repository

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.episodes.data.datasource.EpisodesRemoteDataSource
import com.quare.bibleplanner.core.episodes.data.dto.EpisodeAccessRequestDto
import com.quare.bibleplanner.core.episodes.data.dto.TimelineDto
import com.quare.bibleplanner.core.episodes.data.exception.EpisodeDownloadException
import com.quare.bibleplanner.core.episodes.data.mapper.BookSlugMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeFailureMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeLanguageMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeUrlBuilder
import com.quare.bibleplanner.core.episodes.data.mapper.SeriesMapper
import com.quare.bibleplanner.core.episodes.data.mapper.TimelineMapper
import com.quare.bibleplanner.core.episodes.data.mapper.toEpisodeFileCacheKey
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeImageModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaResultModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesResultModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodesRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.user.domain.usecase.GetAuthenticatedUserId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

internal class EpisodesRepositoryImpl(
    private val remoteDataSource: EpisodesRemoteDataSource,
    private val currentTimestampProvider: CurrentTimestampProvider,
    private val getAuthenticatedUserId: GetAuthenticatedUserId,
    private val bookSlugMapper: BookSlugMapper,
    private val languageMapper: EpisodeLanguageMapper,
    private val seriesMapper: SeriesMapper,
    private val timelineMapper: TimelineMapper,
    private val urlBuilder: EpisodeUrlBuilder,
    private val failureMapper: EpisodeFailureMapper,
    private val json: Json,
) : EpisodesRepository {
    // Why: the published plan changes only when an episode is published, and the server caches it for as long.
    private val seriesLifetime: Duration = 5.minutes

    // Why: a grant is renewed this long before it expires, so a file requested right after never meets an expired one.
    private val grantRenewalMargin: Duration = 10.minutes

    private val mutex = Mutex()

    // Why: two screens asking for the same episode at once share one grant instead of each asking the function.
    private val grantFetchMutex = Mutex()
    private val seriesCache = mutableMapOf<BookId, CachedSeries>()
    private val grants = mutableMapOf<EpisodeGrantKey, EpisodeGrant>()

    override suspend fun fetchSeries(bookId: BookId): EpisodeSeriesResultModel {
        val now = currentTimestampProvider.getCurrentTimestamp()
        mutex
            .withLock { seriesCache[bookId] }
            ?.takeIf { cached -> now - cached.fetchedAtEpochMillis < seriesLifetime.inWholeMilliseconds }
            ?.let { cached -> return cached.result }
        val result: EpisodeSeriesResultModel = suspendRunCatching {
            seriesMapper.toModel(
                bookId = bookId,
                dto = remoteDataSource.fetchSeries(bookSlugMapper.toSlug(bookId)),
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
        // Why: most books have no series, so "not published" is kept as long as a series, not asked for each visit.
        if (result !is EpisodeSeriesResultModel.Failed) {
            mutex.withLock {
                seriesCache[bookId] = CachedSeries(
                    result = result,
                    fetchedAtEpochMillis = now,
                )
            }
        }
        return result
    }

    override suspend fun fetchEpisodeMedia(
        bookId: BookId,
        episode: Int,
        language: Language,
    ): EpisodeMediaResultModel {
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

    private suspend fun loadMedia(key: EpisodeGrantKey): EpisodeMediaModel {
        val grant = fetchGrant(key)
        val languageDirectory = urlBuilder.buildLanguageDirectory(
            baseUrl = grant.baseUrl,
            languageTag = languageMapper.toTag(key.language),
        )
        val timelineDto = json.decodeFromString(
            TimelineDto.serializer(),
            remoteDataSource.downloadText(
                buildFileUrl(
                    directory = languageDirectory,
                    relativePath = TIMELINE_FILE,
                    grant = grant,
                ),
            ),
        )
        val media = timelineDto.media
        val imagesDirectory = urlBuilder.resolve(
            directory = languageDirectory,
            relativePath = media?.images ?: DEFAULT_IMAGES_DIRECTORY,
        )
        val imageFormat = media?.imageFormat ?: DEFAULT_IMAGE_FORMAT
        return EpisodeMediaModel(
            timeline = timelineMapper.toModel(
                dto = timelineDto,
                imageUrl = { image ->
                    buildFileUrl(
                        directory = imagesDirectory,
                        relativePath = "${urlBuilder.encodeFileName(image)}.$imageFormat",
                        grant = grant,
                    )
                },
            ),
            audioUrl = buildFileUrl(
                directory = languageDirectory,
                relativePath = media?.audio ?: DEFAULT_AUDIO_FILE,
                grant = grant,
            ),
            subtitlesUrl = media?.subtitles?.let { subtitles ->
                buildFileUrl(
                    directory = languageDirectory,
                    relativePath = subtitles,
                    grant = grant,
                )
            },
            thumbnail = media?.thumbnail?.let { thumbnail ->
                val url = buildFileUrl(
                    directory = languageDirectory,
                    relativePath = thumbnail,
                    grant = grant,
                )
                EpisodeImageModel(
                    url = url,
                    cacheKey = url.toEpisodeFileCacheKey(),
                )
            },
            expiresAtEpochMillis = grant.expiresAtEpochMillis,
        )
    }

    private suspend fun fetchGrant(key: EpisodeGrantKey): EpisodeGrant = grantFetchMutex.withLock {
        val now = currentTimestampProvider.getCurrentTimestamp()
        mutex
            .withLock { grants[key] }
            ?.takeIf { grant -> grant.expiresAtEpochMillis - now > grantRenewalMargin.inWholeMilliseconds }
            ?.let { grant -> return@withLock grant }
        val response = remoteDataSource.fetchAccess(
            EpisodeAccessRequestDto(
                action = EPISODE_ACTION,
                book = bookSlugMapper.toSlug(key.bookId),
                episode = key.episode,
                language = languageMapper.toTag(key.language),
            ),
        )
        val grant = EpisodeGrant(
            baseUrl = response.baseUrl,
            grant = response.grant,
            expiresAtEpochMillis = Instant.parse(response.expiresAt).toEpochMilliseconds(),
        )
        mutex.withLock { grants[key] = grant }
        grant
    }

    private fun buildFileUrl(
        directory: String,
        relativePath: String,
        grant: EpisodeGrant,
    ): String = urlBuilder.withGrant(
        url = urlBuilder.resolve(
            directory = directory,
            relativePath = relativePath,
        ),
        grant = grant.grant,
    )

    private fun Throwable.isRefusedGrant(): Boolean =
        this is EpisodeDownloadException && (statusCode == UNAUTHORIZED_STATUS || statusCode == FORBIDDEN_STATUS)

    private companion object {
        const val EPISODE_ACTION = "episode"
        const val TIMELINE_FILE = "timeline.json"
        const val DEFAULT_AUDIO_FILE = "audio.m4a"
        const val DEFAULT_IMAGES_DIRECTORY = "../images/"
        const val DEFAULT_IMAGE_FORMAT = "webp"
        const val UNAUTHORIZED_STATUS = 401
        const val FORBIDDEN_STATUS = 403
    }
}
