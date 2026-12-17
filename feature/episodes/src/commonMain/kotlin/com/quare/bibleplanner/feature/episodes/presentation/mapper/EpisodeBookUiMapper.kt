package com.quare.bibleplanner.feature.episodes.presentation.mapper

import com.quare.bibleplanner.core.books.presentation.mapper.BookGroupMapper
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.episodes.domain.model.EpisodeCatalogModel
import com.quare.bibleplanner.feature.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLanguagePicker
import com.quare.bibleplanner.feature.episodes.presentation.helper.SeriesProgressSummarizer
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookGroupUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLocaleModel

// Why: the Episodes tab's rows: every published series with its progress, then the books still coming.
internal class EpisodeBookUiMapper(
    private val bookGroupMapper: BookGroupMapper,
    private val progressSummarizer: SeriesProgressSummarizer,
    private val languagePicker: EpisodeLanguagePicker,
) {
    fun toBooks(
        catalog: EpisodeCatalogModel.Loaded,
        locale: EpisodeLocaleModel,
    ): List<EpisodeBookUiModel> = catalog.series.map { seriesProgress ->
        toBookUiModel(
            seriesProgress = seriesProgress,
            locale = locale,
        )
    } + catalog.comingSoonBookIds.map { bookId ->
        toComingSoonBookUiModel(
            bookId = bookId,
            bookNames = locale.bookNames,
        )
    }

    private fun toBookUiModel(
        seriesProgress: EpisodeSeriesProgressModel,
        locale: EpisodeLocaleModel,
    ): EpisodeBookUiModel {
        val bookId = seriesProgress.series.bookId
        val summary = progressSummarizer.calculateSummary(seriesProgress)
        return EpisodeBookUiModel(
            bookId = bookId,
            name = locale.bookNames[bookId] ?: bookId.name,
            coverUrl = languagePicker.findCoverUrlOrNull(
                series = seriesProgress.series,
                appLanguage = locale.language,
            ),
            listenedCount = summary.listenedCount,
            episodeCount = summary.episodeCount,
            percent = summary.percent,
            isCompleted = summary.isCompleted,
            isComingSoon = false,
        )
    }

    private fun toComingSoonBookUiModel(
        bookId: BookId,
        bookNames: Map<BookId, String>,
    ): EpisodeBookUiModel = EpisodeBookUiModel(
        bookId = bookId,
        name = bookNames[bookId] ?: bookId.name,
        coverUrl = null,
        listenedCount = 0,
        episodeCount = 0,
        percent = 0,
        isCompleted = false,
        isComingSoon = true,
    )

    fun toGroups(books: List<EpisodeBookUiModel>): List<EpisodeBookGroupUiModel> {
        val booksByGroup = books.groupBy { book -> bookGroupMapper.fromBookId(book.bookId) }
        return bookGroupMapper.canonicalGroupOrder.mapNotNull { group ->
            booksByGroup[group]?.let { groupBooks ->
                EpisodeBookGroupUiModel(
                    group = group,
                    books = groupBooks.sortedBy { book -> book.bookId.ordinal },
                )
            }
        }
    }
}
