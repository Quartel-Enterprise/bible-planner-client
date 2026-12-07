package com.quare.bibleplanner.android.feature.books

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.quare.bibleplanner.feature.books.presentation.model.BookVoiceSearchFailure
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiEvent

// Why: one recognizer per tab, reused across searches and destroyed with the tab, since creating one binds a service.
internal class BooksVoiceRecognizer(
    private val context: Context,
    private val onEvent: (BooksUiEvent) -> Unit,
) {
    private var recognizer: SpeechRecognizer? = null

    var isListening: Boolean = false
        private set

    fun start(languageTag: String) {
        val activeRecognizer = recognizer ?: SpeechRecognizer.createSpeechRecognizer(context).also { created ->
            created.setRecognitionListener(listener)
            recognizer = created
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        isListening = true
        activeRecognizer.startListening(intent)
    }

    fun stop() {
        isListening = false
        recognizer?.cancel()
    }

    fun destroy() {
        isListening = false
        recognizer?.destroy()
        recognizer = null
    }

    private val listener = object : RecognitionListener {
        override fun onPartialResults(partialResults: Bundle?) {
            partialResults.findFirstTranscript()?.let { transcript ->
                onEvent(BooksUiEvent.OnVoiceSearchTranscript(transcript))
            }
        }

        override fun onResults(results: Bundle?) {
            isListening = false
            onEvent(BooksUiEvent.OnVoiceSearchResult(results.findFirstTranscript().orEmpty()))
        }

        override fun onError(error: Int) {
            isListening = false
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

    // Why: a lost connection or a busy service reads to the person as "didn't get that", with a retry.
    private fun Int.toFailure(): BookVoiceSearchFailure = if (this == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
        BookVoiceSearchFailure.MicrophoneDenied
    } else {
        BookVoiceSearchFailure.NotUnderstood
    }
}
