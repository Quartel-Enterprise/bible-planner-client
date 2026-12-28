package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.quare.bibleplanner.core.books.util.getBookName
import com.quare.bibleplanner.core.books.util.getVerseReferenceLabel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningWordTargetModel
import com.quare.bibleplanner.feature.read.domain.model.ReaderSettingsModel
import com.quare.bibleplanner.feature.read.presentation.component.VerseFlash
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiEvent
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiState
import com.quare.bibleplanner.feature.read.presentation.model.ChapterStudyEntrySource
import com.quare.bibleplanner.feature.read.presentation.model.PhraseSelectionUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterStudyBadgeUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadHeaderUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiEvent
import com.quare.bibleplanner.feature.read.presentation.screen.component.toUntrimmed
import com.quare.bibleplanner.feature.read.presentation.screen.content.shouldListChapterStudyCard

/*
 * Why: vertical reading emits every chapter into one list, so the next chapter is already below
 * and the chapter arrows are dropped.
 */
internal fun LazyListScope.chapterContent(
    chapter: ReadChapterUiModel,
    header: ReadHeaderUiModel,
    settings: ReaderSettingsModel,
    phraseSelection: PhraseSelectionUiModel?,
    placements: VerseTextPlacements,
    stylusStroke: StylusStrokeState,
    noteMargin: NoteMarginPlacement?,
    isChapterStudyBeside: Boolean,
    studyBadges: List<ReadChapterStudyBadgeUiModel>,
    isListenShortcutShown: Boolean,
    isReadPillShown: Boolean,
    focusedVerseNumber: Int?,
    verseFlash: VerseFlash,
    listening: ReadListeningUiState,
    onEvent: (ReadUiEvent) -> Unit,
    onListeningEvent: (ReadListeningUiEvent) -> Unit,
) {
    val listeningPlayer = listening.player
        ?.takeIf { player ->
            player.chapter.bookId == chapter.chapter.bookId &&
                player.chapter.chapterNumber == chapter.chapter.chapterNumber &&
                player.status != ListeningStatusModel.FINISHED
        }
    val listeningVerseNumber = listeningPlayer?.verseNumber
    // Why: the word's range belongs to the narrated version's text, so a reader showing another version marks none.
    val spokenWord = listeningPlayer
        ?.takeIf { player -> player.bibleVersionId.equals(chapter.chapter.bibleVersionId, ignoreCase = true) }
        ?.spokenWord
    val headerKey = "chapter-header-${chapter.chapter.bookId}-${chapter.chapter.chapterNumber}"
    item(key = headerKey) {
        NoteMarginRow(
            rowKey = headerKey,
            placement = noteMargin,
            margin = { NoteMarginLabel() },
        ) {
            Column {
                ChapterHeader(
                    bookName = chapter.chapter.bookId.getBookName(),
                    chapterNumber = chapter.chapter.chapterNumber,
                    isBookNameSpoken = spokenWord == ListeningWordTargetModel.ChapterBook,
                    isChapterNumberSpoken = spokenWord == ListeningWordTargetModel.ChapterNumber,
                )
                if (listening.isAvailable && isListenShortcutShown) {
                    ChapterListenShortcutPill(
                        chapter = chapter,
                        listening = listening,
                        onListeningEvent = onListeningEvent,
                    )
                }
            }
        }
    }
    items(
        count = chapter.verses.size,
        key = { index ->
            getVerseItemKey(
                chapter = chapter.chapter,
                verseNumber = chapter.verses[index].number,
            )
        },
    ) { index ->
        val verse = chapter.verses[index]
        val flashFocus = verseFlash.focus
        val isFlashing = flashFocus != null &&
            flashFocus.bookId == chapter.chapter.bookId &&
            flashFocus.chapterNumber == chapter.chapter.chapterNumber &&
            verse.number in flashFocus.verseNumbers
        val chapterPhrase = phraseSelection?.takeIf { phrase -> phrase.chapter == chapter.chapter }
        val phraseStart = chapterPhrase?.start?.takeIf { it.verseNumber == verse.number }?.offset
        val phraseEnd = chapterPhrase?.end?.takeIf { it.verseNumber == verse.number }?.offset
        NoteMarginRow(
            // Why: a handle hangs under its line, over the verse below, which would otherwise be drawn on top of it.
            modifier = Modifier.zIndex(if (phraseStart == null && phraseEnd == null) 0f else 1f),
            rowKey = getVerseItemKey(
                chapter = chapter.chapter,
                verseNumber = verse.number,
            ),
            placement = noteMargin,
            margin = { marginState ->
                NoteMarginCell(
                    state = marginState,
                    chapter = chapter.chapter,
                    verseNumber = verse.number,
                )
            },
        ) {
            VerseRow(
                chapter = chapter.chapter,
                verse = verse,
                phraseStart = phraseStart,
                phraseEnd = phraseEnd,
                settings = settings,
                // Why: the note itself is beside the verse.
                isNoteMarkShown = noteMargin == null && settings.isNoteIconEnabled,
                placements = placements,
                stylusStroke = stylusStroke,
                onPhraseEvent = onEvent,
                flashAlpha = verseFlash.alpha.takeIf { isFlashing },
                isDimmed = focusedVerseNumber != null && focusedVerseNumber != verse.number,
                isListening = verse.number == listeningVerseNumber,
                listeningHeadingWord = (spokenWord as? ListeningWordTargetModel.Heading)
                    ?.range
                    ?.takeIf { verse.number == listeningVerseNumber },
                listeningWord = (spokenWord as? ListeningWordTargetModel.Verse)
                    ?.range
                    ?.takeIf { verse.number == listeningVerseNumber }
                    ?.toUntrimmed(verse.text),
                onClick = {
                    onEvent(
                        ReadUiEvent.OnVerseClick(
                            chapter = chapter.chapter,
                            verseNumber = verse.number,
                        ),
                    )
                },
                onNoteIconClick = { noteMark ->
                    onEvent(
                        ReadUiEvent.OnNoteIconClick(
                            chapter = chapter.chapter,
                            noteMark = noteMark,
                        ),
                    )
                },
            )
        }
    }
    if (shouldListChapterStudyCard(isChapterStudyBeside)) {
        item(key = "chapter-study-${chapter.chapter.bookId}-${chapter.chapter.chapterNumber}") {
            val chapterLabel = getVerseReferenceLabel(
                bookId = chapter.chapter.bookId,
                chapterNumber = chapter.chapter.chapterNumber,
                verseNumbers = emptyList(),
            )
            ChapterStudyEntryCard(
                chapterLabel = chapterLabel.takeIf { settings.isVerticalReadingEnabled },
                badge = studyBadges
                    .firstOrNull { badge ->
                        badge.chapter.bookId == chapter.chapter.bookId &&
                            badge.chapter.chapterNumber == chapter.chapter.chapterNumber
                    }?.badge,
                onClick = {
                    onEvent(
                        ReadUiEvent.OnChapterStudyClick(
                            bookId = chapter.chapter.bookId,
                            chapterNumber = chapter.chapter.chapterNumber,
                            source = ChapterStudyEntrySource.CHAPTER_END,
                        ),
                    )
                },
                modifier = Modifier.noteMarginTextPadding(noteMargin).padding(top = 40.dp),
            )
        }
    }
    item(key = "chapter-end-${chapter.chapter.bookId}-${chapter.chapter.chapterNumber}") {
        ChapterEndNavigationRow(
            suggestions = header.navigationSuggestions.takeIf { !settings.isVerticalReadingEnabled },
            isRead = chapter.isRead,
            isReadPillShown = isReadPillShown,
            onReadClick = {
                onEvent(
                    ReadUiEvent.ToggleReadStatus(
                        bookId = chapter.chapter.bookId,
                        chapterNumber = chapter.chapter.chapterNumber,
                    ),
                )
            },
            onEvent = onEvent,
            modifier = Modifier.noteMarginTextPadding(noteMargin),
        )
    }
}
