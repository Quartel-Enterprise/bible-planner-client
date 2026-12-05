package com.quare.bibleplanner.android.designsystem.readerpane

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class ReaderSidePaneStateTest {
    private val pane = ReaderSidePaneState()
    private val reader = RecordingReader()

    @Test
    fun `GIVEN a reader attached WHEN selecting a tab THEN turns the pane and tells the reader`() {
        // Given
        pane.attach(reader)

        // When
        pane.select(ReaderSidePaneTab.LISTEN)

        // Then
        assertEquals(ReaderSidePaneTab.LISTEN, pane.tab)
        assertEquals(listOf(ReaderSidePaneTab.LISTEN), reader.selectedTabs)
    }

    @Test
    fun `GIVEN the pane on listen WHEN selecting listen again THEN the reader is not told`() {
        // Given
        pane.attach(reader)
        pane.onReaderStateChange(
            reader = reader,
            tab = ReaderSidePaneTab.LISTEN,
            isListeningOffered = true,
        )

        // When
        pane.select(ReaderSidePaneTab.LISTEN)

        // Then
        assertEquals(emptyList(), reader.selectedTabs)
    }

    @Test
    fun `GIVEN no reader WHEN selecting a tab THEN the pane stays as it is`() {
        // Given
        val tab = ReaderSidePaneTab.LISTEN

        // When
        pane.select(tab)

        // Then
        assertNull(pane.tab)
    }

    @Test
    fun `GIVEN a second reader attached WHEN the first one detaches THEN the second still takes the listen click`() {
        // Given
        val secondReader = RecordingReader()
        pane.attach(reader)
        pane.attach(secondReader)

        // When
        pane.detach(reader)
        pane.listen()

        // Then
        assertEquals(1, secondReader.listenClicks)
        assertEquals(0, reader.listenClicks)
    }

    @Test
    fun `GIVEN the pane on listen WHEN a reader that knows no choice yet reports THEN the pane keeps its side`() {
        // Given
        pane.attach(reader)
        pane.onReaderStateChange(
            reader = reader,
            tab = ReaderSidePaneTab.LISTEN,
            isListeningOffered = true,
        )

        // When
        pane.onReaderStateChange(
            reader = reader,
            tab = null,
            isListeningOffered = true,
        )

        // Then
        assertEquals(ReaderSidePaneTab.LISTEN, pane.tab)
    }

    @Test
    fun `GIVEN two panes shown WHEN one hides THEN a pane is still shown`() {
        // Given
        pane.onPaneShown()
        pane.onPaneShown()

        // When
        pane.onPaneHidden()

        // Then
        assertTrue(pane.isShown)
    }

    @Test
    fun `GIVEN the listen side chosen WHEN no pane is shown THEN the player is not showing`() {
        // Given
        pane.attach(reader)
        pane.onReaderStateChange(
            reader = reader,
            tab = ReaderSidePaneTab.LISTEN,
            isListeningOffered = true,
        )

        // When
        val isShowingPlayer = pane.isShowingPlayer

        // Then
        assertFalse(isShowingPlayer)
    }

    @Test
    fun `GIVEN a pane shown on the listen side WHEN listening is offered THEN the player is showing`() {
        // Given
        pane.attach(reader)
        pane.onPaneShown()

        // When
        pane.onReaderStateChange(
            reader = reader,
            tab = ReaderSidePaneTab.LISTEN,
            isListeningOffered = true,
        )

        // Then
        assertTrue(pane.isShowingPlayer)
    }

    @Test
    fun `GIVEN a newer reader attached WHEN the older one reports its state THEN the pane ignores it`() {
        // Given
        pane.attach(reader)
        pane.attach(RecordingReader())

        // When
        pane.onReaderStateChange(
            reader = reader,
            tab = ReaderSidePaneTab.LISTEN,
            isListeningOffered = true,
        )

        // Then
        assertNull(pane.tab)
        assertFalse(pane.isListeningOffered)
    }

    private class RecordingReader : ReaderSidePaneReader {
        val selectedTabs = mutableListOf<ReaderSidePaneTab>()
        var listenClicks = 0

        override fun onTabSelect(tab: ReaderSidePaneTab) {
            selectedTabs += tab
        }

        override fun onListenClick() {
            listenClicks++
        }
    }
}
