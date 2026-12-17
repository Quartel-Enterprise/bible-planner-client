package com.quare.bibleplanner.core.books.presentation.search

import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.books.presentation.model.BookMicrophone
import com.quare.bibleplanner.core.books.presentation.model.BookMicrophonePickerModel
import com.quare.bibleplanner.core.books.presentation.model.BookVoiceSearchFailure
import com.quare.bibleplanner.core.books.presentation.model.BookVoiceSearchState
import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class BookVoiceSearchTest {
    private val analytics = BookVoiceSearchAnalytics(
        cancelledEventName = "test_voice_cancelled",
        failedEventName = "test_voice_failed",
        microphoneSelectedEventName = "test_microphone_selected",
        microphoneMenuDismissedEventName = "test_microphone_menu_dismissed",
    )
    private val builtInMicrophone = BookMicrophone(
        id = "built-in",
        name = "Built-in microphone",
    )
    private val headsetMicrophone = BookMicrophone(
        id = "headset",
        name = "Headset",
    )
    private lateinit var voiceSearch: BookVoiceSearch
    private lateinit var events: MutableList<TrackedEvent>

    @Test
    fun `GIVEN the sheet hidden WHEN a result arrives THEN returns null without changing anything`() {
        // Given
        prepareScenario()
        val transcript = "Genesis"

        // When
        val query = voiceSearch.findResultQueryOrNull(transcript)

        // Then
        assertNull(query)
        assertEquals(BookVoiceSearchState.Hidden, voiceSearch.state)
        assertEquals(emptyList(), events)
    }

    @Test
    fun `GIVEN the sheet listening WHEN a blank result arrives THEN asks to try again and tracks the failure`() {
        // Given
        prepareScenario()
        voiceSearch.listen()
        val transcript = "   "

        // When
        val query = voiceSearch.findResultQueryOrNull(transcript)

        // Then
        assertNull(query)
        assertEquals(BookVoiceSearchState.NotUnderstood, voiceSearch.state)
        assertEquals(
            listOf(TrackedEvent(analytics.failedEventName, mapOf(AnalyticsParams.REASON to "not_understood"))),
            events,
        )
    }

    @Test
    fun `GIVEN the sheet listening WHEN a result arrives THEN hides the sheet and returns the trimmed text`() {
        // Given
        prepareScenario()
        voiceSearch.listen()
        val transcript = "  Genesis "

        // When
        val query = voiceSearch.findResultQueryOrNull(transcript)

        // Then
        assertEquals("Genesis", query)
        assertEquals(BookVoiceSearchState.Hidden, voiceSearch.state)
        assertEquals(emptyList(), events)
    }

    @Test
    fun `GIVEN the sheet hidden WHEN cancelling THEN returns false without tracking`() {
        // Given
        prepareScenario()

        // When
        val isCancelled = voiceSearch.cancelListening()

        // Then
        assertFalse(isCancelled)
        assertEquals(emptyList(), events)
    }

    @Test
    fun `GIVEN the sheet listening WHEN cancelling THEN hides it and tracks the cancellation`() {
        // Given
        prepareScenario()
        voiceSearch.listen()

        // When
        val isCancelled = voiceSearch.cancelListening()

        // Then
        assertTrue(isCancelled)
        assertEquals(BookVoiceSearchState.Hidden, voiceSearch.state)
        assertEquals(listOf(TrackedEvent(analytics.cancelledEventName, emptyMap())), events)
    }

    @Test
    fun `GIVEN the sheet asking to try again WHEN cancelling THEN hides it and tracks the cancellation`() {
        // Given
        prepareScenario()
        voiceSearch.listen()
        voiceSearch.findResultQueryOrNull("")
        events.clear()

        // When
        val isCancelled = voiceSearch.cancelListening()

        // Then
        assertTrue(isCancelled)
        assertEquals(BookVoiceSearchState.Hidden, voiceSearch.state)
        assertEquals(listOf(TrackedEvent(analytics.cancelledEventName, emptyMap())), events)
    }

    @Test
    fun `GIVEN the sheet listening WHEN the microphone is denied THEN shows the denial and tracks the failure`() {
        // Given
        prepareScenario()
        voiceSearch.listen()

        // When
        val isApplied = voiceSearch.applyFailure(BookVoiceSearchFailure.MicrophoneDenied)

        // Then
        assertTrue(isApplied)
        assertEquals(BookVoiceSearchState.MicrophoneDenied, voiceSearch.state)
        assertEquals(
            listOf(TrackedEvent(analytics.failedEventName, mapOf(AnalyticsParams.REASON to "microphone_denied"))),
            events,
        )
    }

    @Test
    fun `GIVEN the sheet listening WHEN recognition is unavailable THEN hides the sheet and tracks the failure`() {
        // Given
        prepareScenario()
        voiceSearch.listen()

        // When
        val isApplied = voiceSearch.applyFailure(BookVoiceSearchFailure.Unavailable)

        // Then
        assertTrue(isApplied)
        assertEquals(BookVoiceSearchState.Hidden, voiceSearch.state)
        assertEquals(
            listOf(TrackedEvent(analytics.failedEventName, mapOf(AnalyticsParams.REASON to "unavailable"))),
            events,
        )
    }

    @Test
    fun `GIVEN the sheet hidden WHEN a failure arrives THEN returns false without tracking`() {
        // Given
        prepareScenario()

        // When
        val isApplied = voiceSearch.applyFailure(BookVoiceSearchFailure.NotUnderstood)

        // Then
        assertFalse(isApplied)
        assertEquals(BookVoiceSearchState.Hidden, voiceSearch.state)
        assertEquals(emptyList(), events)
    }

    @Test
    fun `GIVEN the sheet listening WHEN a transcript arrives THEN shows it`() {
        // Given
        prepareScenario()
        voiceSearch.listen()

        // When
        val isUpdated = voiceSearch.updateTranscript("Gen")

        // Then
        assertTrue(isUpdated)
        assertEquals(BookVoiceSearchState.Listening(transcript = "Gen"), voiceSearch.state)
    }

    @Test
    fun `GIVEN the sheet hidden WHEN a transcript arrives THEN returns false and stays hidden`() {
        // Given
        prepareScenario()

        // When
        val isUpdated = voiceSearch.updateTranscript("Gen")

        // Then
        assertFalse(isUpdated)
        assertEquals(BookVoiceSearchState.Hidden, voiceSearch.state)
    }

    @Test
    fun `GIVEN a single microphone WHEN reading the picker THEN there is none`() {
        // Given
        prepareScenario()
        val microphones = listOf(builtInMicrophone)

        // When
        voiceSearch.updateMicrophones(
            microphones = microphones,
            defaultMicrophoneId = builtInMicrophone.id,
        )

        // Then
        assertNull(voiceSearch.microphonePicker)
    }

    @Test
    fun `GIVEN two microphones WHEN updating them THEN the picker selects the default`() {
        // Given
        prepareScenario()
        val microphones = listOf(builtInMicrophone, headsetMicrophone)

        // When
        voiceSearch.updateMicrophones(
            microphones = microphones,
            defaultMicrophoneId = headsetMicrophone.id,
        )

        // Then
        assertEquals(
            BookMicrophonePickerModel(
                microphones = microphones,
                selectedId = headsetMicrophone.id,
            ),
            voiceSearch.microphonePicker,
        )
    }

    @Test
    fun `GIVEN two microphones without a default WHEN updating them THEN the picker selects the first`() {
        // Given
        prepareScenario()
        val microphones = listOf(builtInMicrophone, headsetMicrophone)

        // When
        voiceSearch.updateMicrophones(
            microphones = microphones,
            defaultMicrophoneId = null,
        )

        // Then
        assertEquals(builtInMicrophone.id, voiceSearch.microphonePicker?.selectedId)
    }

    @Test
    fun `GIVEN two microphones offered WHEN the sheet hides THEN the picker is gone`() {
        // Given
        prepareScenario()
        voiceSearch.listen()
        voiceSearch.updateMicrophones(
            microphones = listOf(builtInMicrophone, headsetMicrophone),
            defaultMicrophoneId = builtInMicrophone.id,
        )

        // When
        voiceSearch.hide()

        // Then
        assertNull(voiceSearch.microphonePicker)
    }

    @Test
    fun `GIVEN two microphones while listening WHEN selecting the other THEN selects it and tracks the pick`() {
        // Given
        prepareScenario()
        voiceSearch.listen()
        voiceSearch.updateMicrophones(
            microphones = listOf(builtInMicrophone, headsetMicrophone),
            defaultMicrophoneId = builtInMicrophone.id,
        )

        // When
        val isSelected = voiceSearch.selectMicrophone(headsetMicrophone.id)

        // Then
        assertTrue(isSelected)
        assertEquals(headsetMicrophone.id, voiceSearch.microphonePicker?.selectedId)
        assertEquals(
            listOf(TrackedEvent(analytics.microphoneSelectedEventName, mapOf(AnalyticsParams.IS_DEFAULT to false))),
            events,
        )
    }

    @Test
    fun `GIVEN a non default microphone picked WHEN selecting the default again THEN tracks it as the default`() {
        // Given
        prepareScenario()
        voiceSearch.listen()
        voiceSearch.updateMicrophones(
            microphones = listOf(builtInMicrophone, headsetMicrophone),
            defaultMicrophoneId = builtInMicrophone.id,
        )
        voiceSearch.selectMicrophone(headsetMicrophone.id)
        events.clear()

        // When
        val isSelected = voiceSearch.selectMicrophone(builtInMicrophone.id)

        // Then
        assertTrue(isSelected)
        assertEquals(
            listOf(TrackedEvent(analytics.microphoneSelectedEventName, mapOf(AnalyticsParams.IS_DEFAULT to true))),
            events,
        )
    }

    @Test
    fun `GIVEN the selected microphone WHEN selecting it again THEN returns false without tracking`() {
        // Given
        prepareScenario()
        voiceSearch.listen()
        voiceSearch.updateMicrophones(
            microphones = listOf(builtInMicrophone, headsetMicrophone),
            defaultMicrophoneId = builtInMicrophone.id,
        )

        // When
        val isSelected = voiceSearch.selectMicrophone(builtInMicrophone.id)

        // Then
        assertFalse(isSelected)
        assertEquals(emptyList(), events)
    }

    @Test
    fun `GIVEN a microphone not offered WHEN selecting it THEN returns false without tracking`() {
        // Given
        prepareScenario()
        voiceSearch.listen()
        voiceSearch.updateMicrophones(
            microphones = listOf(builtInMicrophone, headsetMicrophone),
            defaultMicrophoneId = builtInMicrophone.id,
        )

        // When
        val isSelected = voiceSearch.selectMicrophone("unplugged")

        // Then
        assertFalse(isSelected)
        assertEquals(emptyList(), events)
    }

    @Test
    fun `GIVEN the microphone denied WHEN selecting a microphone THEN returns false without tracking`() {
        // Given
        prepareScenario()
        voiceSearch.listen()
        voiceSearch.updateMicrophones(
            microphones = listOf(builtInMicrophone, headsetMicrophone),
            defaultMicrophoneId = builtInMicrophone.id,
        )
        voiceSearch.applyFailure(BookVoiceSearchFailure.MicrophoneDenied)
        events.clear()

        // When
        val isSelected = voiceSearch.selectMicrophone(headsetMicrophone.id)

        // Then
        assertFalse(isSelected)
        assertEquals(emptyList(), events)
    }

    @Test
    fun `GIVEN the microphone menu open WHEN the sheet hides THEN tracks the menu dismissal`() {
        // Given
        prepareScenario()
        voiceSearch.listen()
        voiceSearch.setMicrophoneMenuOpen(true)

        // When
        voiceSearch.hide()

        // Then
        assertEquals(listOf(TrackedEvent(analytics.microphoneMenuDismissedEventName, emptyMap())), events)
    }

    @Test
    fun `GIVEN the microphone menu closed WHEN the sheet hides THEN tracks nothing`() {
        // Given
        prepareScenario()
        voiceSearch.listen()
        voiceSearch.setMicrophoneMenuOpen(true)
        voiceSearch.setMicrophoneMenuOpen(false)

        // When
        voiceSearch.hide()

        // Then
        assertEquals(emptyList(), events)
    }

    @Test
    fun `GIVEN a stored microphone WHEN loading the preferred one THEN returns it and the picker selects it`() =
        runTest {
            // Given
            prepareScenario(storedMicrophoneId = headsetMicrophone.id)
            voiceSearch.listen()
            voiceSearch.updateMicrophones(
                microphones = listOf(builtInMicrophone, headsetMicrophone),
                defaultMicrophoneId = builtInMicrophone.id,
            )

            // When
            val preferredId = voiceSearch.loadPreferredMicrophoneId()

            // Then
            assertEquals(headsetMicrophone.id, preferredId)
            assertEquals(headsetMicrophone.id, voiceSearch.microphonePicker?.selectedId)
        }

    @Test
    fun `GIVEN a microphone picked on the screen WHEN loading the stored one THEN the pick wins`() = runTest {
        // Given
        prepareScenario(storedMicrophoneId = builtInMicrophone.id)
        voiceSearch.listen()
        voiceSearch.updateMicrophones(
            microphones = listOf(builtInMicrophone, headsetMicrophone),
            defaultMicrophoneId = builtInMicrophone.id,
        )
        voiceSearch.selectMicrophone(headsetMicrophone.id)

        // When
        val preferredId = voiceSearch.loadPreferredMicrophoneId()

        // Then
        assertEquals(headsetMicrophone.id, preferredId)
    }

    @Test
    fun `GIVEN an unreadable preference WHEN loading the preferred microphone THEN returns null`() = runTest {
        // Given
        prepareScenario(isPreferenceUnreadable = true)

        // When
        val preferredId = voiceSearch.loadPreferredMicrophoneId()

        // Then
        assertNull(preferredId)
    }

    @Test
    fun `GIVEN the preferred microphone could not be captured WHEN reading the picker THEN selects the default`() =
        runTest {
            // Given
            prepareScenario(storedMicrophoneId = headsetMicrophone.id)
            voiceSearch.listen()
            voiceSearch.loadPreferredMicrophoneId()
            voiceSearch.updateMicrophones(
                microphones = listOf(builtInMicrophone, headsetMicrophone),
                defaultMicrophoneId = builtInMicrophone.id,
            )

            // When
            voiceSearch.markPreferredMicrophoneUnavailable()

            // Then
            assertEquals(builtInMicrophone.id, voiceSearch.microphonePicker?.selectedId)
        }

    @Test
    fun `GIVEN the preferred microphone marked unavailable WHEN listening again THEN the picker selects it again`() =
        runTest {
            // Given
            prepareScenario(storedMicrophoneId = headsetMicrophone.id)
            voiceSearch.loadPreferredMicrophoneId()
            voiceSearch.markPreferredMicrophoneUnavailable()

            // When
            voiceSearch.listen()
            voiceSearch.updateMicrophones(
                microphones = listOf(builtInMicrophone, headsetMicrophone),
                defaultMicrophoneId = builtInMicrophone.id,
            )

            // Then
            assertEquals(headsetMicrophone.id, voiceSearch.microphonePicker?.selectedId)
        }

    @Test
    fun `GIVEN a first start WHEN listening again THEN the session goes up`() {
        // Given
        prepareScenario()
        voiceSearch.listen()
        val firstSession = voiceSearch.session

        // When
        voiceSearch.listen()

        // Then
        assertEquals(firstSession + 1, voiceSearch.session)
    }

    private fun prepareScenario(
        storedMicrophoneId: String? = null,
        isPreferenceUnreadable: Boolean = false,
    ) {
        val fakeRepository = FakeBooksRepository(books = emptyList()).apply {
            voiceSearchMicrophoneId.value = storedMicrophoneId
        }
        val repository: BooksRepository = if (isPreferenceUnreadable) {
            object : BooksRepository by fakeRepository {
                override fun getVoiceSearchMicrophoneIdFlow(): Flow<String?> = flow { error("unreadable") }
            }
        } else {
            fakeRepository
        }
        events = mutableListOf()
        voiceSearch = BookVoiceSearch(
            booksRepository = repository,
            trackEvent = { name, params -> events += TrackedEvent(name, params) },
            analytics = analytics,
        )
    }
}
