package com.quare.bibleplanner.windows.bridge.screen.reader

import com.quare.bibleplanner.core.model.font.ReaderFont
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import com.quare.bibleplanner.windows.bridge.screen.connection.ConnectionCause
import com.quare.bibleplanner.windows.bridge.screen.verses.HighlightColorState
import com.quare.bibleplanner.windows.bridge.screen.versions.DownloadState
import com.quare.bibleplanner.windows.bridge.screen.versions.DownloadStatus
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ReaderStateTest {
    @Test
    fun `GIVEN a loaded chapter WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = ReaderState(
            bookId = "GEN",
            chapterNumber = 2,
            isChapterRead = true,
            previous = ChapterLinkState(
                bookId = "GEN",
                chapterNumber = 1,
            ),
            next = ChapterLinkState(
                bookId = "GEN",
                chapterNumber = 3,
            ),
            versionAbbreviation = "NVI",
            content = ReaderContent.Loaded,
            chapters = listOf(
                ReaderChapterState(
                    bookId = "GEN",
                    chapterNumber = 2,
                    versionId = "NVI",
                    isRead = true,
                    freeStudiesLeft = 2,
                    verses = listOf(
                        VerseState(
                            number = 4,
                            heading = "A heading",
                            text = "A verse",
                            isSelected = true,
                            highlight = HighlightColorState(
                                key = "yellow",
                                hue = null,
                                saturation = null,
                                lightness = null,
                            ),
                            highlightRanges = emptyList(),
                            selectedPhrase = null,
                            noteIcon = NoteIcon.Text,
                        ),
                        VerseState(
                            number = 5,
                            heading = null,
                            text = "Another verse",
                            isSelected = false,
                            highlight = null,
                            highlightRanges = listOf(
                                HighlightRangeState(
                                    start = 0,
                                    end = 7,
                                    color = HighlightColorState(
                                        key = "c:200:60",
                                        hue = 200,
                                        saturation = 80,
                                        lightness = 60,
                                    ),
                                ),
                            ),
                            selectedPhrase = PhraseSpanState(
                                start = 8,
                                end = 13,
                            ),
                            noteIcon = NoteIcon.None,
                        ),
                    ),
                ),
            ),
            missingChapter = null,
            settings = ReaderSettingsState(
                fontSize = 17.5f,
                font = ReaderFont.LORA,
                isVerticalReadingEnabled = true,
                isNoteIconEnabled = true,
                ruler = RulerState(
                    lines = 4,
                    canShrink = true,
                    canGrow = false,
                ),
            ),
            isLoadingPreviousChapter = false,
            isLoadingNextChapter = true,
            isOpeningStudy = true,
            focus = VerseFocusState(
                bookId = "GEN",
                chapterNumber = 2,
                verseNumbers = listOf(4, 5),
            ),
            completedDay = 4,
        )

        // When
        val json = Json.encodeToString(ReaderState.serializer(), state)

        // Then
        assertEquals(readContractLines("reader-state.json").single(), json)
    }

    @Test
    fun `GIVEN a missing chapter WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = ReaderState(
            bookId = "GEN",
            chapterNumber = 1,
            isChapterRead = false,
            previous = null,
            next = null,
            versionAbbreviation = null,
            content = ReaderContent.ChapterMissing,
            chapters = emptyList(),
            missingChapter = MissingChapterState(
                versionName = "A version",
                download = DownloadState(
                    status = DownloadStatus.Paused,
                    progress = 0.5f,
                    progressText = "50",
                ),
                sizeInBytes = 4_300_000,
                isStalled = true,
                problem = ChapterProblemState(ConnectionCause.Offline),
                canReadDownloaded = true,
                isResumedWhenFixed = true,
            ),
            settings = ReaderSettingsState(
                fontSize = 14f,
                font = ReaderFont.SYSTEM,
                isVerticalReadingEnabled = false,
                isNoteIconEnabled = false,
                ruler = null,
            ),
            isLoadingPreviousChapter = false,
            isLoadingNextChapter = false,
            isOpeningStudy = false,
            focus = null,
            completedDay = null,
        )

        // When
        val json = Json.encodeToString(ReaderState.serializer(), state)

        // Then
        assertEquals(readContractLines("reader-missing-state.json").single(), json)
    }
}
