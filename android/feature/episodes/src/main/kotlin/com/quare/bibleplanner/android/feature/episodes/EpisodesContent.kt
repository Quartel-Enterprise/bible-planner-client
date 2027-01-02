package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterListOff
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.fold.FoldListColumns
import com.quare.bibleplanner.android.designsystem.fold.foldListSidePadding
import com.quare.bibleplanner.android.designsystem.fold.rememberFoldListColumns
import com.quare.bibleplanner.android.designsystem.fold.toInsideInsets
import com.quare.bibleplanner.android.designsystem.list.KeepListPlaceEffect
import com.quare.bibleplanner.android.designsystem.list.ListPlaceKeeper
import com.quare.bibleplanner.android.designsystem.list.columnSectionTitleTraversal
import com.quare.bibleplanner.android.designsystem.list.rememberListPlaceKeeper
import com.quare.bibleplanner.android.designsystem.list.segmentedListGap
import com.quare.bibleplanner.core.books.presentation.model.readGroupTitle
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiState

private const val GROUP_ROW_KEY_PREFIX = "book"
private const val SORTED_ROW_KEY_PREFIX = "sorted-book"
private const val SINGLE_COLUMN_LAYOUT = "single_column"
private const val FOLD_COLUMNS_LAYOUT = "fold_columns"
private val contentMaxWidth = 800.dp
private val listTopPadding = 4.dp
private val listBottomPadding = 16.dp
private val sectionTopSpacing = 16.dp
private val sectionTitleSpacing = 8.dp

@Composable
internal fun EpisodesContent(
    state: EpisodesUiState,
    listState: LazyListState,
    openBookId: BookId?,
    hostedTabBarHeight: Dp,
    isVoiceSearchAvailable: Boolean,
    onEvent: (EpisodesUiEvent) -> Unit,
) {
    val layoutDirection = LocalLayoutDirection.current
    val isScrolled by remember(listState) {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0 }
    }
    val placeKeeper = rememberListPlaceKeeper(listState)
    // Why: the screen's width is known on the first frame, so the list never opens in one layout to change to the other.
    BoxWithConstraints {
        val foldColumns = rememberFoldListColumns(constraints.maxWidth)
        Scaffold(
            topBar = {
                EpisodesTopBar(
                    state = state,
                    isScrolled = isScrolled,
                    foldColumns = foldColumns,
                    isVoiceSearchAvailable = isVoiceSearchAvailable,
                    onEvent = onEvent,
                )
            },
            // Why: the top bar pads for side display cutouts, so the body does too and the series stay aligned under it.
            contentWindowInsets = ScaffoldDefaults.contentWindowInsets.union(WindowInsets.displayCutout),
        ) { innerPadding ->
            // Why: the list scrolls under the main screen's bar, so its last row clears it while it shows.
            val bottomPadding = innerPadding.calculateBottomPadding() + hostedTabBarHeight
            val bodyStartPadding = innerPadding.calculateStartPadding(layoutDirection)
            val bodyEndPadding = innerPadding.calculateEndPadding(layoutDirection)
            val bodyModifier = Modifier
                .padding(
                    start = bodyStartPadding,
                    top = innerPadding.calculateTopPadding(),
                    end = bodyEndPadding,
                ).fillMaxSize()
            val bodyFoldColumns = foldColumns?.toInsideInsets(
                startInset = bodyStartPadding,
                endInset = bodyEndPadding,
            )
            when (state) {
                EpisodesUiState.Loading -> EpisodesListSkeleton(
                    foldColumns = bodyFoldColumns,
                    modifier = bodyModifier.padding(bottom = bottomPadding),
                )

                is EpisodesUiState.Failed -> FirstColumnBox(
                    foldColumns = bodyFoldColumns,
                    modifier = bodyModifier.padding(
                        start = bodyFoldColumns?.startPadding ?: 0.dp,
                        end = bodyFoldColumns?.endPadding ?: 0.dp,
                        bottom = bottomPadding,
                    ),
                ) {
                    EpisodesFailedContent(
                        isAppCheckRejected = state.isAppCheckRejected,
                        cause = state.cause,
                        onRetryClick = { onEvent(EpisodesUiEvent.OnRetryClick) },
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                is EpisodesUiState.Loaded -> EpisodesList(
                    state = state,
                    listState = listState,
                    placeKeeper = placeKeeper,
                    openBookId = openBookId,
                    foldColumns = bodyFoldColumns,
                    bottomPadding = bottomPadding,
                    onEvent = onEvent,
                    modifier = bodyModifier,
                )
            }
        }
    }
}

@Composable
private fun EpisodesList(
    state: EpisodesUiState.Loaded,
    listState: LazyListState,
    placeKeeper: ListPlaceKeeper,
    openBookId: BookId?,
    foldColumns: FoldListColumns?,
    bottomPadding: Dp,
    onEvent: (EpisodesUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val items: LazyListScope.() -> Unit = {
        episodesItems(
            state = state,
            openBookId = openBookId,
            foldColumns = foldColumns,
            onEvent = onEvent,
        )
    }
    BoxWithConstraints(modifier = modifier) {
        val centeringPadding = ((maxWidth - maxWidth.coerceAtMost(contentMaxWidth)) / 2).coerceAtLeast(0.dp)
        KeepListPlaceEffect(
            layoutName = if (foldColumns == null) SINGLE_COLUMN_LAYOUT else FOLD_COLUMNS_LAYOUT,
            keeper = placeKeeper,
            listState = listState,
            pickedKey = state.toOpenRowKey(openBookId),
            content = items,
        )
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = foldColumns?.startPadding ?: (foldListSidePadding + centeringPadding),
                top = listTopPadding,
                end = foldColumns?.endPadding ?: (foldListSidePadding + centeringPadding),
                bottom = listBottomPadding + bottomPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(segmentedListGap),
            content = items,
        )
    }
}

private fun LazyListScope.episodesItems(
    state: EpisodesUiState.Loaded,
    openBookId: BookId?,
    foldColumns: FoldListColumns?,
    onEvent: (EpisodesUiEvent) -> Unit,
) {
    state.continueListening?.let { continueListening ->
        item(key = "continue_title") {
            EpisodesSectionTitle(
                text = suggestionTitle(
                    reason = continueListening.reason,
                    bookName = continueListening.bookName,
                ),
                modifier = Modifier.padding(bottom = sectionTitleSpacing),
            )
        }
        if (!continueListening.isTabIntroduced) {
            firstColumnItem(
                key = "about",
                foldColumns = foldColumns,
            ) {
                Text(
                    text = aboutEpisodes(isIntroductionFree = continueListening.isFree),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(
                        start = 8.dp,
                        end = 8.dp,
                        bottom = sectionTitleSpacing,
                    ),
                )
            }
        }
        firstColumnItem(
            key = "continue_card",
            foldColumns = foldColumns,
        ) {
            EpisodesContinueCard(
                continueListening = continueListening,
                onClick = { onEvent(EpisodesUiEvent.OnContinueClick) },
                onProContinuationClick = { onEvent(EpisodesUiEvent.OnProContinuationClick) },
            )
        }
    }
    if (state.hasFailedSeries) {
        firstColumnItem(
            key = "partial_failure",
            foldColumns = foldColumns,
        ) {
            EpisodesPartialFailureRow(onRetryClick = { onEvent(EpisodesUiEvent.OnRetryClick) })
        }
    }
    if (state.isSearchEmpty || state.isFilterEmpty) {
        firstColumnItem(
            key = "empty_search",
            foldColumns = foldColumns,
        ) {
            EpisodesMessageContent(
                icon = if (state.isFilterEmpty) Icons.Default.FilterListOff else Icons.Default.SearchOff,
                message = stringResource(R.string.episodes_empty_search),
            )
        }
    }
    searchResults(
        state = state,
        foldColumns = foldColumns,
        sectionIndex = 0,
        onEvent = onEvent,
    )
    bookGroups(
        state = state,
        openBookId = openBookId,
        foldColumns = foldColumns,
        onEvent = onEvent,
    )
    sortedBooks(
        state = state,
        openBookId = openBookId,
        foldColumns = foldColumns,
        onEvent = onEvent,
    )
}

private fun LazyListScope.bookGroups(
    state: EpisodesUiState.Loaded,
    openBookId: BookId?,
    foldColumns: FoldListColumns?,
    onEvent: (EpisodesUiEvent) -> Unit,
) {
    state.groups.forEachIndexed { index, group ->
        // Why: the episodes a search found are the section above the groups.
        val sectionIndex = index + 1
        item(key = "group-${group.group}") {
            EpisodesSectionTitle(
                text = group.group.readGroupTitle(),
                modifier = Modifier
                    .padding(
                        top = sectionTopSpacing,
                        bottom = sectionTitleSpacing,
                    ).columnSectionTitleTraversal(sectionIndex),
            )
        }
        bookRows(
            keyPrefix = GROUP_ROW_KEY_PREFIX,
            books = group.books,
            areCoverAnimationsEnabled = state.areCoverAnimationsEnabled,
            sectionIndex = sectionIndex,
            foldColumns = foldColumns,
            openBookId = openBookId,
            onEvent = onEvent,
        )
    }
}

// Why: sorted by name, the series leave the Bible's groups for one list.
private fun LazyListScope.sortedBooks(
    state: EpisodesUiState.Loaded,
    openBookId: BookId?,
    foldColumns: FoldListColumns?,
    onEvent: (EpisodesUiEvent) -> Unit,
) {
    if (state.sortedBooks.isEmpty()) return
    item(key = "sorted_spacer") {
        Spacer(modifier = Modifier.height(sectionTopSpacing))
    }
    bookRows(
        keyPrefix = SORTED_ROW_KEY_PREFIX,
        books = state.sortedBooks,
        areCoverAnimationsEnabled = state.areCoverAnimationsEnabled,
        sectionIndex = 1,
        foldColumns = foldColumns,
        openBookId = openBookId,
        onEvent = onEvent,
    )
}

private fun LazyListScope.bookRows(
    keyPrefix: String,
    books: List<EpisodeBookUiModel>,
    areCoverAnimationsEnabled: Boolean,
    sectionIndex: Int,
    openBookId: BookId?,
    foldColumns: FoldListColumns?,
    onEvent: (EpisodesUiEvent) -> Unit,
) {
    columnRows(
        rows = books,
        foldColumns = foldColumns,
        sectionIndex = sectionIndex,
        key = { book -> createBookRowKey(keyPrefix, book.bookId) },
    ) { book, shape, modifier ->
        EpisodesBookRow(
            book = book,
            isOpen = book.bookId == openBookId,
            areCoverAnimationsEnabled = areCoverAnimationsEnabled,
            shape = shape,
            modifier = modifier,
            onClick = {
                onEvent(
                    EpisodesUiEvent.OnBookClick(
                        bookId = book.bookId,
                        openBookId = openBookId,
                    ),
                )
            },
        )
    }
}

private fun createBookRowKey(
    keyPrefix: String,
    bookId: BookId,
): String = "$keyPrefix-${bookId.name}"

/*
 * Why: opening a series turns the two columns into one, where a row of the second column is far below the first's. Over
 * a search the row tapped may be an episode's, so there the list keeps its place.
 */
private fun EpisodesUiState.Loaded.toOpenRowKey(openBookId: BookId?): String? = openBookId
    ?.takeIf { searchEpisodes.isEmpty() }
    ?.let { bookId ->
        createBookRowKey(
            keyPrefix = if (sortedBooks.isEmpty()) GROUP_ROW_KEY_PREFIX else SORTED_ROW_KEY_PREFIX,
            bookId = bookId,
        )
    }
