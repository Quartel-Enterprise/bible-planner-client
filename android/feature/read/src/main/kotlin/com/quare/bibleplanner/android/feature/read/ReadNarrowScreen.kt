package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.insets.asStable
import com.quare.bibleplanner.android.designsystem.layout.ReserveBottomOverlayHeightEffect
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiEvent
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadContentUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiEvent
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiState
import kotlin.math.roundToInt

// Why: the baseline profile journeys (tools/baseline-profile Journeys.kt) find and fling the verse list by this tag.
internal const val READ_CHAPTERS_TAG = "read_chapters"
private const val TITLE_VISIBLE_ITEM_INDEX = 1
private val contentPadding = 20.dp
private val listBottomPadding = 16.dp
private val rulerContentPadding = 32.dp
private val bandOffsetBelowTopBar = 24.dp
private val bannerHorizontalPadding = 12.dp
private val bannerBottomSpacing = 12.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReadNarrowScreen(
    state: ReadUiState,
    listening: ReadListeningUiState,
    listState: LazyListState,
    verseTextPlacements: VerseTextPlacements,
    isPane: Boolean,
    isAppearanceInMenu: Boolean,
    noteMarginPage: NoteMarginPlacement?,
    onEvent: (ReadUiEvent) -> Unit,
    onListeningEvent: (ReadListeningUiEvent) -> Unit,
) {
    // Why: the chapter skeletons pulse only while a neighbouring chapter is loading.
    val skeletonPulse = if (state.isLoadingPreviousChapter ||
        state.isLoadingNextChapter
    ) {
        rememberSkeletonPulse()
    } else {
        null
    }
    val density = LocalDensity.current
    // Why: beside the margin page the chapter keeps to its half of the window, and so does all that acts on it.
    val readerPaneModifier = noteMarginPage?.let { Modifier.width(it.readerPaneWidth) } ?: Modifier.fillMaxWidth()
    val bottomBarScrollBehavior = BottomAppBarDefaults.exitAlwaysScrollBehavior()
    val topBarScrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    noteMarginPage?.let { page ->
        NoteMarginChaptersEffect(
            state = page.state,
            readUiState = state,
        )
    }
    var bottomOverlayHeightPx by remember { mutableFloatStateOf(0f) }
    var miniPlayerHeightPx by remember { mutableFloatStateOf(0f) }
    val isTitleVisible by remember(listState) {
        derivedStateOf { listState.firstVisibleItemIndex >= TITLE_VISIBLE_ITEM_INDEX }
    }
    val listBindings = observeReadListBindings(
        state = state,
        listening = listening,
        listState = listState,
        verseTextPlacements = verseTextPlacements,
        onEvent = onEvent,
    )
    // Why: vertical reading drops the bottom bar, so its last measured height must not count anymore.
    val isBottomBarShown = !state.settings.isVerticalReadingEnabled
    // Why: a narrow reader can still have the pane beside it, on a foldable half opened like a book.
    val miniPlayer = rememberMiniPlayer(listening)
    val hasPlayer = miniPlayer != null
    // Why: the effect keeps its first lambda, so the values that change later are read through state.
    val currentIsBottomBarShown by rememberUpdatedState(isBottomBarShown)
    val currentHasPlayer by rememberUpdatedState(hasPlayer)
    val bottomBarsHeightPx = {
        // Why: the bar's measured height already shrinks as it slides away, so the offset isn't taken off again.
        val bottomBarHeight = if (currentIsBottomBarShown) bottomOverlayHeightPx else 0f
        bottomBarHeight + if (currentHasPlayer) miniPlayerHeightPx else 0f
    }
    ReserveBottomOverlayHeightEffect(bottomBarsHeightPx)
    val navigationBarInsets = WindowInsets.navigationBars.asStable()
    val bottomBarScrollConnection = rememberBottomBarScrollConnection(
        scrollBehavior = bottomBarScrollBehavior,
        listState = listState,
        pagedChapter = state.loadedChapters
            .singleOrNull()
            ?.takeIf { isBottomBarShown },
        /*
         * Why: the text keeps clear of the navigation bar with the bar away too, so that part isn't the bar's. The mini
         * player takes the inset over little by little as the bar goes, so then only what the bar still holds is left out.
         */
        getBottomBarRoom = {
            val barInsetFraction = if (hasPlayer) 1f - bottomBarScrollBehavior.state.collapsedFraction else 1f
            val barInsetPx = navigationBarInsets.getBottom(density) * barInsetFraction
            (bottomOverlayHeightPx - barInsetPx).coerceAtLeast(0f)
        },
    )
    var contentTopOffsetPx by remember { mutableFloatStateOf(0f) }
    val isPaneRulerShown = state.isRulerOverText && isPane
    val rulerListReserve = if (isPaneRulerShown) rulerBarReserve else 0.dp
    val systemBarInsets = WindowInsets.systemBars.asStable()
    // Why: with the bars slid away the text still keeps clear of the system bars, and so do the band and its bar.
    val rulerBandState = rememberReadingRulerBandState(
        isRulerShown = isPaneRulerShown,
        litTopPx = {
            maxOf(
                a = contentTopOffsetPx,
                b = systemBarInsets.getTop(density).toFloat(),
            )
        },
        litBottomPx = {
            maxOf(
                a = bottomBarsHeightPx(),
                b = systemBarInsets.getBottom(density).toFloat(),
            )
        },
    )
    var shownNoticesHeightPx by remember { mutableFloatStateOf(0f) }
    val noticesLiftPx = { if (state.hasBottomNotice) shownNoticesHeightPx else 0f }
    Box(
        modifier = if (isPaneRulerShown) {
            Modifier.fillMaxSize().readingRulerPointerFollow(
                settings = state.settings,
                bandState = rulerBandState,
                reservesBarRoom = true,
            )
        } else {
            Modifier.fillMaxSize()
        },
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(bottomBarScrollConnection)
                .nestedScroll(topBarScrollBehavior.nestedScrollConnection),
            topBar = {
                ReadTopBar(
                    modifier = readerPaneModifier,
                    header = state.header,
                    visibleChapter = listBindings.visibleChapter,
                    isTitleVisible = isTitleVisible,
                    isOpeningChapterStudy = state.isOpeningChapterStudy,
                    // Why: half a window has no room for the study's pill, and the button at the end opens it there.
                    isChapterStudyBeside = state.isChapterStudyBeside || state.isStudyPaneToggleShown,
                    isStudyPaneOpen = state.isChapterStudyBeside,
                    isStudyPaneToggleShown = state.isStudyPaneToggleShown,
                    isAppearanceInMenu = isAppearanceInMenu,
                    settings = state.settings,
                    topAppBarScrollBehavior = topBarScrollBehavior,
                    onEvent = onEvent,
                )
            },
            bottomBar = {
                Column(modifier = readerPaneModifier) {
                    miniPlayer?.let { player ->
                        val navigationBarPadding = WindowInsets.navigationBars
                            .asStable()
                            .asPaddingValues()
                            .calculateBottomPadding()
                        val hiddenBarFraction = if (state.settings.isVerticalReadingEnabled) {
                            1f
                        } else {
                            bottomBarScrollBehavior.state.collapsedFraction
                        }
                        // Why: the mini player stays when the bar hides, so it takes over the bar's inset as it goes.
                        ListeningMiniPlayerCard(
                            modifier = Modifier
                                .onSizeChanged { size -> miniPlayerHeightPx = size.height.toFloat() }
                                .padding(bottom = navigationBarPadding * hiddenBarFraction),
                            player = player,
                            onEvent = onListeningEvent,
                        )
                    }
                    /*
                     * Why: vertical reading has no single chapter to act on and each chapter ends with its
                     * own read pill, so the bar would name only the route's start chapter.
                     */
                    if (!state.settings.isVerticalReadingEnabled) {
                        ReadBottomBar(
                            modifier = Modifier.onSizeChanged { size -> bottomOverlayHeightPx = size.height.toFloat() },
                            header = state.header,
                            scrollBehavior = bottomBarScrollBehavior,
                            listening = listening,
                            onEvent = onEvent,
                            onListeningEvent = onListeningEvent,
                        )
                    }
                }
            },
            contentWindowInsets = ScaffoldDefaults.contentWindowInsets.asStable(),
        ) { paddingValues ->
            /*
             * Why: scaffold padding shrinks to zero as the bars auto-hide; consuming it and
             * re-applying the remaining system-bar insets keeps text clear without double padding.
             */
            val contentPaddingModifier = Modifier
                .padding(paddingValues)
                .consumeWindowInsets(paddingValues)
                .windowInsetsPadding(systemBarInsets)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .layout { measurable, constraints ->
                        // Why: read while laying out, so a collapsing top bar doesn't recompose the screen.
                        contentTopOffsetPx = paddingValues.calculateTopPadding().toPx()
                        val placeable = measurable.measure(constraints)
                        layout(placeable.width, placeable.height) {
                            placeable.place(
                                x = 0,
                                y = 0,
                            )
                        }
                    }.then(contentPaddingModifier),
            ) {
                when (val content = state.content) {
                    ReadContentUiState.Loading -> ReadLoadingContent(readerPaneModifier.fillMaxHeight())

                    is ReadContentUiState.Error -> {
                        ReadErrorContent(
                            modifier = readerPaneModifier.fillMaxHeight(),
                            header = state.header,
                            content = content,
                            onEvent = onEvent,
                        )
                    }

                    is ReadContentUiState.Success -> {
                        val horizontalPadding = if (state.settings.isRulerEnabled) {
                            rulerContentPadding
                        } else {
                            contentPadding
                        }
                        LazyColumn(
                            modifier = Modifier
                                .testTag(READ_CHAPTERS_TAG)
                                .phraseHandleDrag(
                                    selection = state.phraseSelection,
                                    placements = listBindings.verseTextPlacements,
                                    onEvent = onEvent,
                                ).stylusHighlight(
                                    state = listBindings.stylusStroke,
                                    placements = listBindings.verseTextPlacements,
                                    noteMarginStart = noteMarginPage?.marginStart,
                                    onEvent = onEvent,
                                ).fillMaxSize()
                                .padding(horizontal = if (noteMarginPage == null) horizontalPadding else 0.dp),
                            state = listState,
                            // Why: the chapter's end scrolls clear of the ruler's floating bar.
                            contentPadding = PaddingValues(bottom = listBottomPadding + rulerListReserve),
                        ) {
                            if (state.isLoadingPreviousChapter) {
                                chapterSkeletonContent(
                                    position = ChapterSkeletonPosition.LEADING,
                                    pulse = { skeletonPulse?.value ?: 1f },
                                    modifier = Modifier.noteMarginTextPadding(noteMarginPage),
                                )
                            }
                            content.chapters.forEach { chapter ->
                                chapterContent(
                                    chapter = chapter,
                                    header = state.header,
                                    settings = state.settings,
                                    phraseSelection = state.phraseSelection,
                                    placements = listBindings.verseTextPlacements,
                                    stylusStroke = listBindings.stylusStroke,
                                    noteMargin = noteMarginPage,
                                    isChapterStudyBeside = state.isChapterStudyBeside,
                                    studyBadges = state.chapterStudyBadges,
                                    // Why: paged reading already has the bottom bar's listen button.
                                    isListenShortcutShown = state.settings.isVerticalReadingEnabled,
                                    // Why: paged reading brings the bottom bar back at the end, with its read pill.
                                    isReadPillShown = state.settings.isVerticalReadingEnabled,
                                    focusedVerseNumber = null,
                                    verseFlash = listBindings.verseFlash,
                                    listening = listening,
                                    onEvent = onEvent,
                                    onListeningEvent = onListeningEvent,
                                )
                            }
                            if (state.isLoadingNextChapter) {
                                chapterSkeletonContent(
                                    position = ChapterSkeletonPosition.TRAILING,
                                    pulse = { skeletonPulse?.value ?: 1f },
                                    modifier = Modifier.noteMarginTextPadding(noteMarginPage),
                                )
                            }
                        }
                    }
                }
            }
            val sideInsetsModifier = Modifier.windowInsetsPadding(systemBarInsets.only(WindowInsetsSides.Horizontal))
            /*
             * Why: this layout in a wide window is a pane (beside the study, or a half of a foldable opened like a
             * book), where only the text dims: over the text and under the listening overlay, whose chip and
             * finish offer are controls and stay lit. It is not inside the padded box, which moves as the bars
             * slide away and would take the band with it. On its side a device may have its navigation bar at
             * the pane's edge, which the handle and the bar keep clear of.
             */
            if (isPaneRulerShown) {
                ReadingRulerPaneOverlay(
                    settings = state.settings,
                    bandState = rulerBandState,
                    isPaneNarrow = true,
                    reservesBarRoom = true,
                    modifier = readerPaneModifier.then(sideInsetsModifier),
                )
            }
            Box(modifier = readerPaneModifier.fillMaxHeight().then(contentPaddingModifier)) {
                ListeningOverlay(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset {
                            IntOffset(
                                x = 0,
                                y = -noticesLiftPx().roundToInt(),
                            )
                        },
                    listening = listening,
                    follow = listBindings.listeningFollow,
                    onEvent = onEvent,
                    onListeningEvent = onListeningEvent,
                )
            }
            if (isPaneRulerShown) {
                Box(modifier = readerPaneModifier.fillMaxHeight().then(sideInsetsModifier)) {
                    ReadingRulerFloatingBar(
                        settings = state.settings,
                        bandState = rulerBandState,
                        isPaneNarrow = true,
                        // Why: the notices lie right above the bars, where the ruler's bar floats.
                        liftPx = noticesLiftPx,
                        onEvent = onEvent,
                    )
                }
            }
        }
        /*
         * Why: on a phone it is drawn over the whole screen, not just the text, so the bars dim too and the band is
         * the only lit area.
         */
        if (state.settings.isRulerEnabled && !isPane) {
            ReadingRulerOverlay(
                bandHeight = with(density) { toRulerBandHeight(state.settings) },
                initialBandOffset = {
                    with(density) { contentTopOffsetPx.toDp() } + bandOffsetBelowTopBar
                },
                onDismiss = { onEvent(ReadUiEvent.OnRulerDismissClick) },
            )
        }
        if (state.hasBottomNotice) {
            val bottomBarHeight = with(density) { bottomBarsHeightPx().toDp() }
            val navigationBarPadding = WindowInsets.navigationBars
                .asPaddingValues()
                .calculateBottomPadding()
            ReadBottomNoticesColumn(
                state = state,
                onEvent = onEvent,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .then(readerPaneModifier)
                    .padding(bottom = maxOf(bottomBarHeight, navigationBarPadding))
                    .onSizeChanged { size -> shownNoticesHeightPx = size.height.toFloat() }
                    .padding(
                        start = bannerHorizontalPadding,
                        end = bannerHorizontalPadding,
                        bottom = bannerBottomSpacing,
                    ),
            )
        }
        noteMarginPage?.let { page ->
            NoteMarginBar(
                canvasGroup = page.state.canvasGroup,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 8.dp),
            )
        }
    }
}
