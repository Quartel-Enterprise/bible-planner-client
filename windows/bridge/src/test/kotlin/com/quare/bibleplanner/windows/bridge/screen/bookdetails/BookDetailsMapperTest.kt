package com.quare.bibleplanner.windows.bridge.screen.bookdetails

import com.quare.bibleplanner.core.books.domain.model.reference.ScripturePassage
import com.quare.bibleplanner.core.books.presentation.model.BookGroup
import com.quare.bibleplanner.core.covers.presentation.model.BookCoverPresentationModel
import com.quare.bibleplanner.core.model.book.BookChapterModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiEvent
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiState
import com.quare.bibleplanner.feature.bookdetails.presentation.model.CoverPassageModel
import com.quare.bibleplanner.windows.bridge.screen.cover.BookCoverState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class BookDetailsMapperTest {
    private val mapper = BookDetailsMapper { bookId, language -> "Synopsis of $bookId in $language" }
    private val jonah = BookDetailsUiState.Success(
        id = BookId.JON,
        chapters = listOf(
            BookChapterModel(
                number = 1,
                verses = emptyList(),
                isRead = true,
                readUpdatedAt = null,
            ),
            BookChapterModel(
                number = 2,
                verses = emptyList(),
                isRead = false,
                readUpdatedAt = null,
            ),
        ),
        progress = 0.25f,
        readChaptersCount = 1,
        totalChaptersCount = 4,
        readPercentage = 25,
        areAllChaptersRead = false,
        isFavorite = true,
        bookGroup = BookGroup.MinorProphets,
        isSynopsisExpanded = true,
        isConfirmingUnmarkAll = false,
        cover = null,
        areCoverAnimationsEnabled = false,
        coverPassages = emptyList(),
        isFinalePlaying = false,
    )
    private val jonahState = LoadedBookDetailsState(
        bookId = "JON",
        groupKey = "minor_prophets",
        synopsis = "Synopsis of JON in ENGLISH",
        chapters = listOf(
            ChapterState(
                number = 1,
                isRead = true,
            ),
            ChapterState(
                number = 2,
                isRead = false,
            ),
        ),
        progress = 0.25f,
        readPercentage = 25,
        readChaptersCount = 1,
        areAllChaptersRead = false,
        isFavorite = true,
        isSynopsisExpanded = true,
        isConfirmingUnmarkAll = false,
        cover = null,
        areCoverAnimationsEnabled = false,
        coverPassages = emptyList(),
        isFinalePlaying = false,
    )

    @Test
    fun `GIVEN a book that loads WHEN mapping the state THEN nothing is loaded`() {
        // Given
        val state = BookDetailsUiState.Loading

        // When
        val screenState = mapper.mapState(
            state = state,
            language = Language.ENGLISH,
        )

        // Then
        assertNull(screenState.loaded)
    }

    @Test
    fun `GIVEN a loaded book WHEN mapping the state THEN gets its plain values`() {
        // Given
        val state = jonah

        // When
        val screenState = mapper.mapState(
            state = state,
            language = Language.ENGLISH,
        )

        // Then
        assertEquals(jonahState, screenState.loaded)
    }

    @Test
    fun `GIVEN a read book asking to unmark it WHEN mapping the state THEN each flag keeps its own value`() {
        // Given
        val state = jonah.copy(
            areAllChaptersRead = true,
            isFavorite = false,
            isSynopsisExpanded = false,
            isConfirmingUnmarkAll = true,
        )

        // When
        val screenState = mapper.mapState(
            state = state,
            language = Language.ENGLISH,
        )

        // Then
        assertEquals(
            jonahState.copy(
                areAllChaptersRead = true,
                isFavorite = false,
                isSynopsisExpanded = false,
                isConfirmingUnmarkAll = true,
            ),
            screenState.loaded,
        )
    }

    @Test
    fun `GIVEN a book with a cover WHEN mapping the state THEN gets the cover and the references of its passages`() {
        // Given
        val state = jonah.copy(
            cover = BookCoverPresentationModel(
                readShare = 0.25f,
                isCheckVisible = false,
                isFinaleVisible = true,
            ),
            areCoverAnimationsEnabled = true,
            coverPassages = listOf(
                coverPassage(
                    reference = "1:4–5",
                    startVerse = 4,
                ),
                coverPassage(
                    reference = "1:9",
                    startVerse = 9,
                ),
            ),
        )

        // When
        val screenState = mapper.mapState(
            state = state,
            language = Language.ENGLISH,
        )

        // Then
        assertEquals(
            jonahState.copy(
                cover = BookCoverState(
                    readShare = 0.25f,
                    isCheckVisible = false,
                    isFinaleVisible = true,
                ),
                areCoverAnimationsEnabled = true,
                coverPassages = listOf("1:4–5", "1:9"),
            ),
            screenState.loaded,
        )
    }

    @Test
    fun `GIVEN the same book WHEN only the language changes THEN only the synopsis does`() {
        // Given
        val languages = listOf(Language.ENGLISH, Language.PORTUGUESE_BRAZIL)

        // When
        val books = languages.map { language ->
            mapper
                .mapState(
                    state = jonah,
                    language = language,
                ).loaded
        }

        // Then
        assertEquals(
            listOf<LoadedBookDetailsState?>(
                jonahState,
                jonahState.copy(synopsis = "Synopsis of JON in PORTUGUESE_BRAZIL"),
            ),
            books,
        )
    }

    @Test
    fun `GIVEN every event WHEN mapping THEN each becomes the one of the shared ViewModel`() {
        // Given
        val bookEvents = listOf(
            BookDetailsEvent.ToggleFavorite,
            BookDetailsEvent.ToggleSynopsis,
            BookDetailsEvent.ToggleAllChapters,
            BookDetailsEvent.ConfirmUnmarkAll,
            BookDetailsEvent.DismissUnmarkAll,
            BookDetailsEvent.OpenChapter(chapterNumber = 3),
            BookDetailsEvent.OpenCoverPassage(reference = "1:4–5"),
            BookDetailsEvent.EndFinale,
            BookDetailsEvent.FailCover,
            BookDetailsEvent.ReplayFinale,
            BookDetailsEvent.Back,
        )

        // When
        val events = bookEvents.map(mapper::mapEvent)

        // Then
        assertEquals(
            listOf(
                BookDetailsUiEvent.OnToggleFavorite,
                BookDetailsUiEvent.OnToggleSynopsisExpanded,
                BookDetailsUiEvent.OnToggleAllChapters,
                BookDetailsUiEvent.OnUnmarkAllConfirm,
                BookDetailsUiEvent.OnUnmarkAllDismiss,
                BookDetailsUiEvent.OnChapterClick(chapterNumber = 3),
                BookDetailsUiEvent.OnCoverPassageClick(reference = "1:4–5"),
                BookDetailsUiEvent.OnFinaleEnd,
                BookDetailsUiEvent.OnCoverFail,
                BookDetailsUiEvent.OnCoverClick,
                BookDetailsUiEvent.OnBackClick,
            ),
            events,
        )
    }

    private fun coverPassage(
        reference: String,
        startVerse: Int,
    ): CoverPassageModel = CoverPassageModel(
        reference = reference,
        passage = ScripturePassage(
            bookId = BookId.JON,
            chapterNumber = 1,
            startVerse = startVerse,
            endVerse = null,
            isChapterRead = false,
        ),
    )
}
