package com.quare.bibleplanner.core.episodes.data.datasource

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.episodes.data.dto.SeriesDto
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

// Why: the series screen, playing and downloading all read the published plan, so they share one copy of it.
internal class EpisodeSeriesFetcher(
    private val remoteDataSource: EpisodesRemoteDataSource,
    private val currentTimestampProvider: CurrentTimestampProvider,
) {
    // Why: the published plan changes only when an episode is published, and the server caches it for as long.
    private val seriesLifetime: Duration = 5.minutes
    private val mutex = Mutex()
    private val cache = mutableMapOf<String, Pair<SeriesDto, Long>>()

    suspend fun fetchSeries(bookSlug: String): SeriesDto {
        val now = currentTimestampProvider.getCurrentTimestamp()
        mutex
            .withLock { cache[bookSlug] }
            ?.takeIf { (_, fetchedAt) -> now - fetchedAt < seriesLifetime.inWholeMilliseconds }
            ?.let { (series, _) -> return series }
        val series = remoteDataSource.fetchSeries(bookSlug)
        store(
            bookSlug = bookSlug,
            series = series,
        )
        return series
    }

    // Why: the catalog brings every published series at once, which playing and downloading then read from here.
    suspend fun store(
        bookSlug: String,
        series: SeriesDto,
    ) {
        val now = currentTimestampProvider.getCurrentTimestamp()
        mutex.withLock { cache[bookSlug] = series to now }
    }
}
