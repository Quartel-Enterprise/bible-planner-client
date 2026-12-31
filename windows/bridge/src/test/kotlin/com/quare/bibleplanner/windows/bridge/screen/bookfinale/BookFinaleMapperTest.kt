package com.quare.bibleplanner.windows.bridge.screen.bookfinale

import com.quare.bibleplanner.core.covers.presentation.model.BookCoverPresentationModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.bookfinale.presentation.model.BookFinaleUiEvent
import com.quare.bibleplanner.feature.bookfinale.presentation.model.BookFinaleUiState
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class BookFinaleMapperTest {
    private val mapper = BookFinaleMapper()

    @Test
    fun `GIVEN a loaded finale WHEN mapping and encoding it THEN writes the names the app reads`() {
        // Given
        val state = BookFinaleUiState.Loaded(
            bookId = BookId.OBA,
            cover = BookCoverPresentationModel(
                readShare = 1f,
                isCheckVisible = true,
                isFinaleVisible = false,
            ),
            initialReadShare = 0.5f,
            isFinalePlaying = true,
            areCoverAnimationsEnabled = true,
            coverPassages = listOf("1:10–14"),
        )

        // When
        val json = Json.encodeToString(BookFinaleState.serializer(), mapper.mapState(state))

        // Then
        assertEquals(readContractLines("book-finale-state.json").single(), json)
    }

    @Test
    fun `GIVEN a finale that loads WHEN mapping it THEN nothing is loaded`() {
        // Given
        val state = BookFinaleUiState.Loading

        // When
        val mapped = mapper.mapState(state)

        // Then
        assertEquals(BookFinaleState(loaded = null), mapped)
    }

    @Test
    fun `GIVEN the JSON of every event WHEN decoding and mapping it THEN gets each event`() {
        // Given
        val lines = readContractLines("book-finale-events.jsonl")

        // When
        val events = lines.map { line -> mapper.mapEvent(Json.decodeFromString(BookFinaleEvent.serializer(), line)) }

        // Then
        assertEquals(
            listOf(
                BookFinaleUiEvent.OnFinaleEnd,
                BookFinaleUiEvent.OnCoverFail,
                BookFinaleUiEvent.OnCoverClick,
                BookFinaleUiEvent.OnContinueClick,
                BookFinaleUiEvent.OnDismiss,
            ),
            events,
        )
    }
}
