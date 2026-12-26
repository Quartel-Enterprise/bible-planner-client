package com.quare.bibleplanner.windows.bridge.screen.reader

import com.quare.bibleplanner.core.model.font.ReaderFont
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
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
                    isRead = true,
                    verses = listOf(
                        VerseState(
                            number = 4,
                            heading = "A heading",
                            text = "A verse",
                        ),
                        VerseState(
                            number = 5,
                            heading = null,
                            text = "Another verse",
                        ),
                    ),
                ),
            ),
            missingChapter = null,
            settings = ReaderSettingsState(
                fontSize = 17.5f,
                font = ReaderFont.LORA,
                isVerticalReadingEnabled = true,
            ),
            isLoadingPreviousChapter = false,
            isLoadingNextChapter = true,
            focus = VerseFocusState(
                bookId = "GEN",
                chapterNumber = 2,
                verseNumbers = listOf(4, 5),
            ),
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
            ),
            settings = ReaderSettingsState(
                fontSize = 14f,
                font = ReaderFont.SYSTEM,
                isVerticalReadingEnabled = false,
            ),
            isLoadingPreviousChapter = false,
            isLoadingNextChapter = false,
            focus = null,
        )

        // When
        val json = Json.encodeToString(ReaderState.serializer(), state)

        // Then
        assertEquals(readContractLines("reader-missing-state.json").single(), json)
    }
}
