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
import androidx.compose.foundation.lazy.itemsIndexed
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
import com.quare.bibleplanner.android.designsystem.list.createSegmentedListItemShape
import com.quare.bibleplanner.android.designsystem.list.segmentedListGap
import com.quare.bibleplanner.core.books.presentation.model.readGroupTitle
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiState

private val contentMaxWidth = 800.dp
private val listSidePadding = 16.dp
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
    Scaffold(
        topBar = {
            EpisodesTopBar(
                state = state,
                isScrolled = isScrolled,
                isVoiceSearchAvailable = isVoiceSearchAvailable,
                onEvent = onEvent,
            )
        },
        // Why: the top bar pads for side display cutouts, so the body does too and the series stay aligned under it.
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.union(WindowInsets.displayCutout),
    ) { innerPadding ->
        // Why: the list scrolls under the main screen's bar, so its last row clears it while it shows.
        val bottomPadding = innerPadding.calculateBottomPadding() + hostedTabBarHeight
        val bodyModifier = Modifier
            .padding(
                start = innerPadding.calculateStartPadding(layoutDirection),
                top = innerPadding.calculateTopPadding(),
                end = innerPadding.calculateEndPadding(layoutDirection),
            ).fillMaxSize()
        when (state) {
            EpisodesUiState.Loading -> EpisodesListSkeleton(modifier = bodyModifier.padding(bottom = bottomPadding))

            is EpisodesUiState.Failed -> EpisodesFailedContent(
                isAppCheckRejected = state.isAppCheckRejected,
                onRetryClick = { onEvent(EpisodesUiEvent.OnRetryClick) },
                modifier = bodyModifier.padding(bottom = bottomPadding),
            )

            is EpisodesUiState.Loaded -> EpisodesList(
                state = state,
                listState = listState,
                openBookId = openBookId,
                bottomPadding = bottomPadding,
                onEvent = onEvent,
                modifier = bodyModifier,
            )
        }
    }
}

@Composable
private fun EpisodesList(
    state: EpisodesUiState.Loaded,
    listState: LazyListState,
    openBookId: BookId?,
    bottomPadding: Dp,
    onEvent: (EpisodesUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        val centeringPadding = ((maxWidth - maxWidth.coerceAtMost(contentMaxWidth)) / 2).coerceAtLeast(0.dp)
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = listSidePadding + centeringPadding,
                top = listTopPadding,
                end = listSidePadding + centeringPadding,
                bottom = listBottomPadding + bottomPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(segmentedListGap),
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
                    item(key = "about") {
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
                item(key = "continue_card") {
                    EpisodesContinueCard(
                        continueListening = continueListening,
                        onClick = { onEvent(EpisodesUiEvent.OnContinueClick) },
                        onProContinuationClick = { onEvent(EpisodesUiEvent.OnProContinuationClick) },
                    )
                }
            }
            if (state.hasFailedSeries) {
                item(key = "partial_failure") {
                    EpisodesPartialFailureRow(onRetryClick = { onEvent(EpisodesUiEvent.OnRetryClick) })
                }
            }
            if (state.isSearchEmpty || state.isFilterEmpty) {
                item(key = "empty_search") {
                    EpisodesMessageContent(
                        icon = if (state.isFilterEmpty) Icons.Default.FilterListOff else Icons.Default.SearchOff,
                        message = stringResource(R.string.episodes_empty_search),
                    )
                }
            }
            searchResults(
                state = state,
                onEvent = onEvent,
            )
            bookGroups(
                state = state,
                openBookId = openBookId,
                onEvent = onEvent,
            )
            sortedBooks(
                books = state.sortedBooks,
                openBookId = openBookId,
                onEvent = onEvent,
            )
        }
    }
}

private fun LazyListScope.bookGroups(
    state: EpisodesUiState.Loaded,
    openBookId: BookId?,
    onEvent: (EpisodesUiEvent) -> Unit,
) {
    state.groups.forEach { group ->
        item(key = "group-${group.group}") {
            EpisodesSectionTitle(
                text = group.group.readGroupTitle(),
                modifier = Modifier.padding(
                    top = sectionTopSpacing,
                    bottom = sectionTitleSpacing,
                ),
            )
        }
        bookRows(
            keyPrefix = "book",
            books = group.books,
            openBookId = openBookId,
            onEvent = onEvent,
        )
    }
}

// Why: sorted by name, the series leave the Bible's groups for one list.
private fun LazyListScope.sortedBooks(
    books: List<EpisodeBookUiModel>,
    openBookId: BookId?,
    onEvent: (EpisodesUiEvent) -> Unit,
) {
    if (books.isEmpty()) return
    item(key = "sorted_spacer") {
        Spacer(modifier = Modifier.height(sectionTopSpacing))
    }
    bookRows(
        keyPrefix = "sorted-book",
        books = books,
        openBookId = openBookId,
        onEvent = onEvent,
    )
}

private fun LazyListScope.bookRows(
    keyPrefix: String,
    books: List<EpisodeBookUiModel>,
    openBookId: BookId?,
    onEvent: (EpisodesUiEvent) -> Unit,
) {
    itemsIndexed(
        items = books,
        key = { _, book -> "$keyPrefix-${book.bookId.name}" },
    ) { index, book ->
        EpisodesBookRow(
            book = book,
            isOpen = book.bookId == openBookId,
            shape = createSegmentedListItemShape(
                index = index,
                count = books.size,
            ),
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
