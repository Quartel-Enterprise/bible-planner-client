package com.quare.bibleplanner.windows.bridge.screen.reader

import com.quare.bibleplanner.core.books.domain.model.BibleDownloadProblemModel
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyBadgeModel
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import com.quare.bibleplanner.core.model.font.ReaderFont
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.PresetHighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.VersePosition
import com.quare.bibleplanner.feature.read.domain.model.ReadNavigationSuggestionModel
import com.quare.bibleplanner.feature.read.domain.model.ReadNavigationSuggestionsModel
import com.quare.bibleplanner.feature.read.domain.model.ReaderFocusAid
import com.quare.bibleplanner.feature.read.domain.model.ReaderSettingsModel
import com.quare.bibleplanner.feature.read.presentation.appearance.ReaderAppearanceUiEvent
import com.quare.bibleplanner.feature.read.presentation.appearance.ReaderAppearanceUiState
import com.quare.bibleplanner.feature.read.presentation.model.ChapterStudyEntrySource
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterStudyBadgeUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadContentUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadHeaderUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadPhraseUiEvent
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiEvent
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReaderMoreOption
import com.quare.bibleplanner.feature.read.presentation.model.VerseFocusUiModel
import com.quare.bibleplanner.feature.read.presentation.model.VerseHighlightRangeUiModel
import com.quare.bibleplanner.feature.read.presentation.model.VerseNoteMarkPosition
import com.quare.bibleplanner.feature.read.presentation.model.VerseNoteMarkUiModel
import com.quare.bibleplanner.feature.read.presentation.model.VersePhraseSpanUiModel
import com.quare.bibleplanner.feature.read.presentation.model.VersePick
import com.quare.bibleplanner.feature.read.presentation.model.VerseUiModel
import com.quare.bibleplanner.windows.bridge.screen.connection.ConnectionCause
import com.quare.bibleplanner.windows.bridge.screen.verses.HighlightColorState
import com.quare.bibleplanner.windows.bridge.screen.versions.DownloadState
import com.quare.bibleplanner.windows.bridge.screen.versions.DownloadStatus
import software.quare.loadable.Loadable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class ReaderMapperTest {
    private val mapper = ReaderMapper(getDayId = { day -> day.dayNumber })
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
        isDownloadStalled = true,
        problem = null,
        readableVersionId = null,
        isResumedWhenFixed = false,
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
                    versionId = "NVI",
                    isRead = true,
                    freeStudiesLeft = null,
                    verses = listOf(
                        VerseState(
                            number = 1,
                            heading = "A heading",
                            text = "A verse",
                            isSelected = false,
                            highlight = null,
                            highlightRanges = emptyList(),
                            selectedPhrase = null,
                            noteIcon = NoteIcon.None,
                        ),
                        VerseState(
                            number = 2,
                            heading = null,
                            text = "Another verse",
                            isSelected = false,
                            highlight = null,
                            highlightRanges = emptyList(),
                            selectedPhrase = null,
                            noteIcon = NoteIcon.None,
                        ),
                    ),
                ),
                ReaderChapterState(
                    bookId = "LEV",
                    chapterNumber = 2,
                    versionId = "NVI",
                    isRead = false,
                    freeStudiesLeft = null,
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
                isStalled = true,
                problem = null,
                canReadDownloaded = false,
                isResumedWhenFixed = false,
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
                isNoteIconEnabled = true,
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
                isNoteIconEnabled = true,
                ruler = null,
            ),
            readerSettings,
        )
    }

    @Test
    fun `GIVEN the ruler off with any lines saved WHEN mapping the state THEN there is no ruler`() {
        // Given
        val states = (1..4).map { lines ->
            state(
                settings = settings(
                    isRulerEnabled = false,
                    rulerLines = lines,
                ),
            )
        }

        // When
        val rulers = states.mapNotNull { state -> mapper.mapState(state).settings.ruler }

        // Then
        assertEquals(emptyList(), rulers)
    }

    @Test
    fun `GIVEN the ruler on with each number of lines WHEN mapping the state THEN only its ends stop a step`() {
        // Given
        val states = (1..4).map { lines ->
            state(
                settings = settings(
                    isRulerEnabled = true,
                    rulerLines = lines,
                ),
            )
        }

        // When
        val rulers = states.map { state -> mapper.mapState(state).settings.ruler }

        // Then
        assertEquals(
            listOf<RulerState?>(
                RulerState(
                    lines = 1,
                    canShrink = false,
                    canGrow = true,
                ),
                RulerState(
                    lines = 2,
                    canShrink = true,
                    canGrow = true,
                ),
                RulerState(
                    lines = 3,
                    canShrink = true,
                    canGrow = true,
                ),
                RulerState(
                    lines = 4,
                    canShrink = true,
                    canGrow = false,
                ),
            ),
            rulers,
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
    fun `GIVEN a reader opening a study and one that is not WHEN mapping the state THEN only one says so`() {
        // Given
        val states = listOf(true, false).map { isOpening -> state(isOpeningChapterStudy = isOpening) }

        // When
        val flags = states.map { state -> mapper.mapState(state).isOpeningStudy }

        // Then
        assertEquals(listOf(true, false), flags)
    }

    @Test
    fun `GIVEN a study badge of a chapter WHEN mapping the state THEN only that chapter says how many are left`() {
        // Given
        val state = state(
            content = loadedContent,
            chapterStudyBadges = listOf(
                studyBadge(
                    chapterNumber = 2,
                    badge = ChapterStudyBadgeModel.Free(3),
                ),
                studyBadge(
                    bookId = BookId.NUM,
                    chapterNumber = 1,
                    badge = ChapterStudyBadgeModel.Free(3),
                ),
            ),
        )

        // When
        val freeStudiesLeft = mapper.mapState(state).chapters.map(ReaderChapterState::freeStudiesLeft)

        // Then
        assertEquals(listOf(null, 3), freeStudiesLeft)
    }

    @Test
    fun `GIVEN studies that take no free one WHEN mapping the state THEN no chapter says how many are left`() {
        // Given
        val state = state(
            content = loadedContent,
            chapterStudyBadges = listOf(
                studyBadge(
                    chapterNumber = 1,
                    badge = ChapterStudyBadgeModel.Pro,
                ),
                studyBadge(
                    chapterNumber = 2,
                    badge = ChapterStudyBadgeModel.Generated,
                ),
            ),
        )

        // When
        val freeStudiesLeft = mapper.mapState(state).chapters.map(ReaderChapterState::freeStudiesLeft)

        // Then
        assertEquals(listOf(null, null), freeStudiesLeft)
    }

    @Test
    fun `GIVEN each place a study opens from WHEN opening it THEN sends the chapter with that place`() {
        // Given
        val sources = ChapterStudyEntrySource.entries

        // When
        val events = sources.map { source ->
            mapper.mapEventOrNull(
                event = ReaderEvent.OpenStudy(
                    bookId = BookId.LEV,
                    chapterNumber = 2,
                    source = source,
                ),
                state = state(content = loadedContent),
            )
        }

        // Then
        assertEquals(
            sources.map<ChapterStudyEntrySource, ReadUiEvent?> { source ->
                ReadUiEvent.OnChapterStudyClick(
                    bookId = BookId.LEV,
                    chapterNumber = 2,
                    source = source,
                )
            },
            events,
        )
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
    fun `GIVEN a reader with the banner of a day and one without WHEN mapping the state THEN only one has its id`() {
        // Given
        val states = listOf(
            PlanDayLocationModel(
                weekNumber = 1,
                dayNumber = 4,
                readingPlanType = ReadingPlanType.BOOKS,
            ),
            null,
        ).map { day -> state(dayCompletionBanner = day) }

        // When
        val completedDays = states.map { state -> mapper.mapState(state).completedDay }

        // Then
        assertEquals(listOf(4, null), completedDays)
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
    fun `GIVEN a chapter heard to its end WHEN marking it THEN it is marked and never toggled`() {
        // Given
        val event = ReaderEvent.MarkHeard(
            bookId = BookId.LEV,
            chapterNumber = 2,
        )

        // When
        val mapped = mapper.mapEventOrNull(
            event = event,
            state = state(content = loadedContent),
        )

        // Then
        assertEquals(
            ReadUiEvent.OnListeningMarkReadClick(
                bookId = BookId.LEV,
                chapterNumber = 2,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN the events without a lookup WHEN mapping THEN each becomes the one of the shared ViewModel`() {
        // Given
        val readerEvents = listOf(
            ReaderEvent.Back,
            ReaderEvent.OpenAppearance,
            ReaderEvent.OpenVersions,
            ReaderEvent.OpenAnnotations,
            ReaderEvent.Download,
            ReaderEvent.ReachStart,
            ReaderEvent.ReachEnd,
            ReaderEvent.FinishFocus,
            ReaderEvent.DismissCompletion,
            ReaderEvent.StepRuler(delta = -1),
            ReaderEvent.StepRuler(delta = 1),
            ReaderEvent.DismissRuler,
            ReaderEvent.ReadDownloaded,
            ReaderEvent.ConnectionFixed,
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
                ReadUiEvent.OnMoreOptionSelect(ReaderMoreOption.ANNOTATIONS),
                ReadUiEvent.OnDownloadSelectedVersionClick,
                ReadUiEvent.OnReachedStart,
                ReadUiEvent.OnReachedEnd,
                ReadUiEvent.OnVerseFocusShown,
                ReadUiEvent.OnDayCompletionBannerDismissed,
                ReadUiEvent.OnRulerLinesStep(delta = -1),
                ReadUiEvent.OnRulerLinesStep(delta = 1),
                ReadUiEvent.OnRulerDismissClick,
                ReadUiEvent.OnReadInDownloadedVersionClick,
                ReadUiEvent.OnConnectionFixed,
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
                isNoteIconEnabled = true,
                isRulerEnabled = true,
                rulerLines = 2,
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
                    isNoteIconEnabled = true,
                    ruler = RulerState(
                        lines = 2,
                        canShrink = true,
                        canGrow = true,
                    ),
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
            AppearanceEvent.SetNoteIcon(isEnabled = true),
            AppearanceEvent.SetNoteIcon(isEnabled = false),
            AppearanceEvent.SetRuler(isEnabled = true),
            AppearanceEvent.SetRuler(isEnabled = false),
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
                ReaderAppearanceUiEvent.OnNoteIconChange(true),
                ReaderAppearanceUiEvent.OnNoteIconChange(false),
                ReaderAppearanceUiEvent.OnFocusAidChange(ReaderFocusAid.RULER),
                ReaderAppearanceUiEvent.OnFocusAidChange(ReaderFocusAid.NONE),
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

    @Test
    fun `GIVEN a selected verse beside another WHEN mapping the state THEN only that one is selected`() {
        // Given
        val verses = listOf(
            verse(
                number = 1,
                isSelected = true,
            ),
            verse(number = 2),
        )

        // When
        val mapped = mapVerses(verses)

        // Then
        assertEquals(listOf(true, false), mapped.map(VerseState::isSelected))
    }

    @Test
    fun `GIVEN a highlighted verse with highlighted phrases WHEN mapping the state THEN each keeps its color`() {
        // Given
        val verses = listOf(
            verse(
                number = 1,
                highlightColor = HighlightColor.Preset(PresetHighlightColor.GREEN),
                highlightRanges = listOf(
                    VerseHighlightRangeUiModel(
                        start = 0,
                        endExclusive = 1,
                        color = HighlightColor.Preset(PresetHighlightColor.PINK),
                    ),
                    VerseHighlightRangeUiModel(
                        start = 2,
                        endExclusive = 7,
                        color = HighlightColor.Custom(
                            hue = 200,
                            saturation = 80,
                            lightness = 60,
                        ),
                    ),
                ),
            ),
        )

        // When
        val verse = mapVerses(verses).single()

        // Then
        assertEquals(presetState("green"), verse.highlight)
        assertEquals(
            listOf(
                HighlightRangeState(
                    start = 0,
                    end = 1,
                    color = presetState("pink"),
                ),
                HighlightRangeState(
                    start = 2,
                    end = 7,
                    color = HighlightColorState(
                        key = "c:200:60",
                        hue = 200,
                        saturation = 80,
                        lightness = 60,
                    ),
                ),
            ),
            verse.highlightRanges,
        )
    }

    @Test
    fun `GIVEN a phrase selected in one verse WHEN mapping the state THEN only that verse has its span`() {
        // Given
        val verses = listOf(
            verse(
                number = 1,
                selectedPhrase = VersePhraseSpanUiModel(
                    start = 2,
                    endExclusive = 7,
                ),
            ),
            verse(number = 2),
        )

        // When
        val mapped = mapVerses(verses)

        // Then
        assertEquals(
            listOf(
                PhraseSpanState(
                    start = 2,
                    end = 7,
                ),
                null,
            ),
            mapped.map(VerseState::selectedPhrase),
        )
        assertEquals(listOf(false, false), mapped.map(VerseState::isSelected))
    }

    @Test
    fun `GIVEN a typed note at each position WHEN mapping the state THEN only where its icon goes has the text one`() {
        // Given
        val verses = VerseNoteMarkPosition.entries.map { position ->
            verse(
                number = position.ordinal + 1,
                noteMark = noteMark(position = position),
            )
        }

        // When
        val icons = mapVerses(verses).map(VerseState::noteIcon)

        // Then
        assertEquals(
            // SINGLE, FIRST, MIDDLE, LAST
            listOf(NoteIcon.Text, NoteIcon.Text, NoteIcon.None, NoteIcon.None),
            icons,
        )
    }

    @Test
    fun `GIVEN a handwritten note at each position WHEN mapping the state THEN only where its icon goes has its own`() {
        // Given
        val verses = VerseNoteMarkPosition.entries.map { position ->
            verse(
                number = position.ordinal + 1,
                noteMark = noteMark(
                    position = position,
                    isHandwritten = true,
                ),
            )
        }

        // When
        val icons = mapVerses(verses).map(VerseState::noteIcon)

        // Then
        assertEquals(
            // SINGLE, FIRST, MIDDLE, LAST
            listOf(NoteIcon.Handwritten, NoteIcon.Handwritten, NoteIcon.None, NoteIcon.None),
            icons,
        )
    }

    @Test
    fun `GIVEN a verse on screen WHEN clicking its number THEN sends it with the chapter on screen`() {
        // Given
        val state = state(content = loadedContent)

        // When
        val event = mapper.mapEventOrNull(
            event = ReaderEvent.ClickVerse(
                bookId = BookId.LEV,
                chapterNumber = 1,
                verseNumber = 2,
                pick = null,
            ),
            state = state,
        )

        // Then
        assertEquals(
            ReadUiEvent.OnVerseClick(
                chapter = chapterRef(1),
                verseNumber = 2,
            ),
            event,
        )
    }

    @Test
    fun `GIVEN each pick WHEN clicking the number and the text of a verse THEN both send it`() {
        // Given
        val state = state(content = loadedContent)

        // When
        val events = VersePick.entries
            .flatMap { pick ->
                listOf(
                    ReaderEvent.ClickVerse(
                        bookId = BookId.LEV,
                        chapterNumber = 1,
                        verseNumber = 2,
                        pick = pick,
                    ),
                    ReaderEvent.ClickWord(
                        bookId = BookId.LEV,
                        chapterNumber = 1,
                        position = WordPosition(
                            verseNumber = 1,
                            offset = 3,
                        ),
                        pick = pick,
                    ),
                )
            }.map { event ->
                mapper.mapEventOrNull(
                    event = event,
                    state = state,
                )
            }

        // Then
        assertEquals(
            VersePick.entries.flatMap<VersePick, ReadUiEvent?> { pick ->
                listOf(
                    ReadUiEvent.OnVersePick(
                        chapter = chapterRef(1),
                        verseNumber = 2,
                        pick = pick,
                    ),
                    ReadPhraseUiEvent.OnVerseTextPick(
                        chapter = chapterRef(1),
                        position = VersePosition(
                            verseNumber = 1,
                            offset = 3,
                        ),
                        pick = pick,
                    ),
                )
            },
            events,
        )
    }

    @Test
    fun `GIVEN a verse or a chapter that is not on screen WHEN clicking the verse THEN there is no event`() {
        // Given
        val state = state(content = loadedContent)
        val readerEvents = listOf(
            ReaderEvent.ClickVerse(
                bookId = BookId.LEV,
                chapterNumber = 1,
                verseNumber = 3,
                pick = null,
            ),
            ReaderEvent.ClickVerse(
                bookId = BookId.LEV,
                chapterNumber = 2,
                verseNumber = 1,
                pick = null,
            ),
            ReaderEvent.ClickVerse(
                bookId = BookId.LEV,
                chapterNumber = 3,
                verseNumber = 1,
                pick = null,
            ),
            ReaderEvent.ClickVerse(
                bookId = BookId.EXO,
                chapterNumber = 1,
                verseNumber = 1,
                pick = null,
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
    fun `GIVEN a chapter on screen WHEN clicking holding and dragging its text THEN each has its chapter and points`() {
        // Given
        val state = state(content = loadedContent)
        val readerEvents = textEvents(
            bookId = BookId.LEV,
            chapterNumber = 1,
        )

        // When
        val events = readerEvents.map { event ->
            mapper.mapEventOrNull(
                event = event,
                state = state,
            )
        }

        // Then
        val start = VersePosition(
            verseNumber = 1,
            offset = 3,
        )
        val end = VersePosition(
            verseNumber = 2,
            offset = 7,
        )
        assertEquals(
            listOf<ReadUiEvent?>(
                ReadPhraseUiEvent.OnVerseTextClick(
                    chapter = chapterRef(1),
                    position = start,
                ),
                ReadPhraseUiEvent.OnVerseTextHold(
                    chapter = chapterRef(1),
                    position = start,
                ),
                ReadPhraseUiEvent.OnPhraseDrag(
                    chapter = chapterRef(1),
                    start = start,
                    end = end,
                ),
            ),
            events,
        )
    }

    @Test
    fun `GIVEN chapters that are not on screen WHEN clicking holding and dragging their text THEN there is no event`() {
        // Given
        val state = state(content = loadedContent)
        val readerEvents = textEvents(
            bookId = BookId.LEV,
            chapterNumber = 3,
        ) + textEvents(
            bookId = BookId.EXO,
            chapterNumber = 1,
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
    fun `GIVEN a note on the same verse of two chapters WHEN opening each THEN sends the note of that chapter`() {
        // Given
        val firstNote = noteMark(
            position = VerseNoteMarkPosition.SINGLE,
            noteId = "note-1",
        )
        val secondNote = noteMark(
            position = VerseNoteMarkPosition.FIRST,
            noteId = "note-2",
        )
        val state = state(
            content = ReadContentUiState.Success(
                chapters = listOf(firstNote, secondNote).mapIndexed { index, note ->
                    chapter(
                        chapterNumber = index + 1,
                        isRead = false,
                        verses = listOf(
                            verse(number = 1),
                            verse(
                                number = 2,
                                noteMark = note,
                            ),
                        ),
                    )
                },
            ),
        )

        // When
        val events = listOf(1, 2).map { chapterNumber ->
            mapper.mapEventOrNull(
                event = ReaderEvent.OpenNote(
                    bookId = BookId.LEV,
                    chapterNumber = chapterNumber,
                    verseNumber = 2,
                ),
                state = state,
            )
        }

        // Then
        assertEquals(
            listOf<ReadUiEvent?>(
                ReadUiEvent.OnNoteIconClick(
                    chapter = chapterRef(1),
                    noteMark = firstNote,
                ),
                ReadUiEvent.OnNoteIconClick(
                    chapter = chapterRef(2),
                    noteMark = secondNote,
                ),
            ),
            events,
        )
    }

    @Test
    fun `GIVEN no note on the verse or no such verse or chapter WHEN opening its note THEN there is no event`() {
        // Given
        val state = stateWithVerses(
            listOf(
                verse(
                    number = 1,
                    noteMark = noteMark(position = VerseNoteMarkPosition.SINGLE),
                ),
                verse(number = 2),
            ),
        )
        val readerEvents = listOf(
            ReaderEvent.OpenNote(
                bookId = BookId.LEV,
                chapterNumber = 1,
                verseNumber = 2,
            ),
            ReaderEvent.OpenNote(
                bookId = BookId.LEV,
                chapterNumber = 1,
                verseNumber = 3,
            ),
            ReaderEvent.OpenNote(
                bookId = BookId.LEV,
                chapterNumber = 2,
                verseNumber = 1,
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
    fun `GIVEN a download the connection keeps from going on WHEN mapping the state THEN names each cause`() {
        // Given
        val states = ConnectionFailureCause.entries.map { cause ->
            state(content = chapterNotFound.copy(problem = BibleDownloadProblemModel.Connection(cause)))
        }

        // When
        val problems = states.map { state -> mapper.mapState(state).missingChapter?.problem }

        // Then
        assertEquals(
            listOf<ChapterProblemState?>(
                ChapterProblemState(ConnectionCause.Server),
                ChapterProblemState(ConnectionCause.Offline),
                ChapterProblemState(ConnectionCause.Unconfirmed),
                ChapterProblemState(ConnectionCause.SlowNetwork),
                ChapterProblemState(ConnectionCause.CaptivePortal),
                ChapterProblemState(ConnectionCause.WrongClock),
            ),
            problems,
        )
    }

    @Test
    fun `GIVEN a device without storage for the download WHEN mapping the state THEN the problem has no cause`() {
        // Given
        val state = state(content = chapterNotFound.copy(problem = BibleDownloadProblemModel.NoStorage))

        // When
        val problem = mapper.mapState(state).missingChapter?.problem

        // Then
        assertEquals(ChapterProblemState(cause = null), problem)
    }

    @Test
    fun `GIVEN another version to read and a download to resume WHEN mapping the state THEN says both`() {
        // Given
        val state = state(
            content = chapterNotFound.copy(
                readableVersionId = "NVI",
                isResumedWhenFixed = true,
            ),
        )

        // When
        val missingChapter = mapper.mapState(state).missingChapter

        // Then
        assertEquals(true, missingChapter?.canReadDownloaded)
        assertEquals(true, missingChapter?.isResumedWhenFixed)
    }

    private fun presetState(key: String): HighlightColorState = HighlightColorState(
        key = key,
        hue = null,
        saturation = null,
        lightness = null,
    )

    private fun chapterRef(chapterNumber: Int): ChapterRef = ChapterRef(
        bibleVersionId = "NVI",
        bookId = BookId.LEV,
        chapterNumber = chapterNumber,
    )

    private fun textEvents(
        bookId: BookId,
        chapterNumber: Int,
    ): List<ReaderEvent> {
        val start = WordPosition(
            verseNumber = 1,
            offset = 3,
        )
        return listOf(
            ReaderEvent.ClickWord(
                bookId = bookId,
                chapterNumber = chapterNumber,
                position = start,
                pick = null,
            ),
            ReaderEvent.HoldWord(
                bookId = bookId,
                chapterNumber = chapterNumber,
                position = start,
            ),
            ReaderEvent.DragPhrase(
                bookId = bookId,
                chapterNumber = chapterNumber,
                start = start,
                end = WordPosition(
                    verseNumber = 2,
                    offset = 7,
                ),
            ),
        )
    }

    private fun chapter(
        chapterNumber: Int,
        isRead: Boolean,
        verses: List<VerseUiModel>,
    ): ReadChapterUiModel = ReadChapterUiModel(
        chapter = chapterRef(chapterNumber),
        isRead = isRead,
        verses = verses,
    )

    private fun verse(
        number: Int,
        heading: String? = null,
        text: String = "A verse",
        isSelected: Boolean = false,
        highlightColor: HighlightColor? = null,
        highlightRanges: List<VerseHighlightRangeUiModel> = emptyList(),
        selectedPhrase: VersePhraseSpanUiModel? = null,
        noteMark: VerseNoteMarkUiModel? = null,
    ): VerseUiModel = VerseUiModel(
        number = number,
        heading = heading,
        text = text,
        isSelected = isSelected,
        highlightColor = highlightColor,
        highlightRanges = highlightRanges,
        selectedPhrase = selectedPhrase,
        isSaved = false,
        noteMark = noteMark,
    )

    private fun noteMark(
        position: VerseNoteMarkPosition,
        noteId: String = "note-1",
        isHandwritten: Boolean = false,
    ): VerseNoteMarkUiModel = VerseNoteMarkUiModel(
        noteId = noteId,
        noteVerseNumbers = listOf(1, 2, 3),
        position = position,
        isHandwritten = isHandwritten,
    )

    private fun stateWithVerses(verses: List<VerseUiModel>): ReadUiState = state(
        content = ReadContentUiState.Success(
            chapters = listOf(
                chapter(
                    chapterNumber = 1,
                    isRead = false,
                    verses = verses,
                ),
            ),
        ),
    )

    private fun mapVerses(verses: List<VerseUiModel>): List<VerseState> =
        mapper.mapState(stateWithVerses(verses)).chapters.flatMap(ReaderChapterState::verses)

    private fun settings(
        fontSizeSp: Float = 17.5f,
        font: ReaderFont = ReaderFont.LORA,
        isVerticalReadingEnabled: Boolean = false,
        isNoteIconEnabled: Boolean = false,
        isRulerEnabled: Boolean = false,
        rulerLines: Int = 1,
    ): ReaderSettingsModel = ReaderSettingsModel(
        fontSizeSp = fontSizeSp,
        font = font,
        isRulerEnabled = isRulerEnabled,
        rulerLines = rulerLines,
        isFocusedVerseEnabled = false,
        isVerticalReadingEnabled = isVerticalReadingEnabled,
        isNoteIconEnabled = isNoteIconEnabled,
    )

    private fun studyBadge(
        chapterNumber: Int,
        badge: ChapterStudyBadgeModel,
        bookId: BookId = BookId.LEV,
    ): ReadChapterStudyBadgeUiModel = ReadChapterStudyBadgeUiModel(
        chapter = ChapterLocationModel(
            bookId = bookId,
            chapterNumber = chapterNumber,
        ),
        badge = badge,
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
        dayCompletionBanner: PlanDayLocationModel? = null,
        verseFocus: VerseFocusUiModel? = null,
        isOpeningChapterStudy: Boolean = false,
        chapterStudyBadges: List<ReadChapterStudyBadgeUiModel> = emptyList(),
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
        dayCompletionBanner = dayCompletionBanner,
        verseFocus = verseFocus,
        isOpeningChapterStudy = isOpeningChapterStudy,
        isChapterStudyBeside = false,
        isStudyPaneToggleShown = false,
        chapterStudyBadge = null,
        chapterStudyBadges = chapterStudyBadges,
        phraseSelection = null,
        phraseHighlightNotice = null,
        isPhraseHintShown = false,
    )
}
