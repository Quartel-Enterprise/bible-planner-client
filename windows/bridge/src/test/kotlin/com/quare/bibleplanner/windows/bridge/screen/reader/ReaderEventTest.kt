package com.quare.bibleplanner.windows.bridge.screen.reader

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.read.presentation.model.ChapterStudyEntrySource
import com.quare.bibleplanner.feature.read.presentation.model.VersePick
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ReaderEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("reader-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(ReaderEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                ReaderEvent.Back,
                ReaderEvent.Retry,
                ReaderEvent.ToggleRead(
                    bookId = BookId.GEN,
                    chapterNumber = 2,
                ),
                ReaderEvent.MarkHeard(
                    bookId = BookId.GEN,
                    chapterNumber = 2,
                ),
                ReaderEvent.OpenPrevious,
                ReaderEvent.OpenNext,
                ReaderEvent.OpenAppearance,
                ReaderEvent.OpenVersions,
                ReaderEvent.OpenAnnotations,
                ReaderEvent.Download,
                ReaderEvent.ReadDownloaded,
                ReaderEvent.ConnectionFixed,
                ReaderEvent.ShowChapter(
                    bookId = BookId.GEN,
                    chapterNumber = 2,
                ),
                ReaderEvent.ReachStart,
                ReaderEvent.ReachEnd,
                ReaderEvent.FinishFocus,
                ReaderEvent.ClickVerse(
                    bookId = BookId.GEN,
                    chapterNumber = 2,
                    verseNumber = 4,
                    pick = VersePick.TOGGLE,
                ),
                ReaderEvent.ClickWord(
                    bookId = BookId.GEN,
                    chapterNumber = 2,
                    position = WordPosition(
                        verseNumber = 4,
                        offset = 3,
                    ),
                    pick = null,
                ),
                ReaderEvent.HoldWord(
                    bookId = BookId.GEN,
                    chapterNumber = 2,
                    position = WordPosition(
                        verseNumber = 4,
                        offset = 3,
                    ),
                ),
                ReaderEvent.DragPhrase(
                    bookId = BookId.GEN,
                    chapterNumber = 2,
                    start = WordPosition(
                        verseNumber = 4,
                        offset = 3,
                    ),
                    end = WordPosition(
                        verseNumber = 5,
                        offset = 7,
                    ),
                ),
                ReaderEvent.OpenNote(
                    bookId = BookId.GEN,
                    chapterNumber = 2,
                    verseNumber = 4,
                ),
                ReaderEvent.OpenStudy(
                    bookId = BookId.GEN,
                    chapterNumber = 2,
                    source = ChapterStudyEntrySource.CHAPTER_END,
                ),
                ReaderEvent.DismissCompletion,
                ReaderEvent.StepRuler(delta = -1),
                ReaderEvent.DismissRuler,
            ),
            events,
        )
    }
}
