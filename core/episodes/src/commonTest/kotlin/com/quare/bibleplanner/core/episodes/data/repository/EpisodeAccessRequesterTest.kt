package com.quare.bibleplanner.core.episodes.data.repository

import com.quare.bibleplanner.core.episodes.data.datasource.EpisodesRemoteDataSource
import com.quare.bibleplanner.core.episodes.data.dto.EpisodeAccessRequestDto
import com.quare.bibleplanner.core.episodes.data.dto.EpisodeAccessResponseDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesDto
import com.quare.bibleplanner.core.episodes.data.mapper.BookSlugMapper
import com.quare.bibleplanner.core.episodes.data.mapper.EpisodeLanguageMapper
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.test.runTest
import kotlinx.io.Sink
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

internal class EpisodeAccessRequesterTest {
    private lateinit var requester: EpisodeAccessRequester
    private lateinit var remoteDataSource: FakeAccessRemoteDataSource

    @BeforeTest
    fun setUp() {
        remoteDataSource = FakeAccessRemoteDataSource(
            response = EpisodeAccessResponseDto(
                baseUrl = "https://media.test/podcasts/exodus/03/v2/",
                grant = "tok",
                expiresAt = "2026-12-07T11:00:00Z",
            ),
        )
        requester = EpisodeAccessRequester(
            remoteDataSource = remoteDataSource,
            bookSlugMapper = BookSlugMapper(),
            languageMapper = EpisodeLanguageMapper(),
        )
    }

    @Test
    fun `GIVEN an episode WHEN requesting a grant THEN asks the function with the book slug and language tag`() =
        runTest {
            // When
            requester.requestGrant(
                bookId = BookId.EXO,
                episode = 3,
                language = Language.SPANISH,
            )

            // Then
            assertEquals(
                listOf(
                    EpisodeAccessRequestDto(
                        action = "episode",
                        book = "exodus",
                        episode = 3,
                        language = "es",
                    ),
                ),
                remoteDataSource.requests,
            )
        }

    @Test
    fun `GIVEN the function answers WHEN requesting a grant THEN returns its folder grant and expiry in millis`() =
        runTest {
            // When
            val grant = requester.requestGrant(
                bookId = BookId.EXO,
                episode = 3,
                language = Language.SPANISH,
            )

            // Then
            assertEquals(
                EpisodeGrant(
                    baseUrl = "https://media.test/podcasts/exodus/03/v2/",
                    grant = "tok",
                    expiresAtEpochMillis = Instant.parse("2026-12-07T11:00:00Z").toEpochMilliseconds(),
                ),
                grant,
            )
        }
}

private class FakeAccessRemoteDataSource(
    private val response: EpisodeAccessResponseDto,
) : EpisodesRemoteDataSource {
    val requests = mutableListOf<EpisodeAccessRequestDto>()

    override suspend fun fetchAccess(request: EpisodeAccessRequestDto): EpisodeAccessResponseDto {
        requests += request
        return response
    }

    override suspend fun fetchCatalog(): List<SeriesDto> = error("unused")

    override suspend fun fetchSeries(book: String): SeriesDto = error("unused")

    override suspend fun downloadText(url: String): String = error("unused")

    override suspend fun downloadFile(
        url: String,
        destination: Sink,
        onBytes: (Long, Long?) -> Unit,
    ): Unit = error("unused")

    override suspend fun downloadResumableFile(
        url: String,
        offset: Long,
        openSink: (Boolean) -> Sink,
        onBytes: (Long, Long?) -> Unit,
    ): Unit = error("unused")
}
