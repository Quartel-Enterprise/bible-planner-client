package com.quare.bibleplanner.core.books.presentation.search

import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.books.presentation.model.BookMicrophone
import com.quare.bibleplanner.core.books.presentation.model.BookMicrophonePickerModel
import com.quare.bibleplanner.core.books.presentation.model.BookVoiceSearchFailure
import com.quare.bibleplanner.core.books.presentation.model.BookVoiceSearchState
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.flow.first

/*
 * Why: what the voice search sheet shows and which microphone it listens on live here, out of the ViewModels, so the
 * Books and Episodes tabs search by voice alike. It holds state, so each ViewModel gets its own.
 */
open class BookVoiceSearch(
    private val booksRepository: BooksRepository,
    private val trackEvent: TrackEvent,
    private val analytics: BookVoiceSearchAnalytics,
) {
    var state: BookVoiceSearchState = BookVoiceSearchState.Hidden
        private set

    // Why: goes up on every start, so a start still reading the preference can tell a newer one replaced it.
    var session = 0
        private set

    private var microphones: List<BookMicrophone> = emptyList()
    private var defaultMicrophoneId: String? = null
    private var preferredMicrophoneId: String? = null
    private var isPreferredMicrophoneUnavailable = false
    private var isMicrophoneMenuOpen = false

    // Why: with a single input there is nothing to choose, and a picked one that is gone gives way to the default.
    val microphonePicker: BookMicrophonePickerModel?
        get() {
            if (microphones.size < 2) return null
            val ids = microphones.map { it.id }
            val usablePreferredId = preferredMicrophoneId.takeUnless { isPreferredMicrophoneUnavailable }
            val selectedId = listOfNotNull(usablePreferredId, defaultMicrophoneId).firstOrNull { it in ids }
            return BookMicrophonePickerModel(
                microphones = microphones,
                selectedId = selectedId ?: ids.first(),
            )
        }

    fun listen() {
        session++
        isPreferredMicrophoneUnavailable = false
        state = BookVoiceSearchState.Listening(transcript = "")
    }

    // Why: a pick made on this screen, even while the stored one is read, wins over it: it may still be being written.
    suspend fun loadPreferredMicrophoneId(): String? {
        if (preferredMicrophoneId == null) {
            // Why: a preference that can't be read leaves voice search on the default microphone, not unable to start.
            val storedId = suspendRunCatching { booksRepository.getVoiceSearchMicrophoneIdFlow().first() }.getOrNull()
            preferredMicrophoneId = preferredMicrophoneId ?: storedId
        }
        // Why: a report the previous recognizer sent after listen() must not carry over to the one about to start.
        isPreferredMicrophoneUnavailable = false
        return preferredMicrophoneId
    }

    // Why: the next sheet only offers the inputs the platform reports for it, as one may have been unplugged since.
    fun hide() {
        state = BookVoiceSearchState.Hidden
        microphones = emptyList()
        defaultMicrophoneId = null
        dismissMicrophoneMenu()
    }

    // Why: false for a transcript that arrives after the sheet stopped listening, which changes nothing.
    fun updateTranscript(transcript: String): Boolean {
        if (state !is BookVoiceSearchState.Listening) return false
        state = BookVoiceSearchState.Listening(transcript)
        return true
    }

    // Why: false when the sheet had already closed (a late swipe on iOS), which is not the person giving up.
    fun cancelListening(): Boolean {
        if (state == BookVoiceSearchState.Hidden) return false
        trackEvent(
            name = analytics.cancelledEventName,
            params = emptyMap(),
        )
        hide()
        return true
    }

    // Why: false for a failure the recognizer delivers after the sheet stopped listening.
    fun applyFailure(failure: BookVoiceSearchFailure): Boolean {
        if (state !is BookVoiceSearchState.Listening) return false
        trackEvent(
            name = analytics.failedEventName,
            params = mapOf(AnalyticsParams.REASON to failure.key),
        )
        when (failure) {
            BookVoiceSearchFailure.NotUnderstood -> state = BookVoiceSearchState.NotUnderstood

            BookVoiceSearchFailure.MicrophoneDenied -> {
                state = BookVoiceSearchState.MicrophoneDenied
                dismissMicrophoneMenu()
            }

            BookVoiceSearchFailure.Unavailable -> hide()
        }
        return true
    }

    fun updateMicrophones(
        microphones: List<BookMicrophone>,
        defaultMicrophoneId: String?,
    ) {
        this.microphones = microphones
        this.defaultMicrophoneId = defaultMicrophoneId
    }

    /*
     * Why: the text to search for, or null when there is none: a result after the sheet closed changes nothing, and
     * silence asks the person to try again.
     */
    fun findResultQueryOrNull(transcript: String): String? {
        if (state !is BookVoiceSearchState.Listening) return null
        if (transcript.isBlank()) {
            applyFailure(BookVoiceSearchFailure.NotUnderstood)
            return null
        }
        hide()
        return transcript.trim()
    }

    // Why: an input that couldn't be captured stays remembered: it is only this session that listens on the default.
    fun markPreferredMicrophoneUnavailable() {
        isPreferredMicrophoneUnavailable = true
    }

    fun setMicrophoneMenuOpen(isOpen: Boolean) {
        isMicrophoneMenuOpen = isOpen
    }

    // Why: a menu the sheet takes with it never reports closing, which would leave its opening without a dismissal.
    private fun dismissMicrophoneMenu() {
        if (!isMicrophoneMenuOpen) return
        isMicrophoneMenuOpen = false
        trackEvent(
            name = analytics.microphoneMenuDismissedEventName,
            params = emptyMap(),
        )
    }

    // Why: false when there is nothing to change, so the caller keeps listening as it was.
    fun selectMicrophone(microphoneId: String): Boolean {
        val picker = microphonePicker ?: return false
        val hasPicker = state is BookVoiceSearchState.Listening || state == BookVoiceSearchState.NotUnderstood
        val isOffered = picker.microphones.any { it.id == microphoneId }
        if (!hasPicker || !isOffered || picker.selectedId == microphoneId) return false
        preferredMicrophoneId = microphoneId
        trackEvent(
            name = analytics.microphoneSelectedEventName,
            params = mapOf(AnalyticsParams.IS_DEFAULT to (microphoneId == defaultMicrophoneId)),
        )
        return true
    }
}
