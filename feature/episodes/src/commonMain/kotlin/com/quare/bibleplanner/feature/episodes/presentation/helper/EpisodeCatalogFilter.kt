package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.books.presentation.mapper.BookGroupMapper
import com.quare.bibleplanner.core.books.presentation.model.BookTestament
import com.quare.bibleplanner.core.search.presentation.model.FilterOptionModel
import com.quare.bibleplanner.feature.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeDownloadedBooksModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeFilterType

/*
 * Why: which series the Episodes tab's filters keep. A book still coming has no progress and nothing to download,
 * so only a testament keeps it; a series counts as started once any of its episodes was heard, even in part.
 */
internal class EpisodeCatalogFilter(
    private val bookGroupMapper: BookGroupMapper,
) {
    fun filter(
        books: List<EpisodeBookUiModel>,
        series: List<EpisodeSeriesProgressModel>,
        activeFilters: Set<EpisodeFilterType>,
        downloaded: EpisodeDownloadedBooksModel,
    ): List<EpisodeBookUiModel> = books.filter(
        createPredicate(
            series = series,
            activeFilters = activeFilters,
            downloaded = downloaded,
        ),
    )

    fun createPredicate(
        series: List<EpisodeSeriesProgressModel>,
        activeFilters: Set<EpisodeFilterType>,
        downloaded: EpisodeDownloadedBooksModel,
    ): (EpisodeBookUiModel) -> Boolean {
        if (activeFilters.isEmpty()) return { true }
        val startedBookIds = series
            .filter(::isStarted)
            .map { seriesProgress -> seriesProgress.series.bookId }
            .toSet()
        return { book ->
            activeFilters.all { filterType ->
                book.matches(
                    filterType = filterType,
                    isStarted = book.bookId in startedBookIds,
                    downloaded = downloaded,
                )
            }
        }
    }

    // Why: Downloaded is offered only where episodes can be downloaded.
    fun toOptions(
        activeFilters: Set<EpisodeFilterType>,
        downloaded: EpisodeDownloadedBooksModel,
    ): List<FilterOptionModel<EpisodeFilterType>> = EpisodeFilterType.entries
        .filter { filterType -> filterType != EpisodeFilterType.Downloaded || downloaded.isSupported }
        .map { filterType ->
            FilterOptionModel(
                type = filterType,
                isSelected = filterType in activeFilters,
            )
        }

    private fun EpisodeBookUiModel.matches(
        filterType: EpisodeFilterType,
        isStarted: Boolean,
        downloaded: EpisodeDownloadedBooksModel,
    ): Boolean = when (filterType) {
        EpisodeFilterType.OldTestament -> testament == BookTestament.OldTestament
        EpisodeFilterType.NewTestament -> testament == BookTestament.NewTestament
        EpisodeFilterType.NotStarted -> !isComingSoon && !isStarted
        EpisodeFilterType.InProgress -> !isComingSoon && isStarted && !isCompleted
        EpisodeFilterType.Completed -> !isComingSoon && isCompleted
        EpisodeFilterType.Downloaded -> !isComingSoon && bookId in downloaded.bookIds
    }

    private val EpisodeBookUiModel.testament: BookTestament
        get() = bookGroupMapper.fromBookId(bookId).testament

    private fun isStarted(seriesProgress: EpisodeSeriesProgressModel): Boolean {
        val publishedNumbers = seriesProgress.series.episodes
            .map { episode -> episode.number }
            .toSet()
        return seriesProgress.progress.any { progress ->
            progress.episode in publishedNumbers && (progress.isFinished || progress.positionSeconds > 0)
        }
    }
}
