package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.insets.asStable
import com.quare.bibleplanner.core.books.util.getVerseReferenceLabel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningStatusModel
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.feature.read.domain.model.ReaderSettingsModel
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningEntrySource
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiEvent
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiState
import com.quare.bibleplanner.feature.read.presentation.model.ChapterStudyEntrySource
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadContentUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadHeaderUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiEvent
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiState
import kotlin.math.roundToInt

private val readingColumnMaxWidth = 640.dp
private val titleMinColumnWidth = 520.dp
private val columnPadding = 24.dp
private val rulerColumnPadding = 40.dp
internal val readBannerMaxWidth = 560.dp

@Composable
internal fun ReadWideScreen(
    state: ReadUiState,
    listening: ReadListeningUiState,
    listState: LazyListState,
    verseTextPlacements: VerseTextPlacements,
    noteMargin: NoteMarginState?,
    onEvent: (ReadUiEvent) -> Unit,
    onListeningEvent: (ReadListeningUiEvent) -> Unit,
) {
    val listBindings = observeReadListBindings(
        state = state,
        listening = listening,
        listState = listState,
        verseTextPlacements = verseTextPlacements,
        onEvent = onEvent,
    )
    var shownNoticesHeightPx by remember { mutableFloatStateOf(0f) }
    // Why: read while placing, so a notice that grows or goes moves the bars without recomposing the screen.
    val noticesHeightPx = { if (state.hasBottomNotice) shownNoticesHeightPx else 0f }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.systemBars.asStable()),
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.weight(1f)) {
                ReadWideHeader(
                    header = state.header,
                    visibleChapter = listBindings.visibleChapter,
                    isOpeningChapterStudy = state.isOpeningChapterStudy,
                    isChapterStudyBeside = state.isChapterStudyBeside,
                    isStudyPaneToggleShown = state.isStudyPaneToggleShown,
                    settings = state.settings,
                    listening = listening,
                    onEvent = onEvent,
                    onListeningEvent = onListeningEvent,
                )
                // Why: only over the text, so that a notice never covers the mini player below it.
                Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    ReadColumnContent(
                        state = state,
                        listening = listening,
                        listState = listState,
                        listBindings = listBindings,
                        noteMargin = noteMargin.takeUnless { state.isChapterStudyBeside },
                        // Why: the header's listen button is always there, in both reading modes.
                        isListenShortcutShown = false,
                        isRulerBarShown = true,
                        // Why: the notices lie over the bottom of the text, where the ruler's bar and the listening chip float.
                        bottomLiftPx = noticesHeightPx,
                        onEvent = onEvent,
                        onListeningEvent = onListeningEvent,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (state.hasBottomNotice) {
                        ReadBottomNoticesColumn(
                            state = state,
                            onEvent = onEvent,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .widthIn(max = readBannerMaxWidth)
                                .onSizeChanged { size -> shownNoticesHeightPx = size.height.toFloat() }
                                .padding(
                                    horizontal = 24.dp,
                                    vertical = 20.dp,
                                ),
                        )
                    }
                }
                rememberMiniPlayer(listening)?.let { player ->
                    ListeningMiniPlayerCard(
                        player = player,
                        onEvent = onListeningEvent,
                    )
                }
            }
        }
    }
}

@Composable
internal fun ReadColumnContent(
    state: ReadUiState,
    listening: ReadListeningUiState,
    listState: LazyListState,
    listBindings: ReadListBindings,
    noteMargin: NoteMarginState?,
    isListenShortcutShown: Boolean,
    isRulerBarShown: Boolean,
    bottomLiftPx: () -> Float,
    onEvent: (ReadUiEvent) -> Unit,
    onListeningEvent: (ReadListeningUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Why: the chapter skeletons pulse only while a neighbouring chapter is loading.
    val skeletonPulse = if (state.isLoadingPreviousChapter ||
        state.isLoadingNextChapter
    ) {
        rememberSkeletonPulse()
    } else {
        null
    }
    val isRulerShown = state.isRulerOverText
    // Why: the listening chip floats at the same place, so it rises over the margin's bar while that is there.
    var marginBarHeightPx by remember { mutableFloatStateOf(0f) }
    // Why: the column's box holds the text alone, so the whole of it is the band's to light.
    val rulerBandState = rememberReadingRulerBandState(
        isRulerShown = isRulerShown,
        litTopPx = { 0f },
        litBottomPx = { 0f },
    )
    BoxWithConstraints(
        modifier = if (isRulerShown) {
            modifier.readingRulerPointerFollow(
                settings = state.settings,
                bandState = rulerBandState,
                reservesBarRoom = isRulerBarShown,
            )
        } else {
            modifier
        },
        contentAlignment = Alignment.TopCenter,
    ) {
        // Why: the ruler's handle rides on the pane's edge, and only a pane about as wide as the column has it over the text.
        val isHandleOverColumn = maxWidth < readingColumnMaxWidth + rulerColumnPadding * 2
        val columnHorizontalPadding = if (isRulerShown && isHandleOverColumn) rulerColumnPadding else columnPadding
        val marginPlacement = noteMargin
            ?.takeIf { state.content is ReadContentUiState.Success && !state.hasSelection() }
            ?.let { marginState ->
                createSideNoteMargin(
                    state = marginState,
                    paneWidth = maxWidth,
                    columnMaxWidth = readingColumnMaxWidth,
                    columnPadding = columnHorizontalPadding,
                )
            }
        marginPlacement?.let { placement ->
            NoteMarginChaptersEffect(
                state = placement.state,
                chapters = (state.content as? ReadContentUiState.Success)?.chapters.orEmpty(),
            )
        }
        when (val content = state.content) {
            ReadContentUiState.Loading -> ReadLoadingContent(
                modifier = Modifier
                    .widthIn(max = readingColumnMaxWidth)
                    .fillMaxSize(),
            )

            is ReadContentUiState.Error -> ReadErrorContent(
                modifier = Modifier.fillMaxSize(),
                header = state.header,
                content = content,
                onEvent = onEvent,
            )

            is ReadContentUiState.Success -> LazyColumn(
                modifier = Modifier
                    .testTag(READ_CHAPTERS_TAG)
                    .phraseHandleDrag(
                        selection = state.phraseSelection,
                        placements = listBindings.verseTextPlacements,
                        onEvent = onEvent,
                    ).stylusHighlight(
                        state = listBindings.stylusStroke,
                        placements = listBindings.verseTextPlacements,
                        noteMarginStart = marginPlacement?.marginStart,
                        onEvent = onEvent,
                    ).then(
                        // Why: with the margin the list fills the pane, so the notes scroll with their verses.
                        if (marginPlacement == null) {
                            Modifier
                                .widthIn(max = readingColumnMaxWidth)
                                .fillMaxHeight()
                                .padding(horizontal = columnHorizontalPadding)
                        } else {
                            Modifier.fillMaxSize()
                        },
                    ),
                state = listState,
                // Why: the chapter's end scrolls clear of the ruler's floating bar.
                contentPadding = PaddingValues(
                    bottom = if (isRulerShown && isRulerBarShown) columnPadding + rulerBarReserve else columnPadding,
                ),
            ) {
                if (state.isLoadingPreviousChapter) {
                    chapterSkeletonContent(
                        position = ChapterSkeletonPosition.LEADING,
                        pulse = { skeletonPulse?.value ?: 1f },
                        modifier = Modifier.noteMarginTextPadding(marginPlacement),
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
                        noteMargin = marginPlacement,
                        isChapterStudyBeside = state.isChapterStudyBeside,
                        studyBadges = state.chapterStudyBadges,
                        isListenShortcutShown = isListenShortcutShown,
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
                        modifier = Modifier.noteMarginTextPadding(marginPlacement),
                    )
                }
            }
        }
        // Why: under the listening overlay, whose chip and finish offer are controls and stay lit.
        if (isRulerShown) {
            ReadingRulerPaneOverlay(
                settings = state.settings,
                bandState = rulerBandState,
                isPaneNarrow = false,
                reservesBarRoom = isRulerBarShown,
                // Why: the ruler is for the text; the margin stays lit, so one can write beside the lines it dims.
                modifier = Modifier.padding(end = marginPlacement?.let { maxWidth - it.marginStart } ?: 0.dp),
            )
        }
        ListeningOverlay(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset {
                    IntOffset(
                        x = 0,
                        y = -(bottomLiftPx() + if (marginPlacement == null) 0f else marginBarHeightPx).roundToInt(),
                    )
                }.widthIn(max = readingColumnMaxWidth),
            listening = listening,
            follow = listBindings.listeningFollow,
            onEvent = onEvent,
            onListeningEvent = onListeningEvent,
        )
        if (isRulerShown && isRulerBarShown) {
            ReadingRulerFloatingBar(
                settings = state.settings,
                bandState = rulerBandState,
                isPaneNarrow = false,
                liftPx = bottomLiftPx,
                onEvent = onEvent,
            )
        }
        marginPlacement?.let { placement ->
            NoteMarginBar(
                canvasGroup = placement.state.canvasGroup,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset {
                        IntOffset(
                            x = 0,
                            y = -bottomLiftPx().roundToInt(),
                        )
                    }.onSizeChanged { size -> marginBarHeightPx = size.height.toFloat() },
            )
        }
    }
}

@Composable
private fun ReadWideHeader(
    header: ReadHeaderUiModel,
    visibleChapter: ReadChapterUiModel?,
    isOpeningChapterStudy: Boolean,
    isChapterStudyBeside: Boolean,
    isStudyPaneToggleShown: Boolean,
    settings: ReaderSettingsModel,
    listening: ReadListeningUiState,
    onEvent: (ReadUiEvent) -> Unit,
    onListeningEvent: (ReadListeningUiEvent) -> Unit,
) {
    BoxWithConstraints {
        val hasRoomForTitle = maxWidth >= titleMinColumnWidth
        val bookId = visibleChapter?.chapter?.bookId ?: header.bookId
        val chapterNumber = visibleChapter?.chapter?.chapterNumber ?: header.chapterNumber
        Row(
            modifier = Modifier.fillMaxWidth().padding(
                horizontal = 4.dp,
                vertical = 8.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ReadBackButton(onClick = { onEvent(ReadUiEvent.OnArrowBackClick) })
            if (hasRoomForTitle) {
                Text(
                    modifier = Modifier.weight(1f),
                    text = getVerseReferenceLabel(
                        bookId = bookId,
                        chapterNumber = chapterNumber,
                        verseNumbers = emptyList(),
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
            if (listening.isAvailable) {
                val chapter = ChapterLocationModel(
                    bookId = bookId,
                    chapterNumber = chapterNumber,
                )
                val player = listening.player?.takeIf { it.chapter == chapter }
                ListenToggleButton(
                    isActive = player != null,
                    isPlaying = player?.status == ListeningStatusModel.PLAYING,
                    onClick = {
                        onListeningEvent(
                            ReadListeningUiEvent.OnListenClick(
                                chapter = chapter,
                                source = ListeningEntrySource.HEADER,
                            ),
                        )
                    },
                )
            }
            ReadStatusPill(
                isRead = visibleChapter?.isRead ?: header.isChapterRead,
                isCompact = true,
                onClick = {
                    onEvent(
                        ReadUiEvent.ToggleReadStatus(
                            bookId = bookId,
                            chapterNumber = chapterNumber,
                        ),
                    )
                },
            )
            if (!isChapterStudyBeside) {
                ChapterStudyPill(
                    isLoading = isOpeningChapterStudy,
                    onClick = {
                        onEvent(
                            ReadUiEvent.OnChapterStudyClick(
                                bookId = bookId,
                                chapterNumber = chapterNumber,
                                source = ChapterStudyEntrySource.TOP_BAR,
                            ),
                        )
                    },
                )
            }
            BibleVersionChip(
                versionName = header.versionAbbreviation,
                onClick = { onEvent(ReadUiEvent.ManageBibleVersions) },
            )
            ReaderAppearanceButton(onClick = { onEvent(ReadUiEvent.OnAppearanceClick) })
            ReadMoreOptionsButton(
                settings = settings,
                isAppearanceInMenu = false,
                onEvent = onEvent,
            )
            if (isStudyPaneToggleShown) {
                StudyPaneToggleButton(
                    isOpen = isChapterStudyBeside,
                    onEvent = onEvent,
                )
            }
        }
    }
}

// Why: the selected verses' panel takes the margin's place, even in a window with room for both.
private fun ReadUiState.hasSelection(): Boolean = phraseSelection != null ||
    (content as? ReadContentUiState.Success)?.chapters.orEmpty().any { chapter -> chapter.verses.any { it.isSelected } }
