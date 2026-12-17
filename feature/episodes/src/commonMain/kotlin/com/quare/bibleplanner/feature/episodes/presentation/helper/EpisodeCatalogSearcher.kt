package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.books.domain.model.reference.ScriptureReferenceSearch
import com.quare.bibleplanner.core.books.domain.usecase.FindScripturePassages
import com.quare.bibleplanner.core.books.presentation.search.BookNameSearch
import com.quare.bibleplanner.core.books.presentation.search.createSearchCorrection
import com.quare.bibleplanner.core.books.presentation.search.toNoticeOrNull
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadsModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder
import com.quare.bibleplanner.core.search.presentation.sortByName
import com.quare.bibleplanner.feature.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.feature.episodes.presentation.mapper.EpisodeRowMapper
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLocaleModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowContextModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSearchEpisodeUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSearchResultModel

/*
 * Why: the Episodes tab searches as the Books tab does: a reference ("gn 3", "genesis 3:16") points at the episodes
 * that cover its chapter, whichever number they have, and a typo still finds its closest book. It holds the pinned
 * suggestion, so each ViewModel gets its own.
 */
internal class EpisodeCatalogSearcher(
    private val nameSearch: BookNameSearch,
    private val findScripturePassages: FindScripturePassages,
    private val rowMapper: EpisodeRowMapper,
) {
    // Why: a search result plays or opens its episode; downloading stays on the series screen.
    private val noDownloads = EpisodeDownloadsModel(
        isSupported = false,
        downloads = emptyList(),
        progressByKey = emptyMap(),
    )

    fun pin(bookId: BookId) {
        nameSearch.pin(bookId)
    }

    fun unpin() {
        nameSearch.unpin()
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
        val reference = findScripturePassages(
            query = query,
            // Why: only the books the tab lists, so a reference never points at a book with no row.
            books = bibleBooks.filter { book -> book.id in listedNames },
            bookNames = listedNames,
        )
        if (reference != null) {
            return searchReference(
                reference = reference,
                books = allowedBooks,
                series = series,
                locale = locale,
                isPro = isPro,
                session = session,
            )
        }
        val result = nameSearch.search(
            query = query,
            names = listedNames,
        )
        val shownBooks = allowedBooks.filter { book -> book.bookId in result.ids }
        val allowedBookIds = allowedBooks.map(EpisodeBookUiModel::bookId).toSet()
        return toResult(shownBooks).copy(
            correction = createSearchCorrection(
                correction = result.correction,
                typedQuery = query,
                bookNames = listedNames,
                shownBookIds = shownBooks.map(EpisodeBookUiModel::bookId),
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
        val bookIds = when (reference) {
            is ScriptureReferenceSearch.Passages -> reference.passages.map { passage -> passage.bookId }.toSet()
            is ScriptureReferenceSearch.ChapterNotFound -> setOf(reference.bookId)
            is ScriptureReferenceSearch.VerseNotFound -> setOf(reference.bookId)
        }
        val shownBookIds = books.map(EpisodeBookUiModel::bookId).toSet()
        val episodes = (reference as? ScriptureReferenceSearch.Passages)
            ?.passages
            .orEmpty()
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
            books = books.filter { book -> book.bookId in bookIds },
            episodes = episodes,
            // Why: a book the filters hide has no row to explain, so the search says nothing was found instead.
            notice = reference
                .toNoticeOrNull(locale.bookNames)
                ?.takeIf { bookIds.any { bookId -> bookId in shownBookIds } },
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
                    bookName = locale.bookNames[bookId] ?: bookId.name,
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
