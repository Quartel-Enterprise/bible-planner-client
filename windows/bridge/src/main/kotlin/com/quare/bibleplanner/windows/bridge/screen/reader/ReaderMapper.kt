package com.quare.bibleplanner.windows.bridge.screen.reader

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.font.ReaderFont
import com.quare.bibleplanner.feature.read.domain.model.ReadNavigationSuggestionModel
import com.quare.bibleplanner.feature.read.domain.model.ReaderFontSize
import com.quare.bibleplanner.feature.read.domain.model.ReaderSettingsModel
import com.quare.bibleplanner.feature.read.presentation.appearance.ReaderAppearanceUiEvent
import com.quare.bibleplanner.feature.read.presentation.appearance.ReaderAppearanceUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadContentUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiEvent
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiState
import com.quare.bibleplanner.windows.bridge.screen.versions.toState

internal class ReaderMapper {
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
            chapters = (content as? ReadContentUiState.Success)?.chapters.orEmpty().map(::mapChapter),
            missingChapter = (content as? ReadContentUiState.Error.ChapterNotFound)?.let(::mapMissingChapter),
            settings = mapSettings(state.settings),
            isLoadingPreviousChapter = state.isLoadingPreviousChapter,
            isLoadingNextChapter = state.isLoadingNextChapter,
            focus = state.verseFocus?.let { focus ->
                VerseFocusState(
                    bookId = focus.bookId.name,
                    chapterNumber = focus.chapterNumber,
                    verseNumbers = focus.verseNumbers,
                )
            },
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

            ReaderEvent.OpenPrevious -> suggestions.previous?.let(ReadUiEvent::OnNavigationSuggestionClick)

            ReaderEvent.OpenNext -> suggestions.next?.let(ReadUiEvent::OnNavigationSuggestionClick)

            ReaderEvent.OpenAppearance -> ReadUiEvent.OnAppearanceClick

            ReaderEvent.OpenVersions -> ReadUiEvent.ManageBibleVersions

            ReaderEvent.Download -> ReadUiEvent.OnDownloadSelectedVersionClick

            is ReaderEvent.ShowChapter ->
                ReadUiEvent
                    .OnVisibleChapterChanged(
                        bookId = event.bookId,
                        chapterNumber = event.chapterNumber,
                    ).takeIf {
                        state.hasChapter(
                            bookId = event.bookId,
                            chapterNumber = event.chapterNumber,
                        )
                    }

            ReaderEvent.ReachStart -> ReadUiEvent.OnReachedStart

            ReaderEvent.ReachEnd -> ReadUiEvent.OnReachedEnd

            ReaderEvent.FinishFocus -> ReadUiEvent.OnVerseFocusShown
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

        AppearanceEvent.Dismiss -> ReaderAppearanceUiEvent.OnDismiss
    }

    private fun Float.toFontSize(): Float = coerceIn(ReaderFontSize.MIN, ReaderFontSize.MAX)

    private fun ReadUiState.hasChapter(
        bookId: BookId,
        chapterNumber: Int,
    ): Boolean = (content as? ReadContentUiState.Success)?.chapters.orEmpty().any { chapter ->
        chapter.chapter.bookId == bookId && chapter.chapter.chapterNumber == chapterNumber
    }

    private fun mapLink(suggestion: ReadNavigationSuggestionModel): ChapterLinkState = ChapterLinkState(
        bookId = suggestion.bookId.name,
        chapterNumber = suggestion.chapterNumber,
    )

    private fun mapChapter(chapter: ReadChapterUiModel): ReaderChapterState = ReaderChapterState(
        bookId = chapter.chapter.bookId.name,
        chapterNumber = chapter.chapter.chapterNumber,
        isRead = chapter.isRead,
        verses = chapter.verses.map { verse ->
            VerseState(
                number = verse.number,
                heading = verse.heading,
                text = verse.text,
            )
        },
    )

    private fun mapMissingChapter(error: ReadContentUiState.Error.ChapterNotFound): MissingChapterState =
        MissingChapterState(
            versionName = error.selectedBibleVersionName,
            download = error.downloadStatus.toState(),
            sizeInBytes = error.versionSizeInBytes,
        )

    private fun mapSettings(settings: ReaderSettingsModel): ReaderSettingsState = ReaderSettingsState(
        fontSize = settings.fontSizeSp,
        font = settings.font,
        isVerticalReadingEnabled = settings.isVerticalReadingEnabled,
    )
}
