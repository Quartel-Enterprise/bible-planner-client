package com.quare.bibleplanner.windows.bridge.screen.reader

import com.quare.bibleplanner.core.books.domain.model.BibleDownloadProblemModel
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyBadgeModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.model.font.ReaderFont
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.verseannotations.domain.model.VersePosition
import com.quare.bibleplanner.feature.read.domain.model.ReadNavigationSuggestionModel
import com.quare.bibleplanner.feature.read.domain.model.ReaderFocusAid
import com.quare.bibleplanner.feature.read.domain.model.ReaderFontSize
import com.quare.bibleplanner.feature.read.domain.model.ReaderRulerLines
import com.quare.bibleplanner.feature.read.domain.model.ReaderSettingsModel
import com.quare.bibleplanner.feature.read.presentation.appearance.ReaderAppearanceUiEvent
import com.quare.bibleplanner.feature.read.presentation.appearance.ReaderAppearanceUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterStudyBadgeUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadContentUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadPhraseUiEvent
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiEvent
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReaderMoreOption
import com.quare.bibleplanner.feature.read.presentation.model.VerseNoteMarkUiModel
import com.quare.bibleplanner.feature.read.presentation.model.VerseUiModel
import com.quare.bibleplanner.feature.read.presentation.model.findStudyBadgeOrNull
import com.quare.bibleplanner.windows.bridge.screen.connection.toState
import com.quare.bibleplanner.windows.bridge.screen.verses.toState
import com.quare.bibleplanner.windows.bridge.screen.versions.toState

internal class ReaderMapper(
    private val getDayId: (PlanDayLocationModel) -> Int,
) {
    fun mapState(state: ReadUiState): ReaderState {
        val header = state.header
        val content = state.content
        return ReaderState(
            bookId = header.bookId.name,
            chapterNumber = header.chapterNumber,
            isChapterRead = header.isChapterRead,
            previous = header.navigationSuggestions.previous?.let(::mapLink),
            next = header.navigationSuggestions.next?.let(::mapLink),
            versionAbbreviation = header.loadedVersionAbbreviation,
            content = when (content) {
                ReadContentUiState.Loading -> ReaderContent.Loading
                is ReadContentUiState.Success -> ReaderContent.Loaded
                is ReadContentUiState.Error.Unknown -> ReaderContent.Failed
                is ReadContentUiState.Error.ChapterNotFound -> ReaderContent.ChapterMissing
            },
            chapters = (content as? ReadContentUiState.Success)?.chapters.orEmpty().map { chapter ->
                mapChapter(
                    chapter = chapter,
                    studyBadges = state.chapterStudyBadges,
                )
            },
            missingChapter = (content as? ReadContentUiState.Error.ChapterNotFound)?.let(::mapMissingChapter),
            settings = mapSettings(state.settings),
            isLoadingPreviousChapter = state.isLoadingPreviousChapter,
            isLoadingNextChapter = state.isLoadingNextChapter,
            isOpeningStudy = state.isOpeningChapterStudy,
            focus = state.verseFocus?.let { focus ->
                VerseFocusState(
                    bookId = focus.bookId.name,
                    chapterNumber = focus.chapterNumber,
                    verseNumbers = focus.verseNumbers,
                )
            },
            completedDay = state.dayCompletionBanner?.let(getDayId),
        )
    }

    // Why: null for what the state no longer has: a chapter around this one, an error to retry or a chapter on screen.
    fun mapEventOrNull(
        event: ReaderEvent,
        state: ReadUiState,
    ): ReadUiEvent? {
        val suggestions = state.header.navigationSuggestions
        return when (event) {
            ReaderEvent.Back -> ReadUiEvent.OnArrowBackClick

            // Why: the error says what its retry does, as on the other UIs.
            ReaderEvent.Retry -> (state.content as? ReadContentUiState.Error.Unknown)?.errorUiEvent

            is ReaderEvent.ToggleRead -> ReadUiEvent.ToggleReadStatus(
                bookId = event.bookId,
                chapterNumber = event.chapterNumber,
            )

            is ReaderEvent.MarkHeard -> ReadUiEvent.OnListeningMarkReadClick(
                bookId = event.bookId,
                chapterNumber = event.chapterNumber,
            )

            ReaderEvent.OpenPrevious -> suggestions.previous?.let(ReadUiEvent::OnNavigationSuggestionClick)

            ReaderEvent.OpenNext -> suggestions.next?.let(ReadUiEvent::OnNavigationSuggestionClick)

            ReaderEvent.OpenAppearance -> ReadUiEvent.OnAppearanceClick

            ReaderEvent.OpenVersions -> ReadUiEvent.ManageBibleVersions

            ReaderEvent.OpenAnnotations -> ReadUiEvent.OnMoreOptionSelect(ReaderMoreOption.ANNOTATIONS)

            is ReaderEvent.StepRuler -> ReadUiEvent.OnRulerLinesStep(event.delta)

            ReaderEvent.DismissRuler -> ReadUiEvent.OnRulerDismissClick

            ReaderEvent.Download -> ReadUiEvent.OnDownloadSelectedVersionClick

            ReaderEvent.ReadDownloaded -> ReadUiEvent.OnReadInDownloadedVersionClick

            ReaderEvent.ConnectionFixed -> ReadUiEvent.OnConnectionFixed

            is ReaderEvent.ShowChapter ->
                ReadUiEvent
                    .OnVisibleChapterChanged(
                        bookId = event.bookId,
                        chapterNumber = event.chapterNumber,
                    ).takeIf {
                        state.findChapterOrNull(
                            bookId = event.bookId,
                            chapterNumber = event.chapterNumber,
                        ) != null
                    }

            is ReaderEvent.ClickVerse ->
                state
                    .findChapterOrNull(
                        bookId = event.bookId,
                        chapterNumber = event.chapterNumber,
                    )?.takeIf { chapter -> chapter.hasVerse(event.verseNumber) }
                    ?.let { chapter ->
                        event.pick?.let { pick ->
                            ReadUiEvent.OnVersePick(
                                chapter = chapter.chapter,
                                verseNumber = event.verseNumber,
                                pick = pick,
                            )
                        } ?: ReadUiEvent.OnVerseClick(
                            chapter = chapter.chapter,
                            verseNumber = event.verseNumber,
                        )
                    }

            is ReaderEvent.ClickWord -> state.mapInChapter(event.bookId, event.chapterNumber) { chapter ->
                val position = event.position.toPosition()
                event.pick?.let { pick ->
                    ReadPhraseUiEvent.OnVerseTextPick(
                        chapter = chapter,
                        position = position,
                        pick = pick,
                    )
                } ?: ReadPhraseUiEvent.OnVerseTextClick(
                    chapter = chapter,
                    position = position,
                )
            }

            is ReaderEvent.HoldWord -> state.mapInChapter(event.bookId, event.chapterNumber) { chapter ->
                ReadPhraseUiEvent.OnVerseTextHold(
                    chapter = chapter,
                    position = event.position.toPosition(),
                )
            }

            is ReaderEvent.DragPhrase -> state.mapInChapter(event.bookId, event.chapterNumber) { chapter ->
                ReadPhraseUiEvent.OnPhraseDrag(
                    chapter = chapter,
                    start = event.start.toPosition(),
                    end = event.end.toPosition(),
                )
            }

            is ReaderEvent.OpenStudy -> ReadUiEvent.OnChapterStudyClick(
                bookId = event.bookId,
                chapterNumber = event.chapterNumber,
                source = event.source,
            )

            is ReaderEvent.OpenNote -> mapOpenNoteOrNull(event, state)

            ReaderEvent.ReachStart -> ReadUiEvent.OnReachedStart

            ReaderEvent.ReachEnd -> ReadUiEvent.OnReachedEnd

            ReaderEvent.FinishFocus -> ReadUiEvent.OnVerseFocusShown

            ReaderEvent.DismissCompletion -> ReadUiEvent.OnDayCompletionBannerDismissed
        }
    }

    fun mapAppearance(state: ReaderAppearanceUiState): AppearanceState = AppearanceState(
        settings = mapSettings(state.settings),
        minFontSize = ReaderFontSize.MIN,
        maxFontSize = ReaderFontSize.MAX,
        fontSizeStep = ReaderFontSize.STEP,
        fonts = ReaderFont.entries,
    )

    fun mapAppearanceEvent(event: AppearanceEvent): ReaderAppearanceUiEvent = when (event) {
        is AppearanceEvent.ChangeFontSize -> ReaderAppearanceUiEvent.OnFontSizeChange(event.fontSize.toFontSize())

        is AppearanceEvent.CommitFontSize -> ReaderAppearanceUiEvent.OnFontSizeChangeFinished(
            event.fontSize.toFontSize(),
        )

        is AppearanceEvent.SelectFont -> ReaderAppearanceUiEvent.OnFontClick(event.font)

        is AppearanceEvent.SetVerticalReading -> ReaderAppearanceUiEvent.OnVerticalReadingChange(event.isEnabled)

        is AppearanceEvent.SetNoteIcon -> ReaderAppearanceUiEvent.OnNoteIconChange(event.isEnabled)

        is AppearanceEvent.SetRuler -> ReaderAppearanceUiEvent.OnFocusAidChange(
            if (event.isEnabled) ReaderFocusAid.RULER else ReaderFocusAid.NONE,
        )

        AppearanceEvent.Dismiss -> ReaderAppearanceUiEvent.OnDismiss
    }

    private fun Float.toFontSize(): Float = coerceIn(ReaderFontSize.MIN, ReaderFontSize.MAX)

    private fun mapOpenNoteOrNull(
        event: ReaderEvent.OpenNote,
        state: ReadUiState,
    ): ReadUiEvent? {
        val chapter = state.findChapterOrNull(
            bookId = event.bookId,
            chapterNumber = event.chapterNumber,
        ) ?: return null
        val noteMark = chapter.verses.find { verse -> verse.number == event.verseNumber }?.noteMark ?: return null
        return ReadUiEvent.OnNoteIconClick(
            chapter = chapter.chapter,
            noteMark = noteMark,
        )
    }

    private fun ReadUiState.mapInChapter(
        bookId: BookId,
        chapterNumber: Int,
        map: (ChapterRef) -> ReadUiEvent,
    ): ReadUiEvent? = findChapterOrNull(
        bookId = bookId,
        chapterNumber = chapterNumber,
    )?.chapter?.let(map)

    private fun ReadUiState.findChapterOrNull(
        bookId: BookId,
        chapterNumber: Int,
    ): ReadChapterUiModel? = (content as? ReadContentUiState.Success)?.chapters?.find { chapter ->
        chapter.chapter.bookId == bookId && chapter.chapter.chapterNumber == chapterNumber
    }

    private fun ReadChapterUiModel.hasVerse(number: Int): Boolean = verses.any { verse -> verse.number == number }

    private fun WordPosition.toPosition(): VersePosition = VersePosition(
        verseNumber = verseNumber,
        offset = offset,
    )

    private fun mapLink(suggestion: ReadNavigationSuggestionModel): ChapterLinkState = ChapterLinkState(
        bookId = suggestion.bookId.name,
        chapterNumber = suggestion.chapterNumber,
    )

    private fun mapChapter(
        chapter: ReadChapterUiModel,
        studyBadges: List<ReadChapterStudyBadgeUiModel>,
    ): ReaderChapterState = ReaderChapterState(
        bookId = chapter.chapter.bookId.name,
        chapterNumber = chapter.chapter.chapterNumber,
        versionId = chapter.chapter.bibleVersionId,
        isRead = chapter.isRead,
        freeStudiesLeft = (
            studyBadges.findStudyBadgeOrNull(
                chapter.chapter,
            ) as? ChapterStudyBadgeModel.Free
        )?.remaining,
        verses = chapter.verses.map(::mapVerse),
    )

    private fun mapVerse(verse: VerseUiModel): VerseState = VerseState(
        number = verse.number,
        heading = verse.heading,
        text = verse.text,
        isSelected = verse.isSelected,
        highlight = verse.highlightColor?.toState(),
        highlightRanges = verse.highlightRanges.map { range ->
            HighlightRangeState(
                start = range.start,
                end = range.endExclusive,
                color = range.color.toState(),
            )
        },
        selectedPhrase = verse.selectedPhrase?.let { span ->
            PhraseSpanState(
                start = span.start,
                end = span.endExclusive,
            )
        },
        noteIcon = verse.noteMark.toNoteIcon(),
    )

    private fun VerseNoteMarkUiModel?.toNoteIcon(): NoteIcon = when {
        this?.position?.hasIcon != true -> NoteIcon.None
        isHandwritten -> NoteIcon.Handwritten
        else -> NoteIcon.Text
    }

    private fun mapMissingChapter(error: ReadContentUiState.Error.ChapterNotFound): MissingChapterState =
        MissingChapterState(
            versionName = error.selectedBibleVersionName,
            download = error.downloadStatus.toState(),
            sizeInBytes = error.versionSizeInBytes,
            isStalled = error.isDownloadStalled,
            problem = error.problem?.let(::mapChapterProblem),
            canReadDownloaded = error.readableVersionId != null,
            isResumedWhenFixed = error.isResumedWhenFixed,
        )

    private fun mapChapterProblem(problem: BibleDownloadProblemModel): ChapterProblemState = ChapterProblemState(
        cause = when (problem) {
            is BibleDownloadProblemModel.Connection -> problem.cause.toState()
            BibleDownloadProblemModel.NoStorage -> null
        },
    )

    private fun mapSettings(settings: ReaderSettingsModel): ReaderSettingsState = ReaderSettingsState(
        fontSize = settings.fontSizeSp,
        font = settings.font,
        isVerticalReadingEnabled = settings.isVerticalReadingEnabled,
        isNoteIconEnabled = settings.isNoteIconEnabled,
        ruler = if (settings.isRulerEnabled) {
            RulerState(
                lines = settings.rulerLines,
                canShrink = settings.rulerLines > ReaderRulerLines.MIN,
                canGrow = settings.rulerLines < ReaderRulerLines.MAX,
            )
        } else {
            null
        },
    )
}
