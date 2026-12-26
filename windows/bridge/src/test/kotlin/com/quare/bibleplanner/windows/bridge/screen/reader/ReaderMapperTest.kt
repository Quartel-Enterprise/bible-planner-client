package com.quare.bibleplanner.windows.bridge.screen.reader

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import com.quare.bibleplanner.core.model.font.ReaderFont
import com.quare.bibleplanner.feature.read.domain.model.ReadNavigationSuggestionModel
import com.quare.bibleplanner.feature.read.domain.model.ReadNavigationSuggestionsModel
import com.quare.bibleplanner.feature.read.domain.model.ReaderSettingsModel
import com.quare.bibleplanner.feature.read.presentation.appearance.ReaderAppearanceUiEvent
import com.quare.bibleplanner.feature.read.presentation.appearance.ReaderAppearanceUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadContentUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadHeaderUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiEvent
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiState
import com.quare.bibleplanner.feature.read.presentation.model.VerseFocusUiModel
import com.quare.bibleplanner.feature.read.presentation.model.VerseUiModel
import com.quare.bibleplanner.windows.bridge.screen.versions.DownloadState
import com.quare.bibleplanner.windows.bridge.screen.versions.DownloadStatus
import software.quare.loadable.Loadable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class ReaderMapperTest {
    private val mapper = ReaderMapper()
    private val exodus40 = ReadNavigationSuggestionModel(
        bookId = BookId.EXO,
        chapterNumber = 40,
    )
    private val leviticus2 = ReadNavigationSuggestionModel(
        bookId = BookId.LEV,
        chapterNumber = 2,
    )
    private val loadedContent = ReadContentUiState.Success(
        chapters = listOf(
            chapter(
                chapterNumber = 1,
                isRead = true,
                verses = listOf(
                    verse(
                        number = 1,
                        heading = "A heading",
                        text = "A verse",
                    ),
                    verse(
                        number = 2,
                        heading = null,
                        text = "Another verse",
                    ),
                ),
            ),
            chapter(
                chapterNumber = 2,
                isRead = false,
                verses = emptyList(),
            ),
        ),
    )
    private val unknownError = ReadContentUiState.Error.Unknown(errorUiEvent = ReadUiEvent.OnRetryClick)
    private val chapterNotFound = ReadContentUiState.Error.ChapterNotFound(
        errorUiEvent = ReadUiEvent.ManageBibleVersions,
        selectedBibleVersionName = "A version",
        downloadStatus = DownloadStatusModel.InProgress.Paused(progress = 0.5f),
        versionSizeInBytes = 4_300_000,
    )

    @Test
    fun `GIVEN each content of the reader WHEN mapping the state THEN each has its own name`() {
        // Given
        val states = listOf(
            ReadContentUiState.Loading,
            loadedContent,
            unknownError,
            chapterNotFound,
        ).map { content -> state(content = content) }

        // When
        val contents = states.map { state -> mapper.mapState(state).content }

        // Then
        assertEquals(
            listOf(
                ReaderContent.Loading,
                ReaderContent.Loaded,
                ReaderContent.Failed,
                ReaderContent.ChapterMissing,
            ),
            contents,
        )
    }

    @Test
    fun `GIVEN loaded chapters WHEN mapping the state THEN gets their verses in order and no missing chapter`() {
        // Given
        val state = state(content = loadedContent)

        // When
        val readerState = mapper.mapState(state)

        // Then
        assertEquals(
            listOf(
                ReaderChapterState(
                    bookId = "LEV",
                    chapterNumber = 1,
                    isRead = true,
                    verses = listOf(
                        VerseState(
                            number = 1,
                            heading = "A heading",
                            text = "A verse",
                        ),
                        VerseState(
                            number = 2,
                            heading = null,
                            text = "Another verse",
                        ),
                    ),
                ),
                ReaderChapterState(
                    bookId = "LEV",
                    chapterNumber = 2,
                    isRead = false,
                    verses = emptyList(),
                ),
            ),
            readerState.chapters,
        )
        assertNull(readerState.missingChapter)
    }

    @Test
    fun `GIVEN a chapter that is not on the device WHEN mapping the state THEN says what to download`() {
        // Given
        val state = state(content = chapterNotFound)

        // When
        val readerState = mapper.mapState(state)

        // Then
        assertEquals(
            MissingChapterState(
                versionName = "A version",
                download = DownloadState(
                    status = DownloadStatus.Paused,
                    progress = 0.5f,
                    progressText = "50",
                ),
                sizeInBytes = 4_300_000,
            ),
            readerState.missingChapter,
        )
        assertEquals(emptyList(), readerState.chapters)
    }

    @Test
    fun `GIVEN a missing chapter of a version without a size WHEN mapping the state THEN the size is null`() {
        // Given
        val state = state(content = chapterNotFound.copy(versionSizeInBytes = null))

        // When
        val missingChapter = mapper.mapState(state).missingChapter

        // Then
        assertEquals("A version", missingChapter?.versionName)
        assertNull(missingChapter?.sizeInBytes)
    }

    @Test
    fun `GIVEN a reader that loads and one that failed WHEN mapping the state THEN there is no chapter of any kind`() {
        // Given
        val states = listOf(ReadContentUiState.Loading, unknownError).map { content -> state(content = content) }

        // When
        val readerStates = states.map(mapper::mapState)

        // Then
        assertEquals(emptyList(), readerStates.flatMap(ReaderState::chapters))
        assertEquals(emptyList(), readerStates.mapNotNull(ReaderState::missingChapter))
    }

    @Test
    fun `GIVEN a header WHEN mapping the state THEN gets its chapter with the ones around it and the version`() {
        // Given
        val state = state(
            isChapterRead = true,
            previous = exodus40,
            next = leviticus2,
            versionAbbreviation = Loadable.Loaded("NVI"),
        )

        // When
        val readerState = mapper.mapState(state)

        // Then
        assertEquals("LEV", readerState.bookId)
        assertEquals(1, readerState.chapterNumber)
        assertEquals(true, readerState.isChapterRead)
        assertEquals(
            ChapterLinkState(
                bookId = "EXO",
                chapterNumber = 40,
            ),
            readerState.previous,
        )
        assertEquals(
            ChapterLinkState(
                bookId = "LEV",
                chapterNumber = 2,
            ),
            readerState.next,
        )
        assertEquals("NVI", readerState.versionAbbreviation)
    }

    @Test
    fun `GIVEN the two ends of the Bible WHEN mapping the state THEN each has no link past it`() {
        // Given
        val states = listOf(
            state(
                previous = null,
                next = leviticus2,
            ),
            state(
                previous = exodus40,
                next = null,
            ),
        )

        // When
        val (first, last) = states.map(mapper::mapState)

        // Then
        assertNull(first.previous)
        assertEquals(2, first.next?.chapterNumber)
        assertEquals(40, last.previous?.chapterNumber)
        assertNull(last.next)
    }

    @Test
    fun `GIVEN a version that loads WHEN mapping the state THEN it has no abbreviation`() {
        // Given
        val state = state(versionAbbreviation = Loadable.Loading)

        // When
        val readerState = mapper.mapState(state)

        // Then
        assertNull(readerState.versionAbbreviation)
    }

    @Test
    fun `GIVEN the reader settings WHEN mapping the state THEN gets the ones the app draws with`() {
        // Given
        val state = state(
            settings = settings(
                fontSizeSp = 20.5f,
                font = ReaderFont.BITTER,
                isVerticalReadingEnabled = true,
            ),
        )

        // When
        val readerSettings = mapper.mapState(state).settings

        // Then
        assertEquals(
            ReaderSettingsState(
                fontSize = 20.5f,
                font = ReaderFont.BITTER,
                isVerticalReadingEnabled = true,
            ),
            readerSettings,
        )
    }

    @Test
    fun `GIVEN a chapter loading at each edge WHEN mapping the state THEN only the flag of that edge is set`() {
        // Given
        val states = listOf(
            state(isLoadingPreviousChapter = true),
            state(isLoadingNextChapter = true),
        )

        // When
        val flags = states.map(mapper::mapState).map { readerState ->
            readerState.isLoadingPreviousChapter to readerState.isLoadingNextChapter
        }

        // Then
        assertEquals(listOf(true to false, false to true), flags)
    }

    @Test
    fun `GIVEN a reader opened on some verses and one that was not WHEN mapping the state THEN only one has a focus`() {
        // Given
        val states = listOf(
            VerseFocusUiModel(
                bookId = BookId.LEV,
                chapterNumber = 2,
                verseNumbers = listOf(4, 5),
            ),
            null,
        ).map { focus -> state(verseFocus = focus) }

        // When
        val focuses = states.map { state -> mapper.mapState(state).focus }

        // Then
        assertEquals(
            listOf(
                VerseFocusState(
                    bookId = "LEV",
                    chapterNumber = 2,
                    verseNumbers = listOf(4, 5),
                ),
                null,
            ),
            focuses,
        )
    }

    @Test
    fun `GIVEN chapters around this one WHEN opening them THEN each sends the suggestion of the state`() {
        // Given
        val state = state(
            previous = exodus40,
            next = leviticus2,
        )

        // When
        val events = listOf(ReaderEvent.OpenPrevious, ReaderEvent.OpenNext).map { event ->
            mapper.mapEventOrNull(
                event = event,
                state = state,
            )
        }

        // Then
        assertEquals(
            listOf<ReadUiEvent?>(
                ReadUiEvent.OnNavigationSuggestionClick(exodus40),
                ReadUiEvent.OnNavigationSuggestionClick(leviticus2),
            ),
            events,
        )
    }

    @Test
    fun `GIVEN no chapters around this one WHEN opening them THEN there is no event`() {
        // Given
        val state = state(
            previous = null,
            next = null,
        )

        // When
        val events = listOf(ReaderEvent.OpenPrevious, ReaderEvent.OpenNext).mapNotNull { event ->
            mapper.mapEventOrNull(
                event = event,
                state = state,
            )
        }

        // Then
        assertEquals(emptyList(), events)
    }

    @Test
    fun `GIVEN errors with their own retry WHEN retrying THEN sends the event each carries`() {
        // Given
        val retries = listOf(ReadUiEvent.OnRetryClick, ReadUiEvent.OnDownloadSelectedVersionClick)

        // When
        val events = retries.map { retry ->
            mapper.mapEventOrNull(
                event = ReaderEvent.Retry,
                state = state(content = ReadContentUiState.Error.Unknown(errorUiEvent = retry)),
            )
        }

        // Then
        assertEquals<List<ReadUiEvent?>>(retries, events)
    }

    @Test
    fun `GIVEN contents without an unknown error WHEN retrying THEN there is no event`() {
        // Given
        val contents = listOf(ReadContentUiState.Loading, loadedContent, chapterNotFound)

        // When
        val events = contents.mapNotNull { content ->
            mapper.mapEventOrNull(
                event = ReaderEvent.Retry,
                state = state(content = content),
            )
        }

        // Then
        assertEquals(emptyList(), events)
    }

    @Test
    fun `GIVEN a chapter on screen WHEN showing it THEN reports it as the visible one`() {
        // Given
        val state = state(content = loadedContent)

        // When
        val event = mapper.mapEventOrNull(
            event = ReaderEvent.ShowChapter(
                bookId = BookId.LEV,
                chapterNumber = 2,
            ),
            state = state,
        )

        // Then
        assertEquals(
            ReadUiEvent.OnVisibleChapterChanged(
                bookId = BookId.LEV,
                chapterNumber = 2,
            ),
            event,
        )
    }

    @Test
    fun `GIVEN a chapter or a book that is not on screen WHEN showing it THEN there is no event`() {
        // Given
        val state = state(content = loadedContent)
        val readerEvents = listOf(
            ReaderEvent.ShowChapter(
                bookId = BookId.LEV,
                chapterNumber = 3,
            ),
            ReaderEvent.ShowChapter(
                bookId = BookId.EXO,
                chapterNumber = 2,
            ),
        )

        // When
        val events = readerEvents.mapNotNull { event ->
            mapper.mapEventOrNull(
                event = event,
                state = state,
            )
        }

        // Then
        assertEquals(emptyList(), events)
    }

    @Test
    fun `GIVEN contents without chapters WHEN showing the chapter of the route THEN there is no event`() {
        // Given
        val contents = listOf(ReadContentUiState.Loading, unknownError, chapterNotFound)

        // When
        val events = contents.mapNotNull { content ->
            mapper.mapEventOrNull(
                event = ReaderEvent.ShowChapter(
                    bookId = BookId.LEV,
                    chapterNumber = 1,
                ),
                state = state(content = content),
            )
        }

        // Then
        assertEquals(emptyList(), events)
    }

    @Test
    fun `GIVEN a chapter on screen and one that is not WHEN toggling them THEN both are toggled`() {
        // Given
        val state = state(content = loadedContent)
        val readerEvents = listOf(
            ReaderEvent.ToggleRead(
                bookId = BookId.LEV,
                chapterNumber = 2,
            ),
            ReaderEvent.ToggleRead(
                bookId = BookId.REV,
                chapterNumber = 22,
            ),
        )

        // When
        val events = readerEvents.map { event ->
            mapper.mapEventOrNull(
                event = event,
                state = state,
            )
        }

        // Then
        assertEquals(
            listOf<ReadUiEvent?>(
                ReadUiEvent.ToggleReadStatus(
                    bookId = BookId.LEV,
                    chapterNumber = 2,
                ),
                ReadUiEvent.ToggleReadStatus(
                    bookId = BookId.REV,
                    chapterNumber = 22,
                ),
            ),
            events,
        )
    }

    @Test
    fun `GIVEN the events without a lookup WHEN mapping THEN each becomes the one of the shared ViewModel`() {
        // Given
        val readerEvents = listOf(
            ReaderEvent.Back,
            ReaderEvent.OpenAppearance,
            ReaderEvent.OpenVersions,
            ReaderEvent.Download,
            ReaderEvent.ReachStart,
            ReaderEvent.ReachEnd,
            ReaderEvent.FinishFocus,
        )

        // When
        val events = readerEvents.map { event ->
            mapper.mapEventOrNull(
                event = event,
                state = state(),
            )
        }

        // Then
        assertEquals(
            listOf<ReadUiEvent?>(
                ReadUiEvent.OnArrowBackClick,
                ReadUiEvent.OnAppearanceClick,
                ReadUiEvent.ManageBibleVersions,
                ReadUiEvent.OnDownloadSelectedVersionClick,
                ReadUiEvent.OnReachedStart,
                ReadUiEvent.OnReachedEnd,
                ReadUiEvent.OnVerseFocusShown,
            ),
            events,
        )
    }

    @Test
    fun `GIVEN the appearance WHEN mapping it THEN gets the settings with the sizes and the fonts to pick from`() {
        // Given
        val uiState = ReaderAppearanceUiState(
            settings = settings(
                fontSizeSp = 20.5f,
                font = ReaderFont.BITTER,
                isVerticalReadingEnabled = true,
            ),
            isFontMenuExpanded = false,
        )

        // When
        val appearance = mapper.mapAppearance(uiState)

        // Then
        assertEquals(
            AppearanceState(
                settings = ReaderSettingsState(
                    fontSize = 20.5f,
                    font = ReaderFont.BITTER,
                    isVerticalReadingEnabled = true,
                ),
                minFontSize = 14f,
                maxFontSize = 24f,
                fontSizeStep = 0.5f,
                fonts = listOf(
                    ReaderFont.LORA,
                    ReaderFont.LITERATA,
                    ReaderFont.GARAMOND,
                    ReaderFont.CRIMSON,
                    ReaderFont.BITTER,
                    ReaderFont.SYSTEM,
                    ReaderFont.NUNITO,
                    ReaderFont.ATKINSON,
                    ReaderFont.DYSLEXIC,
                ),
            ),
            appearance,
        )
    }

    @Test
    fun `GIVEN every appearance event WHEN mapping THEN each becomes the one of the shared ViewModel`() {
        // Given
        val appearanceEvents = listOf(
            AppearanceEvent.ChangeFontSize(fontSize = 18.5f),
            AppearanceEvent.CommitFontSize(fontSize = 19f),
            AppearanceEvent.SelectFont(ReaderFont.NUNITO),
            AppearanceEvent.SetVerticalReading(isEnabled = true),
            AppearanceEvent.SetVerticalReading(isEnabled = false),
            AppearanceEvent.Dismiss,
        )

        // When
        val events = appearanceEvents.map(mapper::mapAppearanceEvent)

        // Then
        assertEquals(
            listOf(
                ReaderAppearanceUiEvent.OnFontSizeChange(18.5f),
                ReaderAppearanceUiEvent.OnFontSizeChangeFinished(19f),
                ReaderAppearanceUiEvent.OnFontClick(ReaderFont.NUNITO),
                ReaderAppearanceUiEvent.OnVerticalReadingChange(true),
                ReaderAppearanceUiEvent.OnVerticalReadingChange(false),
                ReaderAppearanceUiEvent.OnDismiss,
            ),
            events,
        )
    }

    @Test
    fun `GIVEN font sizes outside the range WHEN changing and committing them THEN each is brought into it`() {
        // Given
        val appearanceEvents = listOf(
            AppearanceEvent.ChangeFontSize(fontSize = 13.5f),
            AppearanceEvent.ChangeFontSize(fontSize = 24.5f),
            AppearanceEvent.CommitFontSize(fontSize = -1f),
            AppearanceEvent.CommitFontSize(fontSize = 100f),
        )

        // When
        val events = appearanceEvents.map(mapper::mapAppearanceEvent)

        // Then
        assertEquals(
            listOf<ReaderAppearanceUiEvent>(
                ReaderAppearanceUiEvent.OnFontSizeChange(14f),
                ReaderAppearanceUiEvent.OnFontSizeChange(24f),
                ReaderAppearanceUiEvent.OnFontSizeChangeFinished(14f),
                ReaderAppearanceUiEvent.OnFontSizeChangeFinished(24f),
            ),
            events,
        )
    }

    private fun chapter(
        chapterNumber: Int,
        isRead: Boolean,
        verses: List<VerseUiModel>,
    ): ReadChapterUiModel = ReadChapterUiModel(
        chapter = ChapterRef(
            bibleVersionId = "NVI",
            bookId = BookId.LEV,
            chapterNumber = chapterNumber,
        ),
        isRead = isRead,
        verses = verses,
    )

    private fun verse(
        number: Int,
        heading: String?,
        text: String,
    ): VerseUiModel = VerseUiModel(
        number = number,
        heading = heading,
        text = text,
        isSelected = false,
        highlightColor = null,
        highlightRanges = emptyList(),
        selectedPhrase = null,
        isSaved = false,
        noteMark = null,
    )

    private fun settings(
        fontSizeSp: Float = 17.5f,
        font: ReaderFont = ReaderFont.LORA,
        isVerticalReadingEnabled: Boolean = false,
    ): ReaderSettingsModel = ReaderSettingsModel(
        fontSizeSp = fontSizeSp,
        font = font,
        isRulerEnabled = false,
        rulerLines = 1,
        isFocusedVerseEnabled = false,
        isVerticalReadingEnabled = isVerticalReadingEnabled,
        isNoteIconEnabled = false,
    )

    private fun state(
        content: ReadContentUiState = ReadContentUiState.Loading,
        isChapterRead: Boolean = false,
        previous: ReadNavigationSuggestionModel? = null,
        next: ReadNavigationSuggestionModel? = null,
        versionAbbreviation: Loadable<String> = Loadable.Loading,
        settings: ReaderSettingsModel = settings(),
        isLoadingPreviousChapter: Boolean = false,
        isLoadingNextChapter: Boolean = false,
        verseFocus: VerseFocusUiModel? = null,
    ): ReadUiState = ReadUiState(
        header = ReadHeaderUiModel(
            bookId = BookId.LEV,
            chapterNumber = 1,
            isChapterRead = isChapterRead,
            navigationSuggestions = ReadNavigationSuggestionsModel(
                previous = previous,
                next = next,
            ),
            versionAbbreviation = versionAbbreviation,
        ),
        content = content,
        settings = settings,
        isLoadingPreviousChapter = isLoadingPreviousChapter,
        isLoadingNextChapter = isLoadingNextChapter,
        dayCompletionBanner = null,
        verseFocus = verseFocus,
        isOpeningChapterStudy = false,
        isChapterStudyBeside = false,
        isStudyPaneToggleShown = false,
        chapterStudyBadge = null,
        chapterStudyBadges = emptyList(),
        phraseSelection = null,
        phraseHighlightNotice = null,
        isPhraseHintShown = false,
    )
}
