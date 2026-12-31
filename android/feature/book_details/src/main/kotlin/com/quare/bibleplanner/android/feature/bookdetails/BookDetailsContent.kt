package com.quare.bibleplanner.android.feature.bookdetails

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.dialog.AppAlertDialog
import com.quare.bibleplanner.android.designsystem.fold.WindowFold
import com.quare.bibleplanner.android.designsystem.fold.rememberTabletopFold
import com.quare.bibleplanner.android.designsystem.transition.SharedTransitionModifierFactory
import com.quare.bibleplanner.android.designsystem.transition.TransitionScopes
import com.quare.bibleplanner.android.designsystem.transition.sharedElementOf
import com.quare.bibleplanner.android.feature.bookdetails.cover.BookPageCover
import com.quare.bibleplanner.android.feature.bookdetails.cover.rememberBookPageCover
import com.quare.bibleplanner.core.books.presentation.model.readGroupTitle
import com.quare.bibleplanner.core.books.util.getBookName
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiEvent
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiState
import com.quare.bibleplanner.feature.bookdetails.presentation.utils.readSynopsis
import com.quare.bibleplanner.feature.episodes.presentation.model.BookEpisodesSectionUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.BookEpisodesSectionUiState

// Why: the same breakpoint and width cap as the shared screen's ResponsiveColumn.
internal val twoColumnsMinWidth = 600.dp
internal val contentMaxWidth = 800.dp
private val sidePanelContentMaxWidth = 560.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BookDetailsContent(
    state: BookDetailsUiState,
    isInSidePanel: Boolean,
    transitionScopes: TransitionScopes?,
    episodesState: BookEpisodesSectionUiState,
    onEvent: (BookDetailsUiEvent) -> Unit,
    onEpisodesEvent: (BookEpisodesSectionUiEvent) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    // Why: in a side panel the screen takes the panel's surface instead of painting the window's over it.
    val containerColor = if (isInSidePanel) {
        MaterialTheme.colorScheme.surfaceContainerLowest
    } else {
        MaterialTheme.colorScheme.background
    }
    val listState = rememberLazyListState()
    /*
     * Why: a wide cover is downloaded the first time its book is opened, and the page it changes has another list. One
     * that comes once the person scrolled waits for the top, or they would lose their place.
     */
    val isAtTop by remember(listState) {
        derivedStateOf { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0 }
    }
    val tabletopFold = rememberTabletopFold(minWindowWidth = twoColumnsMinWidth).takeIf { !isInSidePanel }
    val downloadedCover = rememberBookPageCover(
        state = state,
        onCoverFail = { onEvent(BookDetailsUiEvent.OnCoverFail) },
    )
    // Why: the folded layout draws none of this list, so a place kept in it from before the fold holds nothing back.
    val cover = downloadedCover?.takeIf { isAtTop || tabletopFold != null }
    // Why: the cover a finale waits for only takes the page's top once the page is there.
    val isFinaleWaitingForTop = downloadedCover != null &&
        cover == null &&
        (state as? BookDetailsUiState.Success)?.isFinalePlaying == true
    LaunchedEffect(isFinaleWaitingForTop) {
        if (isFinaleWaitingForTop) listState.animateScrollToItem(0)
    }
    // Why: a cover on top of the page has the bar inside it, except on the upright half of a folded phone.
    val hasCoverHeader = cover != null && tabletopFold == null
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = containerColor,
        topBar = {
            if (!hasCoverHeader) {
                BookDetailsTopBar(
                    state = state,
                    isInSidePanel = isInSidePanel,
                    containerColor = containerColor,
                    transitionScopes = transitionScopes,
                    scrollBehavior = scrollBehavior,
                    onEvent = onEvent,
                )
            }
        },
    ) { innerPadding ->
        when (state) {
            BookDetailsUiState.Loading -> BookDetailsSkeleton(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
            )

            is BookDetailsUiState.Success -> BookDetailsLoadedContent(
                state = state,
                cover = cover,
                tabletopFold = tabletopFold,
                listState = listState,
                isInSidePanel = isInSidePanel,
                containerColor = containerColor,
                windowPadding = innerPadding,
                transitionScopes = transitionScopes,
                episodesState = episodesState,
                onEvent = onEvent,
                onEpisodesEvent = onEpisodesEvent,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookDetailsTopBar(
    state: BookDetailsUiState,
    isInSidePanel: Boolean,
    containerColor: Color,
    transitionScopes: TransitionScopes?,
    scrollBehavior: TopAppBarScrollBehavior,
    onEvent: (BookDetailsUiEvent) -> Unit,
) {
    CenterAlignedTopAppBar(
        title = {
            if (state is BookDetailsUiState.Success) {
                val bookName = state.id.getBookName()
                Text(
                    text = bookName,
                    modifier = if (transitionScopes == null) {
                        Modifier
                    } else {
                        SharedTransitionModifierFactory.getTopBarBookNameSharedTransitionModifier(
                            sharedTransitionScope = transitionScopes.sharedTransitionScope,
                            animatedVisibilityScope = transitionScopes.animatedVisibilityScope,
                            bookName = bookName,
                        )
                    },
                )
            }
        },
        navigationIcon = {
            IconButton(onClick = { onEvent(BookDetailsUiEvent.OnBackClick) }) {
                BookDetailsBackIcon(isInSidePanel = isInSidePanel)
            }
        },
        actions = {
            if (state is BookDetailsUiState.Success) {
                IconToggleButton(
                    checked = state.isFavorite,
                    onCheckedChange = { onEvent(BookDetailsUiEvent.OnToggleFavorite) },
                ) {
                    BookDetailsFavoriteIcon(
                        isFavorite = state.isFavorite,
                        modifier = Modifier.sharedElementOf(
                            transitionScopes = transitionScopes,
                            key = "favorite-${state.id.name}",
                        ),
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = containerColor,
            scrolledContainerColor = containerColor,
        ),
        scrollBehavior = scrollBehavior,
    )
}

@Composable
private fun BookDetailsLoadedContent(
    state: BookDetailsUiState.Success,
    cover: BookPageCover?,
    tabletopFold: WindowFold?,
    listState: LazyListState,
    isInSidePanel: Boolean,
    containerColor: Color,
    windowPadding: PaddingValues,
    transitionScopes: TransitionScopes?,
    episodesState: BookEpisodesSectionUiState,
    onEvent: (BookDetailsUiEvent) -> Unit,
    onEpisodesEvent: (BookEpisodesSectionUiEvent) -> Unit,
) {
    // Why: a book with no series to show leaves no gap between its synopsis and its chapters.
    val episodesSection: (@Composable () -> Unit)? = when (episodesState) {
        is BookEpisodesSectionUiState.Loaded -> {
            {
                BookDetailsEpisodesSection(
                    state = episodesState,
                    onEvent = onEpisodesEvent,
                )
            }
        }

        BookEpisodesSectionUiState.ComingSoon -> {
            { BookDetailsEpisodesComingSoonCard() }
        }

        BookEpisodesSectionUiState.Loading -> {
            { BookDetailsEpisodesSkeleton() }
        }

        BookEpisodesSectionUiState.Hidden -> null
    }
    val bookName = state.id.getBookName()
    val synopsis = state.id.readSynopsis()
    val bookGroupName = state.bookGroup.readGroupTitle()
    val progressCard: @Composable () -> Unit = {
        BookDetailsProgressCard(
            progress = state.progress,
            readChaptersCount = state.readChaptersCount,
            totalChaptersCount = state.totalChaptersCount,
            readPercentage = state.readPercentage,
            bookIdName = state.id.name,
            transitionScopes = transitionScopes,
        )
    }
    val synopsisSection: @Composable () -> Unit = {
        BookDetailsSynopsisSection(
            synopsis = synopsis,
            bookGroupName = bookGroupName,
            bookGroupSharedKey = "book-group-${state.bookGroup}",
            isExpanded = state.isSynopsisExpanded,
            transitionScopes = transitionScopes,
            onToggleExpanded = { onEvent(BookDetailsUiEvent.OnToggleSynopsisExpanded) },
        )
    }
    val chaptersGrid: @Composable () -> Unit = {
        BookDetailsChaptersGrid(
            bookName = bookName,
            chapters = state.chapters,
            areAllChaptersRead = state.areAllChaptersRead,
            transitionScopes = transitionScopes,
            onChapterClick = { chapterNumber -> onEvent(BookDetailsUiEvent.OnChapterClick(chapterNumber)) },
            onToggleAllClick = { onEvent(BookDetailsUiEvent.OnToggleAllChapters) },
        )
    }
    if (state.isConfirmingUnmarkAll) {
        AppAlertDialog(
            title = stringResource(R.string.book_details_unmark_all_title),
            text = pluralStringResource(
                R.plurals.book_details_unmark_all_message,
                state.totalChaptersCount,
                state.totalChaptersCount,
                bookName,
            ),
            confirmText = stringResource(R.string.book_details_unmark_all_confirm),
            onConfirm = { onEvent(BookDetailsUiEvent.OnUnmarkAllConfirm) },
            dismissText = stringResource(R.string.book_details_unmark_all_cancel),
            onDismiss = { onEvent(BookDetailsUiEvent.OnUnmarkAllDismiss) },
            isDestructive = true,
        )
    }
    val modifier = Modifier
        .padding(windowPadding)
        .fillMaxSize()
    if (tabletopFold != null) {
        val topScrollState = rememberScrollState()
        BookDetailsTabletopLayout(
            modifier = modifier,
            fold = tabletopFold,
            topScrollState = topScrollState,
            startColumn = {
                if (cover == null) {
                    progressCard()
                } else {
                    BookDetailsTabletopCoverSection(
                        state = state,
                        cover = cover,
                        scrollState = topScrollState,
                        transitionScopes = transitionScopes,
                        onEvent = onEvent,
                    )
                }
            },
            endColumn = {
                // Why: the bar over this half names the book already.
                if (cover != null) {
                    BookDetailsProgressSection(
                        state = state,
                        transitionScopes = transitionScopes,
                    )
                }
                synopsisSection()
                episodesSection?.invoke()
            },
            chaptersGrid = chaptersGrid,
        )
        return
    }
    if (cover != null) {
        BookDetailsCoverContent(
            state = state,
            cover = cover,
            isInSidePanel = isInSidePanel,
            containerColor = containerColor,
            windowPadding = windowPadding,
            transitionScopes = transitionScopes,
            synopsisSection = synopsisSection,
            episodesSection = episodesSection,
            chaptersGrid = chaptersGrid,
            onEvent = onEvent,
        )
        return
    }
    BoxWithConstraints(modifier = modifier.padding(horizontal = 16.dp)) {
        // Why: a panel holds one readable column, however wide the window leaves it.
        val isTwoColumns = !isInSidePanel && maxWidth > twoColumnsMinWidth
        val itemMaxWidth = if (isInSidePanel) sidePanelContentMaxWidth else contentMaxWidth
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 16.dp,
                bottom = 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (isTwoColumns) {
                centeredItem(
                    key = "two_columns",
                    maxWidth = itemMaxWidth,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(24.dp),
                        ) {
                            progressCard()
                            synopsisSection()
                            episodesSection?.invoke()
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            chaptersGrid()
                        }
                    }
                }
            } else {
                centeredItem(
                    key = "progress_card",
                    maxWidth = itemMaxWidth,
                    content = progressCard,
                )
                centeredItem(
                    key = "synopsis",
                    maxWidth = itemMaxWidth,
                    content = synopsisSection,
                )
                episodesSection?.let { section ->
                    centeredItem(
                        key = "episodes",
                        maxWidth = itemMaxWidth,
                        content = section,
                    )
                }
                centeredItem(
                    key = "chapters",
                    maxWidth = itemMaxWidth,
                    content = chaptersGrid,
                )
            }
        }
    }
}

private fun LazyListScope.centeredItem(
    key: String,
    maxWidth: Dp,
    content: @Composable () -> Unit,
) {
    item(key = key) {
        Column(
            modifier = Modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth(),
        ) {
            content()
        }
    }
}
