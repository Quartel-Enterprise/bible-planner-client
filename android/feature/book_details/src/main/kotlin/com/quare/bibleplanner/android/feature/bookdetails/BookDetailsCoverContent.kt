package com.quare.bibleplanner.android.feature.bookdetails

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.cover.replayFinaleOnClick
import com.quare.bibleplanner.android.designsystem.transition.TransitionScopes
import com.quare.bibleplanner.android.designsystem.transition.sharedBoundsOf
import com.quare.bibleplanner.android.feature.bookdetails.cover.BookCoverContentHeights
import com.quare.bibleplanner.android.feature.bookdetails.cover.BookCoverGeometry
import com.quare.bibleplanner.android.feature.bookdetails.cover.BookCoverGeometryFactory
import com.quare.bibleplanner.android.feature.bookdetails.cover.BookPageCover
import com.quare.bibleplanner.android.feature.bookdetails.cover.CoverPassagesLine
import com.quare.bibleplanner.android.feature.bookdetails.cover.rememberBookCoverScrollState
import com.quare.bibleplanner.android.feature.bookdetails.cover.rememberIsFinaleStarted
import com.quare.bibleplanner.core.books.util.getBookName
import com.quare.bibleplanner.core.presentation.transition.SharedElementKeys
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiEvent
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiState

private const val HEADER_KEY = "cover_header"
private const val SYNOPSIS_KEY = "synopsis"
private const val EPISODES_KEY = "episodes"
private const val CHAPTERS_KEY = "chapters"
private const val COLUMNS_KEY = "two_columns"
private val narrowPagePadding = 16.dp
private val widePagePadding = 24.dp
private val columnsGap = 28.dp
private val itemSpacing = 24.dp
private val bottomPadding = 32.dp

// Why: the page of a book with its wide cover on top, which folds into the bar as the page scrolls under it.
@Composable
internal fun BookDetailsCoverContent(
    state: BookDetailsUiState.Success,
    cover: BookPageCover,
    isInSidePanel: Boolean,
    containerColor: Color,
    windowPadding: PaddingValues,
    transitionScopes: TransitionScopes?,
    synopsisSection: @Composable () -> Unit,
    episodesSection: (@Composable () -> Unit)?,
    chaptersGrid: @Composable () -> Unit,
    onEvent: (BookDetailsUiEvent) -> Unit,
) {
    val statusBarHeight = windowPadding.calculateTopPadding()
    val layoutDirection = LocalLayoutDirection.current
    // Why: only the top is left to the cover, which goes behind the status bar; a side navigation bar keeps its room.
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = windowPadding.calculateStartPadding(layoutDirection),
                end = windowPadding.calculateEndPadding(layoutDirection),
                bottom = windowPadding.calculateBottomPadding(),
            ),
    ) {
        val isWide = maxWidth >= twoColumnsMinWidth
        val density = LocalDensity.current
        val pageHeight = constraints.maxHeight
        val geometry = remember(density, constraints, statusBarHeight, isWide) {
            createGeometry(
                factory = BookCoverGeometryFactory(density),
                pageSize = Size(
                    width = constraints.maxWidth.toFloat(),
                    height = constraints.maxHeight.toFloat(),
                ),
                topInset = with(density) { statusBarHeight.toPx() },
                sidePadding = with(density) { widePagePadding.toPx() },
                maxContentWidth = with(density) { contentMaxWidth.toPx() },
                gap = with(density) { columnsGap.toPx() },
                isWide = isWide,
            )
        }
        val listState = rememberLazyListState()
        val contentHeights = rememberSaveable(saver = BookCoverContentHeights.Saver) { BookCoverContentHeights() }
        val scrollState = rememberBookCoverScrollState(
            listState = listState,
            contentHeights = contentHeights,
            geometry = geometry,
        )
        val isFinaleStarted = rememberIsFinaleStarted(
            isFinalePlaying = state.isFinalePlaying,
            isCoverOpen = scrollState::isOpen,
            scrollToTop = { listState.animateScrollToItem(0) },
        )
        val itemPadding = if (isWide) widePagePadding else narrowPagePadding
        val previousItemKeys = if (isWide) {
            listOf(HEADER_KEY)
        } else {
            listOfNotNull(HEADER_KEY, SYNOPSIS_KEY, EPISODES_KEY.takeIf { episodesSection != null })
        }
        val itemModifier = Modifier
            .padding(horizontal = itemPadding)
            .widthIn(max = contentMaxWidth)
            .fillMaxWidth()
        val lastItemModifier = Modifier.minHeight {
            scrollState.getLastItemMinHeight(
                previousItemKeys = previousItemKeys,
                pageHeight = pageHeight - bottomPadding.roundToPx(),
                spacing = itemSpacing.roundToPx(),
            )
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(itemSpacing),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item(key = HEADER_KEY) {
                Box(modifier = contentHeights.createFirstItemModifier(HEADER_KEY).then(itemModifier)) {
                    BookCoverTitleSection(
                        state = state,
                        cover = cover,
                        geometry = geometry,
                        isWide = isWide,
                        nameModifier = contentHeights.createNameModifier(),
                        transitionScopes = transitionScopes,
                        onEvent = onEvent,
                    )
                }
            }
            if (isWide) {
                item(key = COLUMNS_KEY) {
                    Row(
                        modifier = lastItemModifier.then(itemModifier),
                        horizontalArrangement = Arrangement.spacedBy(columnsGap),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(itemSpacing),
                        ) {
                            synopsisSection()
                            episodesSection?.invoke()
                        }
                        Box(modifier = Modifier.weight(1f)) { chaptersGrid() }
                    }
                }
            } else {
                measuredItem(
                    key = SYNOPSIS_KEY,
                    contentHeights = contentHeights,
                    modifier = itemModifier,
                    content = synopsisSection,
                )
                episodesSection?.let { section ->
                    measuredItem(
                        key = EPISODES_KEY,
                        contentHeights = contentHeights,
                        modifier = itemModifier,
                        content = section,
                    )
                }
                item(key = CHAPTERS_KEY) {
                    Box(modifier = lastItemModifier.then(itemModifier)) { chaptersGrid() }
                }
            }
        }
        BookDetailsCoverHeader(
            state = state,
            cover = cover,
            isFinalePlaying = isFinaleStarted,
            scrollState = scrollState,
            statusBarHeight = statusBarHeight,
            isEdgeToEdge = !isWide,
            isInSidePanel = isInSidePanel,
            containerColor = containerColor,
            transitionScopes = transitionScopes,
            onEvent = onEvent,
        )
    }
}

private fun createGeometry(
    factory: BookCoverGeometryFactory,
    pageSize: Size,
    topInset: Float,
    sidePadding: Float,
    maxContentWidth: Float,
    gap: Float,
    isWide: Boolean,
): BookCoverGeometry {
    if (!isWide) {
        return factory.createEdgeToEdge(
            pageSize = pageSize,
            topInset = topInset,
        )
    }
    val contentWidth = minOf(
        pageSize.width - sidePadding * 2,
        maxContentWidth,
    )
    return factory.createCard(
        contentStart = (pageSize.width - contentWidth) / 2,
        contentWidth = contentWidth,
        gap = gap,
        topInset = topInset,
    )
}

private fun LazyListScope.measuredItem(
    key: String,
    contentHeights: BookCoverContentHeights,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    item(key = key) {
        Box(modifier = contentHeights.createItemModifier(key).then(modifier)) { content() }
    }
}

// Why: the place the cover lies over is left empty, and what is under or beside it scrolls with the page.
@Composable
private fun BookCoverTitleSection(
    state: BookDetailsUiState.Success,
    cover: BookPageCover,
    geometry: BookCoverGeometry,
    isWide: Boolean,
    nameModifier: Modifier,
    transitionScopes: TransitionScopes?,
    onEvent: (BookDetailsUiEvent) -> Unit,
) {
    val bookName = state.id.getBookName()
    val density = LocalDensity.current
    // Why: the cover lies over the list and takes no touch, so the place left for it takes the tap.
    val coverAreaModifier = Modifier.replayFinaleOnClick(
        isEnabled = cover.canReplayFinale(state.isFinalePlaying),
        bookName = bookName,
        onReplay = { onEvent(BookDetailsUiEvent.OnCoverClick) },
    )
    val passagesLine: @Composable () -> Unit = {
        CoverPassagesLine(
            state = state,
            onEvent = onEvent,
        )
    }
    val nameAndProgress: @Composable () -> Unit = {
        // Why: shared bounds scale the big name, while a shared element would cut it to the small one's box in flight.
        Text(
            text = bookName,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = nameModifier
                .semantics { heading() }
                .sharedBoundsOf(
                    transitionScopes = transitionScopes,
                    key = SharedElementKeys.buildBookNameKey(bookName),
                ),
        )
        Spacer(modifier = Modifier.height(2.dp))
        BookDetailsProgressSection(
            state = state,
            transitionScopes = transitionScopes,
        )
    }
    if (isWide) {
        Column {
            Spacer(modifier = Modifier.height(with(density) { geometry.barBottom.toDp() }))
            Row(
                modifier = Modifier.heightIn(min = with(density) { geometry.expanded.height.toDp() }),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(
                    modifier = with(density) {
                        coverAreaModifier.size(
                            width = geometry.expanded.width.toDp(),
                            height = geometry.expanded.height.toDp(),
                        )
                    },
                )
                Spacer(modifier = Modifier.width(columnsGap))
                Column(modifier = Modifier.weight(1f)) { nameAndProgress() }
            }
            Spacer(modifier = Modifier.height(8.dp))
            passagesLine()
        }
    } else {
        Column {
            Spacer(
                modifier = coverAreaModifier
                    .fillMaxWidth()
                    .height(with(density) { geometry.expanded.bottom.toDp() }),
            )
            Spacer(modifier = Modifier.height(8.dp))
            passagesLine()
            Spacer(modifier = Modifier.height(4.dp))
            nameAndProgress()
        }
    }
}

// Why: read while measuring, since the heights it depends on are only known once the items before it are laid out.
private fun Modifier.minHeight(getMinHeight: Density.() -> Int): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(
        width = placeable.width,
        height = maxOf(placeable.height, getMinHeight()),
    ) {
        placeable.place(
            x = 0,
            y = 0,
        )
    }
}
