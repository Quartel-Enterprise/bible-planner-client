package com.quare.bibleplanner.windows.bridge.screen.cover

import com.quare.bibleplanner.core.covers.domain.model.CoverAnimation
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class ShownCoverTest {
    private lateinit var shownCover: ShownCover

    @Test
    fun `GIVEN a cell reused for other covers WHEN observing it THEN shows the files of the one it shows now`() =
        runTest(UnconfinedTestDispatcher()) {
            // Given
            val states = mutableListOf<CoverState>()
            backgroundScope.launch { shownCover.state.collect(states::add) }

            // When
            show(BookId.RUT, CoverKind.BOOK)
            show(BookId.AMO, CoverKind.BOOK)
            show(BookId.RUT, CoverKind.SERIES)

            // Then
            assertEquals(
                expected = listOf(
                    CoverState(
                        book = null,
                        kind = null,
                        colored = null,
                        grey = null,
                    ),
                    CoverState(
                        book = BookId.RUT,
                        kind = CoverKind.BOOK,
                        colored = "RUT BOOK",
                        grey = "grey",
                    ),
                    CoverState(
                        book = BookId.AMO,
                        kind = CoverKind.BOOK,
                        colored = null,
                        grey = null,
                    ),
                    CoverState(
                        book = BookId.RUT,
                        kind = CoverKind.SERIES,
                        colored = "RUT SERIES",
                        grey = null,
                    ),
                ),
                actual = states,
            )
        }

    @Test
    fun `GIVEN what the app sends WHEN reading it THEN names the book and the kind as the shared code does`() {
        // When
        val event = Json.decodeFromString(
            deserializer = CoverEvent.serializer(),
            string = readContractLines("cover-events.jsonl").single(),
        )

        // Then
        assertEquals(
            expected = CoverEvent.Show(
                book = BookId.RUT,
                kind = CoverKind.BOOK_HEADER,
            ),
            actual = event,
        )
    }

    @Test
    fun `GIVEN the files of a cover WHEN encoding them THEN writes the names the app reads`() {
        // Given
        val state = CoverState(
            book = BookId.RUT,
            kind = CoverKind.BOOK_HEADER,
            colored = "colored",
            grey = null,
        )

        // When
        val json = Json.encodeToString(CoverState.serializer(), state)

        // Then
        assertEquals(
            expected = readContractLines("cover-state.json").single(),
            actual = json,
        )
    }

    private fun show(
        book: BookId,
        kind: CoverKind,
    ) {
        shownCover.handle(
            CoverEvent.Show(
                book = book,
                kind = kind,
            ),
        )
    }

    @BeforeTest
    fun prepareScenario() {
        shownCover = ShownCover(
            observeCover = { bookId, kind ->
                flowOf(
                    CoverAnimation(
                        coloredJson = "$bookId $kind",
                        greyJson = "grey".takeIf { kind != CoverKind.SERIES },
                    ).takeIf { bookId != BookId.AMO },
                )
            },
        )
    }
}
