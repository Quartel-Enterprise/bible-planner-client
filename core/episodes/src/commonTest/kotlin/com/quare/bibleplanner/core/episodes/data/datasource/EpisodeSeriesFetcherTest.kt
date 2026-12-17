package com.quare.bibleplanner.core.episodes.data.datasource

import com.quare.bibleplanner.core.episodes.data.dto.EpisodeAccessRequestDto
import com.quare.bibleplanner.core.episodes.data.dto.EpisodeAccessResponseDto
import com.quare.bibleplanner.core.episodes.data.dto.SeriesDto
import kotlinx.coroutines.test.runTest
import kotlinx.io.Sink
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes

internal class EpisodeSeriesFetcherTest {
    private var now = 0L
    private lateinit var requestedBooks: MutableList<String>
    private lateinit var fetcher: EpisodeSeriesFetcher

    @BeforeTest
    fun setUp() {
        now = 0L
        requestedBooks = mutableListOf()
        val requested = requestedBooks
        fetcher = EpisodeSeriesFetcher(
            remoteDataSource = object : EpisodesRemoteDataSource {
                override suspend fun fetchCatalog(): List<SeriesDto> = error("unused")

                override suspend fun fetchSeries(book: String): SeriesDto {
                    requested += book
                    return SeriesDto(
                        book = book,
                        parts = emptyList(),
                        episodeCount = requested.size,
                        episodes = emptyList(),
                        cover = null,
                    )
                }

                override suspend fun fetchAccess(request: EpisodeAccessRequestDto): EpisodeAccessResponseDto =
                    error("unused")

                override suspend fun downloadText(url: String): String = error("unused")

                override suspend fun downloadFile(
                    url: String,
                    destination: Sink,
                    onBytes: (Long, Long?) -> Unit,
                ) = error("unused")

                override suspend fun downloadResumableFile(
                    url: String,
                    offset: Long,
                    openSink: (Boolean) -> Sink,
                    onBytes: (Long, Long?) -> Unit,
                ) = error("unused")
            },
            currentTimestampProvider = { now },
        )
    }

    @Test
    fun `GIVEN a series fetched a moment ago WHEN fetching it again THEN answers the same copy without asking`() =
        runTest {
            // Given
            val first = fetcher.fetchSeries("genesis")
            now += 4.minutes.inWholeMilliseconds

            // When
            val second = fetcher.fetchSeries("genesis")

            // Then
            assertEquals(first, second)
            assertEquals(listOf("genesis"), requestedBooks)
        }

    @Test
    fun `GIVEN a series fetched over five minutes ago WHEN fetching it again THEN asks the server again`() = runTest {
        // Given
        fetcher.fetchSeries("genesis")
        now += 6.minutes.inWholeMilliseconds

        // When
        val second = fetcher.fetchSeries("genesis")

        // Then
        assertEquals(2, second.episodeCount)
        assertEquals(
            listOf(
                "genesis",
                "genesis",
            ),
            requestedBooks,
        )
    }

    @Test
    fun `GIVEN two books WHEN fetching each THEN keeps a copy of each`() = runTest {
        // Given
        fetcher.fetchSeries("genesis")

        // When
        fetcher.fetchSeries("exodus")
        fetcher.fetchSeries("genesis")

        // Then
        assertEquals(
            listOf(
                "genesis",
                "exodus",
            ),
            requestedBooks,
        )
    }

    @Test
    fun `GIVEN a series stored from the catalog WHEN fetching it THEN answers it without asking`() = runTest {
        // Given
        val stored = SeriesDto(
            book = "exodus",
            parts = emptyList(),
            episodeCount = 13,
            episodes = emptyList(),
            cover = null,
        )
        fetcher.store(
            bookSlug = "exodus",
            series = stored,
        )

        // When
        val result = fetcher.fetchSeries("exodus")

        // Then
        assertEquals(stored, result)
        assertEquals(emptyList(), requestedBooks)
    }
}
