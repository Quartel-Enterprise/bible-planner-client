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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.cover.rememberAreCoversMoving
import com.quare.bibleplanner.android.designsystem.fold.FoldListColumns
import com.quare.bibleplanner.android.designsystem.fold.foldListColumnSpacing
import com.quare.bibleplanner.android.designsystem.fold.foldListSidePadding
import com.quare.bibleplanner.android.designsystem.fold.rememberFoldListColumns
import com.quare.bibleplanner.android.designsystem.fold.toArrangement
import com.quare.bibleplanner.android.designsystem.fold.toInsideInsets
import com.quare.bibleplanner.android.designsystem.list.columnRowTraversal
import com.quare.bibleplanner.android.designsystem.list.columnSectionItemTraversal
import com.quare.bibleplanner.android.designsystem.list.columnSectionTitleTraversal
import com.quare.bibleplanner.android.designsystem.list.createColumnPlacements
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
private val listBottomPadding = 16.dp
private val listTopPadding = 4.dp
private val gridSpacing = 8.dp
private val groupTopSpacing = 12.dp
private const val BOOKS_CONTENT_TAG = "books_content"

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
    val layoutDirection = LocalLayoutDirection.current
    // Why: the screen's width is known on the first frame, so the list never opens in one layout to change to the other.
    BoxWithConstraints {
        val foldColumns = rememberFoldListColumns(constraints.maxWidth)
        Scaffold(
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
                    foldColumns = foldColumns?.toInsideInsets(
                        startInset = bodyStartPadding,
                        endInset = bodyEndPadding,
                    ),
                    lazyGridState = lazyGridState,
                    bottomPadding = bottomPadding,
                    transitionScopes = transitionScopes,
                    onEvent = onEvent,
                    modifier = bodyModifier,
                )
            }
        }
    }
}

@Composable
private fun BooksGrid(
    state: BooksUiState.Success,
    foldColumns: FoldListColumns?,
    lazyGridState: LazyGridState,
    bottomPadding: Dp,
    transitionScopes: TransitionScopes?,
    onEvent: (BooksUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        val isWide = maxWidth > wideMinWidth
        val fontScale = LocalDensity.current.fontScale
        val columnCount = getBooksColumnCount(
            layoutFormat = state.layoutFormat,
            isWide = isWide,
            foldColumns = foldColumns,
            contentWidth = maxWidth.coerceAtMost(contentMaxWidth) - foldListSidePadding * 2,
            gridSpacing = gridSpacing,
            fontScale = fontScale,
        )
        val isGrid = state.layoutFormat.isGrid
        val currentOnEvent by rememberUpdatedState(onEvent)
        val centeringPadding = ((maxWidth - maxWidth.coerceAtMost(contentMaxWidth)) / 2).coerceAtLeast(0.dp)
        // Why: in the densest grid the drawings are too small for their movement to be worth its cost.
        val areCoversMoving = rememberAreCoversMoving(state.areCoverAnimationsEnabled) &&
            state.layoutFormat != BookLayoutFormat.GridDense
        val columnSpacing = if (isGrid) gridSpacing else foldListColumnSpacing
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
                start = foldColumns?.startPadding ?: (foldListSidePadding + centeringPadding),
                top = listTopPadding,
                end = foldColumns?.endPadding ?: (foldListSidePadding + centeringPadding),
                bottom = listBottomPadding + bottomPadding,
            ),
            horizontalArrangement = foldColumns.toArrangement(columnSpacing),
            verticalArrangement = Arrangement.spacedBy(if (isGrid) gridSpacing else segmentedListGap),
        ) {
            booksGridItems(
                state = state,
                columnCount = columnCount,
                isWide = isWide || foldColumns != null,
                areCoversMoving = areCoversMoving,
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
    areCoversMoving: Boolean,
    transitionScopes: TransitionScopes?,
    onEvent: (BooksUiEvent) -> Unit,
) {
    if (!state.shouldShowTestamentToggle) {
        val resultsCount = state.filteredBooks.size
        val hasReference = state.referencePassages.isNotEmpty() || state.referenceNotice != null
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
                            .columnSectionTitleTraversal(sectionIndex = 0),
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
            areCoversMoving = areCoversMoving,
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
                    ).columnSectionTitleTraversal(sectionIndex),
                group = presentationGroup.group,
                transitionScopes = transitionScopes,
            )
        }
        bookItems(
            books = presentationGroup.books,
            sectionIndex = sectionIndex,
            state = state,
            columnCount = columnCount,
            areCoversMoving = areCoversMoving,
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
    areCoversMoving: Boolean,
    transitionScopes: TransitionScopes?,
    onEvent: (BooksUiEvent) -> Unit,
) {
    if (state.layoutFormat.isGrid) {
        items(
            items = books,
            key = { book -> "book-${book.id.name}" },
        ) { book ->
            val cardStyle = getBookGridCardStyle(
                layoutFormat = state.layoutFormat,
                hasLargeFont = isLargeBooksFont(LocalDensity.current.fontScale),
            )
            Box(modifier = Modifier.columnSectionItemTraversal(sectionIndex)) {
                BookGridItem(
                    book = book,
                    style = cardStyle,
                    isCoverMoving = areCoversMoving,
                    searchQuery = state.highlightQuery,
                    transitionScopes = transitionScopes,
                    onEvent = onEvent,
                )
            }
        }
        return
    }
    items(
        items = createColumnPlacements(
            items = books,
            columnCount = columnCount,
        ),
        key = { placement -> "book-${placement.item.id.name}" },
    ) { placement ->
        Box(
            modifier = Modifier.columnRowTraversal(
                sectionIndex = sectionIndex,
                readingIndex = placement.readingIndex,
            ),
        ) {
            BookListItem(
                book = placement.item,
                isCoverMoving = areCoversMoving,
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
