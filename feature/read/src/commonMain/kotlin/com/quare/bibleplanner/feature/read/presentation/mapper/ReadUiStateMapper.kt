package com.quare.bibleplanner.feature.read.presentation.mapper

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.model.font.ReaderFont
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseSelection
import com.quare.bibleplanner.feature.read.domain.model.ReadNavigationSuggestionsModel
import com.quare.bibleplanner.feature.read.domain.model.ReaderFontSize
import com.quare.bibleplanner.feature.read.domain.model.ReaderRulerLines
import com.quare.bibleplanner.feature.read.domain.model.ReaderSettingsModel
import com.quare.bibleplanner.feature.read.presentation.model.PhrasePromptsUiModel
import com.quare.bibleplanner.feature.read.presentation.model.PhraseSelectionUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadContentUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadDataUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadHeaderUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiState
import com.quare.bibleplanner.feature.read.presentation.model.VersePhraseSpanUiModel
import com.quare.bibleplanner.feature.read.presentation.selection.getPhraseEnd
import com.quare.bibleplanner.feature.read.presentation.selection.getPhraseStart
import software.quare.loadable.Loadable

internal class ReadUiStateMapper {
    fun map(
        data: ReadDataUiModel,
        settings: ReaderSettingsModel,
        selection: VerseSelection?,
        overrides: Map<ChapterLocationModel, Boolean>,
        isLoadingPreviousChapter: Boolean,
        isLoadingNextChapter: Boolean,
    ): ReadUiState = ReadUiState(
        header = data.header.withReadOverride(overrides),
        content = data.content.withSelection(selection).withReadOverrides(overrides),
        settings = settings,
        isLoadingPreviousChapter = isLoadingPreviousChapter,
        isLoadingNextChapter = isLoadingNextChapter,
        dayCompletionBanner = null,
        verseFocus = null,
        isOpeningChapterStudy = false,
        isChapterStudyBeside = false,
        isStudyPaneToggleShown = false,
        chapterStudyBadge = null,
        chapterStudyBadges = emptyList(),
        phraseSelection = selection?.takeIf { it.isPhrase && data.content.isShowing(it.chapter) }?.toPhraseSelection(),
        phraseHighlightNotice = null,
        isPhraseHintShown = false,
    )

    // Why: the hint waits for the text it is about, and for the banner of the day's reading, which takes its place.
    fun mapPhrasePrompts(
        state: ReadUiState,
        prompts: PhrasePromptsUiModel,
    ): ReadUiState = state.copy(
        phraseHighlightNotice = prompts.highlightNotice,
        isPhraseHintShown = prompts.isHintShowable &&
            state.dayCompletionBanner == null &&
            state.content is ReadContentUiState.Success,
    )

    fun dropReconciledOverrides(
        overrides: Map<ChapterLocationModel, Boolean>,
        data: ReadDataUiModel,
    ): Map<ChapterLocationModel, Boolean> = if (overrides.isEmpty()) {
        overrides
    } else {
        overrides.filterNot { (key, override) -> data.isAuthoritativelyRead(key) == override }
    }

    fun createLoadingState(
        bookId: BookId,
        chapterNumber: Int,
        isChapterRead: Boolean,
    ): ReadUiState = ReadUiState(
        header = ReadHeaderUiModel(
            bookId = bookId,
            chapterNumber = chapterNumber,
            isChapterRead = isChapterRead,
            navigationSuggestions = ReadNavigationSuggestionsModel(
                previous = null,
                next = null,
            ),
            versionAbbreviation = Loadable.Loading,
        ),
        content = ReadContentUiState.Loading,
        settings = ReaderSettingsModel(
            fontSizeSp = ReaderFontSize.DEFAULT,
            font = ReaderFont.LORA,
            isRulerEnabled = false,
            rulerLines = ReaderRulerLines.DEFAULT,
            isFocusedVerseEnabled = false,
            isVerticalReadingEnabled = false,
            isNoteIconEnabled = true,
        ),
        isLoadingPreviousChapter = false,
        isLoadingNextChapter = false,
        dayCompletionBanner = null,
        verseFocus = null,
        isOpeningChapterStudy = false,
        isChapterStudyBeside = false,
        isStudyPaneToggleShown = false,
        chapterStudyBadge = null,
        chapterStudyBadges = emptyList(),
        phraseSelection = null,
        phraseHighlightNotice = null,
        isPhraseHintShown = false,
    )

    private fun ReadContentUiState.isShowing(chapter: ChapterRef): Boolean =
        this is ReadContentUiState.Success && chapters.any { shown -> shown.chapter == chapter }

    private fun VerseSelection.toPhraseSelection(): PhraseSelectionUiModel = PhraseSelectionUiModel(
        chapter = chapter,
        start = getPhraseStart(),
        end = getPhraseEnd(),
        quote = phraseQuote.orEmpty(),
    )

    private fun ReadHeaderUiModel.withReadOverride(overrides: Map<ChapterLocationModel, Boolean>): ReadHeaderUiModel {
        val key = ChapterLocationModel(
            bookId = bookId,
            chapterNumber = chapterNumber,
        )
        val override = overrides[key] ?: return this
        return copy(isChapterRead = override)
    }

    private fun ReadContentUiState.withReadOverrides(
        overrides: Map<ChapterLocationModel, Boolean>,
    ): ReadContentUiState = if (this !is ReadContentUiState.Success || overrides.isEmpty()) {
        this
    } else {
        copy(chapters = chapters.map { chapter -> chapter.withReadOverride(overrides) })
    }

    private fun ReadChapterUiModel.withReadOverride(overrides: Map<ChapterLocationModel, Boolean>): ReadChapterUiModel {
        val key = ChapterLocationModel(
            bookId = chapter.bookId,
            chapterNumber = chapter.chapterNumber,
        )
        val override = overrides[key] ?: return this
        return copy(isRead = override)
    }

    private fun ReadDataUiModel.isAuthoritativelyRead(key: ChapterLocationModel): Boolean? {
        if (header.bookId == key.bookId && header.chapterNumber == key.chapterNumber) return header.isChapterRead
        return (content as? ReadContentUiState.Success)
            ?.chapters
            ?.firstOrNull { it.chapter.bookId == key.bookId && it.chapter.chapterNumber == key.chapterNumber }
            ?.isRead
    }

    private fun ReadContentUiState.withSelection(selection: VerseSelection?): ReadContentUiState =
        if (this !is ReadContentUiState.Success) {
            this
        } else {
            copy(chapters = chapters.map { chapter -> chapter.withSelection(selection) })
        }

    private fun ReadChapterUiModel.withSelection(selection: VerseSelection?): ReadChapterUiModel {
        val ownSelection = selection?.takeIf { it.chapter == chapter }
        val selectedVerseNumbers = ownSelection
            ?.takeUnless(VerseSelection::isPhrase)
            ?.verseNumbers
            .orEmpty()
        val phraseByVerse = ownSelection
            ?.phrase
            .orEmpty()
            .associateBy { fragment -> fragment.ref.verseNumber }
        return copy(
            verses = verses.map { verse ->
                verse.copy(
                    isSelected = verse.number in selectedVerseNumbers,
                    selectedPhrase = phraseByVerse[verse.number]?.toSpan(),
                )
            },
        )
    }

    private fun PhraseFragment.toSpan(): VersePhraseSpanUiModel = VersePhraseSpanUiModel(
        start = startOffset,
        endExclusive = endOffset,
    )
}
