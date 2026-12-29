package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.books.domain.model.reference.ScriptureReferenceSearch
import com.quare.bibleplanner.core.books.domain.model.reference.passages
import com.quare.bibleplanner.core.books.presentation.search.BookSearch
import com.quare.bibleplanner.core.books.presentation.search.toNoticeOrNull
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadsModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.search.presentation.buildSearchCorrection
import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder
import com.quare.bibleplanner.core.search.presentation.sortByName
import com.quare.bibleplanner.feature.episodes.presentation.mapper.EpisodeRowMapper
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLocaleModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowContextModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSearchEpisodeUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSearchResultModel
import com.quare.bibleplanner.feature.episodes.presentation.model.getBookName

/*
 * Why: the Episodes tab searches as the Books tab does: a reference ("gn 3", "genesis 3:16") points at the episodes
 * that cover its chapter, whichever number they have, and a typo still finds its closest book. It holds the pinned
 * suggestion, so each ViewModel gets its own.
 */
internal class EpisodeCatalogSearcher(
    private val bookSearch: BookSearch,
    private val rowMapper: EpisodeRowMapper,
) {
    // Why: a search result plays or opens its episode; downloading stays on the series screen.
    private val noDownloads = EpisodeDownloadsModel(
        isSupported = false,
        downloads = emptyList(),
        progressByKey = emptyMap(),
    )

    fun pin(bookId: BookId) {
        bookSearch.pin(bookId)
    }

    fun unpin() {
        bookSearch.unpin()
    }

    fun search(
        query: String,
        books: List<EpisodeBookUiModel>,
        isAllowed: (EpisodeBookUiModel) -> Boolean,
        sortOrder: NameSortOrder?,
        series: List<EpisodeSeriesProgressModel>,
        bibleBooks: List<BookDataModel>,
        locale: EpisodeLocaleModel,
        isPro: Boolean,
        session: EpisodePlaybackSessionModel?,
    ): EpisodeSearchResultModel {
        /*
         * Why: names and references are matched against every listed series and the filters apply after, so a name a
         * filter hides finds nothing instead of being "corrected" to a series it shows, as on the Books tab. The kept
         * series come in the order the list shows them, so a correction whose closest series is hidden names the first.
         */
        val allowedBooks = books.filter(isAllowed).sortByName(
            sortOrder = sortOrder,
            nameOf = EpisodeBookUiModel::name,
        )
        if (query.isBlank()) return toResult(allowedBooks)
        val listedNames = books.associate { book -> book.bookId to book.name }
        val result = bookSearch.search(
            query = query,
            names = listedNames,
            books = bibleBooks,
            allNames = locale.bookNames,
        )
        val shownBooks = allowedBooks.filter { book -> book.bookId in result.ids }
        val allowedBookIds = allowedBooks.map(EpisodeBookUiModel::bookId).toSet()
        val searchResult = result.reference?.let { reference ->
            searchReference(
                reference = reference,
                books = shownBooks,
                series = series,
                locale = locale,
                isPro = isPro,
                session = session,
            )
        } ?: toResult(shownBooks)
        return searchResult.copy(
            correction = buildSearchCorrection(
                correction = result.correction,
                typedQuery = query,
                names = result.names,
                shownIds = shownBooks.map(EpisodeBookUiModel::bookId),
                isAllowed = { bookId -> bookId in allowedBookIds },
            ),
        )
    }

    private fun searchReference(
        reference: ScriptureReferenceSearch,
        books: List<EpisodeBookUiModel>,
        series: List<EpisodeSeriesProgressModel>,
        locale: EpisodeLocaleModel,
        isPro: Boolean,
        session: EpisodePlaybackSessionModel?,
    ): EpisodeSearchResultModel {
        val shownBookIds = books.map(EpisodeBookUiModel::bookId).toSet()
        val episodes = reference.passages
            .filter { passage -> passage.bookId in shownBookIds }
            .flatMap { passage ->
                findEpisodes(
                    bookId = passage.bookId,
                    chapterNumber = passage.chapterNumber,
                    series = series,
                    locale = locale,
                    isPro = isPro,
                    session = session,
                )
            }.distinctBy { episode -> episode.bookId to episode.row.number }
        return EpisodeSearchResultModel(
            books = books,
            episodes = episodes,
            // Why: a book the filters hide has no row to explain, so the search says nothing was found instead.
            notice = reference
                .toNoticeOrNull(locale.bookNames)
                ?.takeIf { books.isNotEmpty() },
            correction = null,
            isReference = true,
        )
    }

    // Why: an introduction covers no chapter, so only the episodes whose chapters hold the one asked for are shown.
    private fun findEpisodes(
        bookId: BookId,
        chapterNumber: Int,
        series: List<EpisodeSeriesProgressModel>,
        locale: EpisodeLocaleModel,
        isPro: Boolean,
        session: EpisodePlaybackSessionModel?,
    ): List<EpisodeSearchEpisodeUiModel> {
        val seriesProgress = series.find { candidate -> candidate.series.bookId == bookId } ?: return emptyList()
        val context = EpisodeRowContextModel(
            bookId = bookId,
            progress = seriesProgress.progress,
            appLanguage = locale.language,
            isPro = isPro,
            session = session,
            downloads = noDownloads,
        )
        return seriesProgress.series.episodes
            .filter { episode -> episode.chapters?.contains(chapterNumber) == true }
            .map { episode ->
                EpisodeSearchEpisodeUiModel(
                    bookId = bookId,
                    bookName = locale.getBookName(bookId),
                    row = rowMapper.toRow(
                        episode = episode,
                        context = context,
                    ),
                )
            }
    }

    private fun toResult(books: List<EpisodeBookUiModel>): EpisodeSearchResultModel = EpisodeSearchResultModel(
        books = books,
        episodes = emptyList(),
        notice = null,
        correction = null,
        isReference = false,
    )
}
