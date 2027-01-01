package com.quare.bibleplanner.android.feature.books.screenshots

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.cover.LocalCoverCompositionStore
import com.quare.bibleplanner.android.designsystem.theme.AppTheme
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.android.feature.books.BooksContent
import com.quare.bibleplanner.android.feature.books.rememberBooksLazyGridStates
import com.quare.bibleplanner.core.books.presentation.model.BookGroup
import com.quare.bibleplanner.core.books.presentation.model.BookVoiceSearchState
import com.quare.bibleplanner.core.books.util.getBookName
import com.quare.bibleplanner.core.covers.presentation.model.BookCoverPresentationModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.theme.ContrastType
import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.feature.books.presentation.model.BookGroupPresentationModel
import com.quare.bibleplanner.feature.books.presentation.model.BookLayoutFormat
import com.quare.bibleplanner.feature.books.presentation.model.BookPresentationModel
import com.quare.bibleplanner.feature.books.presentation.model.BookTestamentFilter
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiState

internal const val BOOKS_SCREENSHOT = "books"

private val pentateuch = listOf(
    SampleBook(
        id = BookId.GEN,
        slug = "genesis",
        totalChapters = 50,
        chaptersRead = 50,
        isFavorite = true,
    ),
    SampleBook(
        id = BookId.EXO,
        slug = "exodus",
        totalChapters = 40,
        chaptersRead = 40,
        isFavorite = false,
    ),
    SampleBook(
        id = BookId.LEV,
        slug = "leviticus",
        totalChapters = 27,
        chaptersRead = 18,
        isFavorite = false,
    ),
    SampleBook(
        id = BookId.NUM,
        slug = "numbers",
        totalChapters = 36,
        chaptersRead = 9,
        isFavorite = false,
    ),
    SampleBook(
        id = BookId.DEU,
        slug = "deuteronomy",
        totalChapters = 34,
        chaptersRead = 0,
        isFavorite = false,
    ),
)
private val historicalBooks = listOf(
    SampleBook(
        id = BookId.JOS,
        slug = "joshua",
        totalChapters = 24,
        chaptersRead = 12,
        isFavorite = true,
    ),
    SampleBook(
        id = BookId.JDG,
        slug = "judges",
        totalChapters = 21,
        chaptersRead = 0,
        isFavorite = false,
    ),
    SampleBook(
        id = BookId.RUT,
        slug = "ruth",
        totalChapters = 4,
        chaptersRead = 4,
        isFavorite = false,
    ),
)
private val sampleCovers = SampleCovers(
    slugs = (pentateuch + historicalBooks).associate { book -> book.id to book.slug },
)

private data class SampleBook(
    val id: BookId,
    val slug: String,
    val totalChapters: Int,
    val chaptersRead: Int,
    val isFavorite: Boolean,
)

/**
 * The native books tab as the Play listing shows it: dark, in the app's colors like the app
 * root draws it, with no tab bar below it.
 */
@Composable
internal fun BooksStoreScreenshotContent() {
    AppTheme(
        theme = Theme.DARK,
        contrastType = ContrastType.Standard,
    ) {
        ExpressiveTheme {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {
                CompositionLocalProvider(LocalCoverCompositionStore provides sampleCovers.store) {
                    val state = sampleBooksUiState()
                    BooksContent(
                        state = state,
                        isScrolled = false,
                        lazyGridState = rememberBooksLazyGridStates().getCurrent(state),
                        transitionScopes = null,
                        isVoiceSearchAvailable = true,
                        hostedTabBarHeight = 0.dp,
                        onEvent = {},
                    )
                }
            }
        }
    }
}

@Composable
private fun sampleBooksUiState(): BooksUiState.Success {
    val pentateuchBooks = pentateuch.map { book -> book.toPresentationModel() }
    val historical = historicalBooks.map { book -> book.toPresentationModel() }
    return BooksUiState.Success(
        books = pentateuchBooks + historical,
        filteredBooks = pentateuchBooks + historical,
        selectedTestamentFilter = BookTestamentFilter.All,
        searchQuery = "",
        highlightQuery = "",
        searchCorrection = null,
        referencePassages = emptyList(),
        referenceNotice = null,
        voiceSearch = BookVoiceSearchState.Hidden,
        microphonePicker = null,
        visibleGroups = listOf(
            BookGroupPresentationModel(
                group = BookGroup.Pentateuch,
                books = pentateuchBooks,
            ),
            BookGroupPresentationModel(
                group = BookGroup.HistoricalBooks,
                books = historical,
            ),
        ),
        filterOptions = emptyList(),
        shouldShowTestamentToggle = true,
        isFilterMenuVisible = false,
        isSortMenuVisible = false,
        isTestamentMenuVisible = false,
        sortOrder = null,
        layoutFormat = BookLayoutFormat.GridMedium,
        areCoverAnimationsEnabled = false,
    )
}

@Composable
private fun SampleBook.toPresentationModel(): BookPresentationModel {
    val progress = chaptersRead.toFloat() / totalChapters
    return BookPresentationModel(
        id = id,
        name = id.getBookName(),
        chapterProgressText = "$chaptersRead / $totalChapters",
        progress = progress,
        // Why: truncated, as BookPresentationMapper writes it, so 18 of 27 reads 66% as in the app.
        percentageText = "${(progress * 100).toInt()}%",
        isCompleted = chaptersRead == totalChapters,
        isFavorite = isFavorite,
        cover = BookCoverPresentationModel(
            readShare = progress,
            isCheckVisible = chaptersRead == totalChapters,
            isFinaleVisible = false,
        ).takeIf { sampleCovers.isPrepared },
    )
}
