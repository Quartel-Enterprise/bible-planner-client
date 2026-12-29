package com.quare.bibleplanner.feature.episodes.presentation.mapper

import com.quare.bibleplanner.core.books.presentation.mapper.BookGroupMapper
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeCatalogModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.isFree
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.episodes.domain.resolver.SeriesProgressSummarizer
import com.quare.bibleplanner.core.episodes.domain.resolver.isHeard
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookAccess
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookGroupUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLocaleModel
import com.quare.bibleplanner.feature.episodes.presentation.model.getBookName

// Why: the Episodes tab's rows: every published series with its progress, then the books still coming.
internal class EpisodeBookUiMapper(
    private val bookGroupMapper: BookGroupMapper,
    private val progressSummarizer: SeriesProgressSummarizer,
    private val languagePicker: EpisodeLanguagePicker,
) {
    fun toBooks(
        catalog: EpisodeCatalogModel.Loaded,
        locale: EpisodeLocaleModel,
        isPro: Boolean,
    ): List<EpisodeBookUiModel> = catalog.series.map { seriesProgress ->
        toBookUiModel(
            seriesProgress = seriesProgress,
            locale = locale,
            isPro = isPro,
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
        isPro: Boolean,
    ): EpisodeBookUiModel {
        val bookId = seriesProgress.series.bookId
        val summary = progressSummarizer.calculateSummary(seriesProgress)
        return EpisodeBookUiModel(
            bookId = bookId,
            name = locale.getBookName(bookId),
            coverUrl = languagePicker.findCoverUrlOrNull(
                series = seriesProgress.series,
                appLanguage = locale.language,
            ),
            listenedCount = summary.listenedCount,
            episodeCount = summary.episodeCount,
            percent = summary.percent,
            isCompleted = summary.isCompleted,
            isComingSoon = false,
            unstartedAccess = getAccess(
                seriesProgress = seriesProgress,
                isPro = isPro,
            ).takeUnless { seriesProgress.isHeard() },
        )
    }

    private fun getAccess(
        seriesProgress: EpisodeSeriesProgressModel,
        isPro: Boolean,
    ): EpisodeBookAccess = when {
        isPro -> EpisodeBookAccess.INCLUDED
        seriesProgress.series.episodes.any { episode -> episode.isFree } -> EpisodeBookAccess.FREE_INTRODUCTION
        else -> EpisodeBookAccess.PRO
    }

    private fun toComingSoonBookUiModel(
        bookId: BookId,
        bookNames: Map<BookId, String>,
    ): EpisodeBookUiModel = EpisodeBookUiModel(
        bookId = bookId,
        name = bookNames.getBookName(bookId),
        coverUrl = null,
        listenedCount = 0,
        episodeCount = 0,
        percent = 0,
        isCompleted = false,
        isComingSoon = true,
        unstartedAccess = null,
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
