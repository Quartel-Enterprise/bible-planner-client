package com.quare.bibleplanner.android.feature.books

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.fold.LocalWindowFold
import com.quare.bibleplanner.android.designsystem.list.createSegmentedListItemShape
import com.quare.bibleplanner.android.designsystem.list.segmentedListGap
import com.quare.bibleplanner.android.designsystem.search.SearchCorrectionSection
import com.quare.bibleplanner.android.designsystem.transition.TransitionScopes
import com.quare.bibleplanner.feature.books.presentation.model.BookGridZoomSource
import com.quare.bibleplanner.feature.books.presentation.model.BookLayoutFormat
import com.quare.bibleplanner.feature.books.presentation.model.BookPresentationModel
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiEvent
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiState

// Why: the same breakpoint and width cap as the shared screen's ResponsiveGrid.
private val wideMinWidth = 600.dp
private val contentMaxWidth = 800.dp
private val listSidePadding = 16.dp
private val listBottomPadding = 16.dp
private val listTopPadding = 4.dp
private val gridSpacing = 8.dp
private val listColumnSpacing = 12.dp
private val groupTopSpacing = 12.dp
private const val BOOKS_CONTENT_TAG = "books_content"
private const val SECTION_TRAVERSAL_STEP = 1000f

@Composable
internal fun BooksContent(
    state: BooksUiState,
    isScrolled: Boolean,
    lazyGridState: LazyGridState,
    transitionScopes: TransitionScopes?,
    isVoiceSearchAvailable: Boolean,
    hostedTabBarHeight: Dp,
    onEvent: (BooksUiEvent) -> Unit,
) {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val fold = LocalWindowFold.current
    val windowWidthPx = LocalWindowInfo.current.containerSize.width
    var screenWidthPx by remember { mutableIntStateOf(0) }
    val foldColumns = remember(
        fold,
        screenWidthPx,
        windowWidthPx,
        density,
        layoutDirection,
    ) {
        createBooksFoldColumns(
            fold = fold,
            screenWidthPx = screenWidthPx,
            windowWidthPx = windowWidthPx,
            density = density,
            layoutDirection = layoutDirection,
        )
    }
    Scaffold(
        modifier = Modifier.onSizeChanged { size -> screenWidthPx = size.width },
        topBar = {
            BooksTopBar(
                state = state,
                isScrolled = isScrolled,
                foldColumns = foldColumns,
                isVoiceSearchAvailable = isVoiceSearchAvailable,
                onEvent = onEvent,
            )
        },
        // Why: BooksTopBar pads for side display cutouts, so the body does too and the books stay aligned under it.
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.union(WindowInsets.displayCutout),
    ) { innerPadding ->
        // Why: the books scroll under the main screen's bar, so the last one clears it while it shows.
        val bottomPadding = innerPadding.calculateBottomPadding() + hostedTabBarHeight
        val bodyStartPadding = innerPadding.calculateStartPadding(layoutDirection)
        val bodyEndPadding = innerPadding.calculateEndPadding(layoutDirection)
        val bodyModifier = Modifier
            .padding(
                start = bodyStartPadding,
                top = innerPadding.calculateTopPadding(),
                end = bodyEndPadding,
            ).fillMaxSize()
        // Why: on a first launch the state is already Success while the books are still being seeded, with none yet.
        val loadedState = (state as? BooksUiState.Success)?.takeIf { it.books.isNotEmpty() }
        if (loadedState == null) {
            Box(
                modifier = bodyModifier.padding(bottom = bottomPadding),
                contentAlignment = Alignment.TopCenter,
            ) {
                BooksSkeleton()
            }
        } else {
            BooksGrid(
                state = loadedState,
                // Why: the columns are measured from the screen's edges, and the body sits inside its side insets.
                foldColumns = foldColumns?.let { columns ->
                    columns.copy(
                        startPadding = (columns.startPadding - bodyStartPadding).coerceAtLeast(0.dp),
                        endPadding = (columns.endPadding - bodyEndPadding).coerceAtLeast(0.dp),
                    )
                },
                lazyGridState = lazyGridState,
                bottomPadding = bottomPadding,
                transitionScopes = transitionScopes,
                onEvent = onEvent,
                modifier = bodyModifier,
            )
        }
    }
}

@Composable
private fun BooksGrid(
    state: BooksUiState.Success,
    foldColumns: BooksFoldColumns?,
    lazyGridState: LazyGridState,
    bottomPadding: Dp,
    transitionScopes: TransitionScopes?,
    onEvent: (BooksUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        val isWide = maxWidth > wideMinWidth
        val columnCount = getBooksColumnCount(
            layoutFormat = state.layoutFormat,
            isWide = isWide,
            foldColumns = foldColumns,
            gridSpacing = gridSpacing,
        )
        val isGrid = state.layoutFormat.isGrid
        val currentOnEvent by rememberUpdatedState(onEvent)
        val centeringPadding = ((maxWidth - maxWidth.coerceAtMost(contentMaxWidth)) / 2).coerceAtLeast(0.dp)
        val columnSpacing = if (isGrid) gridSpacing else listColumnSpacing
        LazyVerticalGrid(
            columns = GridCells.Fixed(columnCount),
            state = lazyGridState,
            // Why: the baseline profile journeys (tools/baseline-profile) find and fling the books list by this tag.
            modifier = Modifier
                .testTag(BOOKS_CONTENT_TAG)
                .fillMaxSize()
                .onGridPinch(isEnabled = isGrid) { zoom ->
                    currentOnEvent(
                        BooksUiEvent.OnGridZoom(
                            zoom = zoom,
                            source = BookGridZoomSource.Pinch,
                        ),
                    )
                },
            /*
             * Why: the bottom inset goes into the content padding instead of around the grid, so the books scroll
             * under the gesture bar edge to edge and the last one still clears it.
             */
            contentPadding = PaddingValues(
                start = foldColumns?.startPadding ?: (listSidePadding + centeringPadding),
                top = listTopPadding,
                end = foldColumns?.endPadding ?: (listSidePadding + centeringPadding),
                bottom = listBottomPadding + bottomPadding,
            ),
            // Why: the middle gap is never narrower than a hinge that takes room.
            horizontalArrangement = Arrangement.spacedBy(maxOf(columnSpacing, foldColumns?.gap ?: 0.dp)),
            verticalArrangement = Arrangement.spacedBy(if (isGrid) gridSpacing else segmentedListGap),
        ) {
            booksGridItems(
                state = state,
                columnCount = columnCount,
                isWide = isWide || foldColumns != null,
                transitionScopes = transitionScopes,
                onEvent = onEvent,
            )
        }
    }
}

private fun LazyGridScope.booksGridItems(
    state: BooksUiState.Success,
    columnCount: Int,
    isWide: Boolean,
    transitionScopes: TransitionScopes?,
    onEvent: (BooksUiEvent) -> Unit,
) {
    if (!state.shouldShowTestamentToggle) {
        val resultsCount = state.filteredBooks.size
        val hasReference = state.referencePassages.isNotEmpty() || state.referenceNotice != null
        if (hasReference) {
            item(
                key = "reference_item",
                span = { GridItemSpan(columnCount) },
            ) {
                BooksReferenceSection(
                    passages = state.referencePassages,
                    notice = state.referenceNotice,
                    onEvent = onEvent,
                    modifier = Modifier.padding(bottom = state.layoutFormat.toTitleSpacing()),
                )
            }
        }
        state.searchCorrection?.let { correction ->
            item(
                key = "search_correction_item",
                span = { GridItemSpan(columnCount) },
            ) {
                SearchCorrectionSection(
                    correction = correction,
                    onSuggestionClick = { suggestion -> onEvent(BooksUiEvent.OnSearchSuggestionClick(suggestion)) },
                    modifier = Modifier.padding(bottom = state.layoutFormat.toTitleSpacing()),
                )
            }
        }
        // Why: the filters may hide the books a reference names while its passages or notice stay, with no empty state.
        if (resultsCount > 0 || !hasReference) {
            item(
                key = "results_header_item",
                span = { GridItemSpan(columnCount) },
            ) {
                if (resultsCount == 0) {
                    BooksEmptyContent()
                } else {
                    BooksSectionTitleText(
                        modifier = Modifier
                            .padding(bottom = state.layoutFormat.toTitleSpacing())
                            .semantics { traversalIndex = getSectionTraversalIndex(sectionIndex = 0) },
                        text = pluralStringResource(R.plurals.books_results_count, resultsCount, resultsCount),
                    )
                }
            }
        }
        bookItems(
            books = state.filteredBooks,
            sectionIndex = 0,
            state = state,
            columnCount = columnCount,
            transitionScopes = transitionScopes,
            onEvent = onEvent,
        )
        return
    }
    item(
        key = "testament_toggle_item",
        span = { GridItemSpan(columnCount) },
    ) {
        BooksToggleRow(
            selectedTestamentFilter = state.selectedTestamentFilter,
            isTestamentMenuVisible = state.isTestamentMenuVisible,
            selectedLayoutFormat = state.layoutFormat,
            isWide = isWide,
            onEvent = onEvent,
        )
    }
    state.visibleGroups.forEachIndexed { sectionIndex, presentationGroup ->
        item(
            key = "header-${presentationGroup.group}",
            span = { GridItemSpan(columnCount) },
        ) {
            BookGroupHeader(
                modifier = Modifier
                    .padding(
                        top = groupTopSpacing + state.layoutFormat.toTitleSpacing(),
                        bottom = state.layoutFormat.toTitleSpacing(),
                    ).semantics { traversalIndex = getSectionTraversalIndex(sectionIndex = sectionIndex) },
                group = presentationGroup.group,
                transitionScopes = transitionScopes,
            )
        }
        bookItems(
            books = presentationGroup.books,
            sectionIndex = sectionIndex,
            state = state,
            columnCount = columnCount,
            transitionScopes = transitionScopes,
            onEvent = onEvent,
        )
    }
}

private fun LazyGridScope.bookItems(
    books: List<BookPresentationModel>,
    sectionIndex: Int,
    state: BooksUiState.Success,
    columnCount: Int,
    transitionScopes: TransitionScopes?,
    onEvent: (BooksUiEvent) -> Unit,
) {
    val sectionTraversalIndex = getSectionTraversalIndex(sectionIndex = sectionIndex)
    if (state.layoutFormat.isGrid) {
        val cardStyle = getBookGridCardStyle(state.layoutFormat)
        items(
            items = books,
            key = { book -> "book-${book.id.name}" },
        ) { book ->
            Box(modifier = Modifier.semantics { traversalIndex = sectionTraversalIndex + 1 }) {
                BookGridItem(
                    book = book,
                    style = cardStyle,
                    searchQuery = state.highlightQuery,
                    transitionScopes = transitionScopes,
                    onEvent = onEvent,
                )
            }
        }
        return
    }
    items(
        items = createBookColumnPlacements(
            books = books,
            columnCount = columnCount,
        ),
        key = { placement -> "book-${placement.book.id.name}" },
    ) { placement ->
        /*
         * Why: the rows are laid out interleaved to draw two columns, so a screen reader and the Tab key are told the
         * reading order instead: down the first column, then down the second.
         */
        Box(
            modifier = Modifier.semantics {
                isTraversalGroup = true
                traversalIndex = sectionTraversalIndex + 1 + placement.readingIndex
            },
        ) {
            BookListItem(
                book = placement.book,
                searchQuery = state.highlightQuery,
                shape = createSegmentedListItemShape(
                    index = placement.indexInColumn,
                    count = placement.columnSize,
                ),
                transitionScopes = transitionScopes,
                onEvent = onEvent,
            )
        }
    }
}

// Why: the gaps around a title are the same in the list, whose rows sit a hair apart, and in the grid.
private fun BookLayoutFormat.toTitleSpacing(): Dp = if (isGrid) {
    0.dp
} else {
    gridSpacing - segmentedListGap
}

// Why: every section's title and books sort after the section before it, whatever order its rows were laid out in.
private fun getSectionTraversalIndex(sectionIndex: Int): Float = (sectionIndex + 1) * SECTION_TRAVERSAL_STEP
