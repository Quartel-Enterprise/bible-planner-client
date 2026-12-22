package com.quare.bibleplanner.feature.read.presentation.selection

import com.quare.bibleplanner.feature.read.fixture.ReadSelectionReader
import com.quare.bibleplanner.feature.read.presentation.model.PhraseHandle
import com.quare.bibleplanner.feature.read.presentation.model.ReadPhraseUiEvent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class ReadSelectionHandlerDragTest {
    private lateinit var reader: ReadSelectionReader

    @Test
    fun `GIVEN nothing selected WHEN dragging between two words THEN selects the whole words`() = runTest {
        // Given
        prepareScenario()

        // When
        reader.drag(
            start = reader.positionInside(
                verseNumber = 1,
                word = "beginning",
            ),
            end = reader.positionInside(
                verseNumber = 1,
                word = "created",
            ),
        )

        // Then
        assertEquals(
            expected = "beginning God created",
            actual = reader.selection?.phraseQuote,
        )
        assertEquals(
            expected = listOf(1),
            actual = reader.selection?.verseNumbers,
        )
        assertEquals(
            expected = listOf(
                "phrase_selected" to mapOf<String, Any>(
                    "method" to "drag",
                    "verse_count" to 1,
                ),
            ),
            actual = reader.trackedEvents,
        )
    }

    @Test
    fun `GIVEN nothing selected WHEN dragging backwards THEN selects the same words`() = runTest {
        // Given
        prepareScenario()

        // When
        reader.drag(
            start = reader.positionInside(
                verseNumber = 1,
                word = "created",
            ),
            end = reader.positionInside(
                verseNumber = 1,
                word = "beginning",
            ),
        )

        // Then
        assertEquals(
            expected = "beginning God created",
            actual = reader.selection?.phraseQuote,
        )
        assertEquals(
            expected = listOf(1),
            actual = reader.selection?.verseNumbers,
        )
    }

    @Test
    fun `GIVEN nothing selected WHEN dragging into the next verse THEN selects a phrase over both verses`() = runTest {
        // Given
        prepareScenario()

        // When
        reader.drag(
            start = reader.positionInside(
                verseNumber = 1,
                word = "God",
            ),
            end = reader.positionInside(
                verseNumber = 2,
                word = "earth",
            ),
        )

        // Then
        assertEquals(
            expected = "God created The earth",
            actual = reader.selection?.phraseQuote,
        )
        assertEquals(
            expected = listOf(1, 2),
            actual = reader.selection?.verseNumbers,
        )
        assertEquals(
            expected = listOf(
                "phrase_selected" to mapOf<String, Any>(
                    "method" to "drag",
                    "verse_count" to 2,
                ),
            ),
            actual = reader.trackedEvents,
        )
    }

    @Test
    fun `GIVEN a drag that opened the phrase WHEN it goes on THEN follows the pointer without counting again`() =
        runTest {
            // Given
            prepareScenario()
            reader.drag(
                start = reader.positionInside(
                    verseNumber = 1,
                    word = "the",
                ),
                end = reader.positionInside(
                    verseNumber = 1,
                    word = "beginning",
                ),
            )

            // When
            reader.drag(
                start = reader.positionInside(
                    verseNumber = 1,
                    word = "the",
                ),
                end = reader.positionInside(
                    verseNumber = 1,
                    word = "God",
                ),
            )
            reader.drag(
                start = reader.positionInside(
                    verseNumber = 1,
                    word = "the",
                ),
                end = reader.positionInside(
                    verseNumber = 1,
                    word = "created",
                ),
            )

            // Then
            assertEquals(
                expected = "the beginning God created",
                actual = reader.selection?.phraseQuote,
            )
            assertEquals(
                expected = listOf(1),
                actual = reader.selection?.verseNumbers,
            )
            assertEquals(
                expected = listOf(
                    "phrase_selected" to mapOf<String, Any>(
                        "method" to "drag",
                        "verse_count" to 1,
                    ),
                ),
                actual = reader.trackedEvents,
            )
        }

    @Test
    fun `GIVEN an open phrase WHEN dragging in another chapter THEN counts the phrase it opens there`() = runTest {
        // Given
        prepareScenario()
        reader.hold(
            verseNumber = 1,
            word = "God",
        )

        // When
        reader.onEvent(
            ReadPhraseUiEvent.OnPhraseDrag(
                chapter = reader.otherChapter,
                start = reader.positionInside(
                    verseNumber = 1,
                    word = "beginning",
                ),
                end = reader.positionInside(
                    verseNumber = 1,
                    word = "God",
                ),
            ),
        )

        // Then
        assertEquals(
            expected = reader.otherChapter,
            actual = reader.selection?.chapter,
        )
        assertEquals(
            expected = listOf("hold", "drag"),
            actual = reader.trackedEvents.map { (_, params) -> params["method"] },
        )
    }

    @Test
    fun `GIVEN a finished drag WHEN dragging from another word THEN counts it as another phrase`() = runTest {
        // Given
        prepareScenario()
        reader.drag(
            start = reader.positionInside(
                verseNumber = 1,
                word = "beginning",
            ),
            end = reader.positionInside(
                verseNumber = 1,
                word = "God",
            ),
        )

        // When
        reader.drag(
            start = reader.positionInside(
                verseNumber = 2,
                word = "The",
            ),
            end = reader.positionInside(
                verseNumber = 2,
                word = "earth",
            ),
        )

        // Then
        assertEquals(
            expected = "The earth",
            actual = reader.selection?.phraseQuote,
        )
        assertEquals(
            expected = listOf("drag", "drag"),
            actual = reader.trackedEvents.map { (_, params) -> params["method"] },
        )
    }

    @Test
    fun `GIVEN a held word WHEN the finger drags on from it THEN follows it without counting again`() = runTest {
        // Given
        prepareScenario()
        reader.hold(
            verseNumber = 1,
            word = "beginning",
        )

        // When
        reader.drag(
            start = reader.positionInside(
                verseNumber = 1,
                word = "beginning",
            ),
            end = reader.positionInside(
                verseNumber = 1,
                word = "God",
            ),
        )

        // Then
        assertEquals(
            expected = "beginning God",
            actual = reader.selection?.phraseQuote,
        )
        assertEquals(
            expected = listOf("hold"),
            actual = reader.trackedEvents.map { (_, params) -> params["method"] },
        )
    }

    @Test
    fun `GIVEN a selected verse WHEN dragging over words THEN replaces it with the phrase`() = runTest {
        // Given
        prepareScenario()
        reader.toggleVerse(3)

        // When
        reader.drag(
            start = reader.positionInside(
                verseNumber = 1,
                word = "the",
            ),
            end = reader.positionInside(
                verseNumber = 1,
                word = "beginning",
            ),
        )

        // Then
        assertEquals(
            expected = "the beginning",
            actual = reader.selection?.phraseQuote,
        )
        assertEquals(
            expected = listOf(1),
            actual = reader.selection?.verseNumbers,
        )
        assertEquals(
            expected = "phrase_selected" to mapOf<String, Any>(
                "method" to "drag",
                "verse_count" to 1,
            ),
            actual = reader.trackedEvents.last(),
        )
    }

    @Test
    fun `GIVEN nothing selected WHEN dragging where there is no word THEN selects nothing`() = runTest {
        // Given
        prepareScenario()

        // When
        reader.drag(
            start = reader.positionInside(
                verseNumber = 3,
                word = "—",
            ),
            end = reader.positionInside(
                verseNumber = 3,
                word = "—",
            ),
        )

        // Then
        assertNull(reader.selection)
        assertTrue(reader.trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN an open phrase WHEN moving its end handle THEN changes the end without counting it`() = runTest {
        // Given
        prepareScenario()
        reader.hold(
            verseNumber = 1,
            word = "beginning",
        )
        val eventsBefore = reader.trackedEvents.toList()

        // When
        reader.moveHandle(
            handle = PhraseHandle.END,
            position = reader.positionInside(
                verseNumber = 2,
                word = "earth",
            ),
        )

        // Then
        assertEquals(
            expected = "beginning God created The earth",
            actual = reader.selection?.phraseQuote,
        )
        assertEquals(
            expected = listOf(1, 2),
            actual = reader.selection?.verseNumbers,
        )
        assertEquals(
            expected = eventsBefore,
            actual = reader.trackedEvents,
        )
    }

    @Test
    fun `GIVEN an open phrase WHEN moving its start handle THEN changes the start without counting it`() = runTest {
        // Given
        prepareScenario()
        reader.hold(
            verseNumber = 2,
            word = "earth",
        )
        val eventsBefore = reader.trackedEvents.toList()

        // When
        reader.moveHandle(
            handle = PhraseHandle.START,
            position = reader.positionInside(
                verseNumber = 1,
                word = "created",
            ),
        )

        // Then
        assertEquals(
            expected = "created The earth",
            actual = reader.selection?.phraseQuote,
        )
        assertEquals(
            expected = listOf(1, 2),
            actual = reader.selection?.verseNumbers,
        )
        assertEquals(
            expected = eventsBefore,
            actual = reader.trackedEvents,
        )
    }

    @Test
    fun `GIVEN a phrase of three words WHEN moving the start handle inwards THEN shortens the phrase`() = runTest {
        // Given
        prepareScenario()
        reader.drag(
            start = reader.positionInside(
                verseNumber = 1,
                word = "beginning",
            ),
            end = reader.positionInside(
                verseNumber = 1,
                word = "created",
            ),
        )

        // When
        reader.moveHandle(
            handle = PhraseHandle.START,
            position = reader.positionInside(
                verseNumber = 1,
                word = "God",
            ),
        )

        // Then
        assertEquals(
            expected = "God created",
            actual = reader.selection?.phraseQuote,
        )
        assertEquals(
            expected = listOf(1),
            actual = reader.selection?.verseNumbers,
        )
    }

    @Test
    fun `GIVEN a phrase of three words WHEN the start handle leaves its first word THEN drops that word`() = runTest {
        // Given
        prepareScenario()
        reader.drag(
            start = reader.positionInside(
                verseNumber = 1,
                word = "beginning",
            ),
            end = reader.positionInside(
                verseNumber = 1,
                word = "created",
            ),
        )

        // When
        reader.moveHandle(
            handle = PhraseHandle.START,
            position = reader.positionAfter(
                verseNumber = 1,
                word = "beginning",
            ),
        )

        // Then
        assertEquals(
            expected = "God created",
            actual = reader.selection?.phraseQuote,
        )
    }

    @Test
    fun `GIVEN an open phrase WHEN moving the start handle past the end THEN keeps the last word`() = runTest {
        // Given
        prepareScenario()
        reader.drag(
            start = reader.positionInside(
                verseNumber = 1,
                word = "beginning",
            ),
            end = reader.positionInside(
                verseNumber = 1,
                word = "created",
            ),
        )

        // When
        reader.moveHandle(
            handle = PhraseHandle.START,
            position = reader.positionInside(
                verseNumber = 2,
                word = "formless",
            ),
        )

        // Then
        assertEquals(
            expected = "created",
            actual = reader.selection?.phraseQuote,
        )
        assertEquals(
            expected = listOf(1),
            actual = reader.selection?.verseNumbers,
        )
    }

    @Test
    fun `GIVEN an open phrase WHEN moving the end handle before the start THEN keeps the first word`() = runTest {
        // Given
        prepareScenario()
        reader.drag(
            start = reader.positionInside(
                verseNumber = 1,
                word = "beginning",
            ),
            end = reader.positionInside(
                verseNumber = 1,
                word = "created",
            ),
        )

        // When
        reader.moveHandle(
            handle = PhraseHandle.END,
            position = reader.positionInside(
                verseNumber = 1,
                word = "the",
            ),
        )

        // Then
        assertEquals(
            expected = "beginning",
            actual = reader.selection?.phraseQuote,
        )
        assertEquals(
            expected = listOf(1),
            actual = reader.selection?.verseNumbers,
        )
    }

    @Test
    fun `GIVEN a phrase over two verses WHEN moving the end handle before the start THEN keeps the first word`() =
        runTest {
            // Given
            prepareScenario()
            reader.drag(
                start = reader.positionInside(
                    verseNumber = 2,
                    word = "formless",
                ),
                end = reader.positionInside(
                    verseNumber = 3,
                    word = "Light",
                ),
            )

            // When
            reader.moveHandle(
                handle = PhraseHandle.END,
                position = reader.positionInside(
                    verseNumber = 1,
                    word = "God",
                ),
            )

            // Then
            assertEquals(
                expected = "formless",
                actual = reader.selection?.phraseQuote,
            )
            assertEquals(
                expected = listOf(2),
                actual = reader.selection?.verseNumbers,
            )
        }

    @Test
    fun `GIVEN whole verses selected WHEN moving a handle THEN does nothing`() = runTest {
        // Given
        prepareScenario()
        reader.toggleVerse(1)

        // When
        reader.moveHandle(
            handle = PhraseHandle.END,
            position = reader.positionInside(
                verseNumber = 2,
                word = "earth",
            ),
        )

        // Then
        assertEquals(
            expected = listOf(1),
            actual = reader.selection?.verseNumbers,
        )
        assertEquals(
            expected = false,
            actual = reader.selection?.isPhrase,
        )
    }

    @Test
    fun `GIVEN an open phrase WHEN moving its end handle into the next chapter THEN keeps the phrase`() = runTest {
        // Given
        prepareScenario()
        reader.hold(
            verseNumber = 1,
            word = "beginning",
        )

        // When
        reader.moveHandle(
            handle = PhraseHandle.END,
            position = reader.positionInside(
                verseNumber = 2,
                word = "earth",
            ),
            movedChapter = reader.otherChapter,
        )

        // Then
        assertEquals(
            expected = "beginning",
            actual = reader.selection?.phraseQuote,
        )
        assertEquals(
            expected = reader.chapter,
            actual = reader.selection?.chapter,
        )
    }

    @Test
    fun `GIVEN nothing selected WHEN moving a handle THEN does nothing`() = runTest {
        // Given
        prepareScenario()

        // When
        reader.moveHandle(
            handle = PhraseHandle.START,
            position = reader.positionInside(
                verseNumber = 2,
                word = "earth",
            ),
        )

        // Then
        assertNull(reader.selection)
    }

    private fun TestScope.prepareScenario() {
        reader = ReadSelectionReader(
            testScope = this,
            isHintPending = false,
        )
        runCurrent()
    }
}
