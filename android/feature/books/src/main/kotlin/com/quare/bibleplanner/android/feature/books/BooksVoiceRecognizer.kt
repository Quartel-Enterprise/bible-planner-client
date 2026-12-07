package com.quare.bibleplanner.android.feature.books

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.quare.bibleplanner.feature.books.presentation.model.BookVoiceSearchFailure
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiEvent

/*
 * Why: each search gets a recognizer of its own, so a late callback of a cancelled one (a busy or cancelled error)
 * never reaches the search that replaced it.
 */
internal class BooksVoiceRecognizer(
    private val context: Context,
    private val onEvent: (BooksUiEvent) -> Unit,
) {
    private var recognizer: SpeechRecognizer? = null
    private var session: Int = 0

    val isListening: Boolean
        get() = recognizer != null

    fun start(languageTag: String) {
        if (isListening) return
        session += 1
        val currentSession = session
        val created = SpeechRecognizer.createSpeechRecognizer(context)
        created.setRecognitionListener(SessionListener(currentSession))
        recognizer = created
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        created.startListening(intent)
    }

    fun stop() {
        session += 1
        recognizer?.destroy()
        recognizer = null
    }

    private inner class SessionListener(
        private val listenerSession: Int,
    ) : RecognitionListener {
        private val isCurrent: Boolean
            get() = listenerSession == session

        override fun onPartialResults(partialResults: Bundle?) {
            if (!isCurrent) return
            partialResults.findFirstTranscript()?.let { transcript ->
                onEvent(BooksUiEvent.OnVoiceSearchTranscript(transcript))
            }
        }

        override fun onResults(results: Bundle?) {
            if (!isCurrent) return
            val transcript = results.findFirstTranscript().orEmpty()
            stop()
            onEvent(BooksUiEvent.OnVoiceSearchResult(transcript))
        }

        override fun onError(error: Int) {
            if (!isCurrent) return
            stop()
            onEvent(BooksUiEvent.OnVoiceSearchFailure(error.toFailure()))
        }

        override fun onReadyForSpeech(params: Bundle?) {
            // Why: the search only needs the partial and final results and the errors.
        }

        override fun onBeginningOfSpeech() {
            // Why: the search only needs the partial and final results and the errors.
        }

        override fun onRmsChanged(rmsdB: Float) {
            // Why: the search only needs the partial and final results and the errors.
        }

        override fun onBufferReceived(buffer: ByteArray?) {
            // Why: the search only needs the partial and final results and the errors.
        }

        override fun onEndOfSpeech() {
            // Why: the search only needs the partial and final results and the errors.
        }

        override fun onEvent(
            eventType: Int,
            params: Bundle?,
        ) {
            // Why: the search only needs the partial and final results and the errors.
        }
    }

    private fun Bundle?.findFirstTranscript(): String? = this
        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        ?.firstOrNull()

    /*
     * Why: a lost connection or a busy service reads to the person as "didn't get that", with a retry; a language the
     * recognizer can't listen in would fail every retry the same way, so it closes the sheet instead. The language
     * errors are API 31 constants, inlined, which older recognizers never report.
     */
    @SuppressLint("InlinedApi")
    private fun Int.toFailure(): BookVoiceSearchFailure = when (this) {
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> BookVoiceSearchFailure.MicrophoneDenied

        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
        SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE,
        -> BookVoiceSearchFailure.Unavailable

        else -> BookVoiceSearchFailure.NotUnderstood
    }
}
