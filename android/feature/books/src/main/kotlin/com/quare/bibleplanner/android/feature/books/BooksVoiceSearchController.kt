package com.quare.bibleplanner.android.feature.books

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.quare.bibleplanner.feature.books.presentation.model.BookVoiceSearchFailure
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiEvent

// Why: the Books tab's side of voice search: asks for the microphone, runs the recognizer and opens the app settings.
internal class BooksVoiceSearchController(
    private val context: Context,
    private val recognizer: BooksVoiceRecognizer,
    private val requestMicrophone: () -> Unit,
    private val onEvent: (BooksUiEvent) -> Unit,
) {
    val isAvailable: Boolean = SpeechRecognizer.isRecognitionAvailable(context)
    private var languageTag: String? = null

    // Why: languageTag is the app language the ViewModel sends, the one the book names are shown in.
    fun start(languageTag: String) {
        this.languageTag = languageTag
        val isGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (isGranted) recognizer.start(languageTag) else requestMicrophone()
    }

    fun onMicrophoneResult(isGranted: Boolean) {
        val pendingLanguageTag = languageTag
        if (isGranted && pendingLanguageTag != null) {
            recognizer.start(pendingLanguageTag)
        } else {
            onEvent(BooksUiEvent.OnVoiceSearchFailure(BookVoiceSearchFailure.MicrophoneDenied))
        }
    }

    fun stop() {
        recognizer.stop()
    }

    fun openSettings() {
        val appDetails = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts(
                "package",
                context.packageName,
                null,
            ),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(appDetails)
    }
}

@Composable
internal fun rememberBooksVoiceSearchController(onEvent: (BooksUiEvent) -> Unit): BooksVoiceSearchController {
    val context = LocalContext.current
    val currentOnEvent by rememberUpdatedState(onEvent)
    val recognizer = remember(context) {
        BooksVoiceRecognizer(
            context = context,
            onEvent = { event -> currentOnEvent(event) },
        )
    }
    DisposableEffect(recognizer) {
        onDispose {
            /*
             * Why: the ViewModel outlives the screen (a rotation, a theme or language change), and its sheet would
             * keep "Listening…" with no recognizer behind it, so a session cut short closes it, untracked.
             */
            if (recognizer.isListening) currentOnEvent(BooksUiEvent.OnVoiceSearchInterrupted)
            recognizer.stop()
        }
    }
    val controllerHolder = remember { mutableStateOf<BooksVoiceSearchController?>(null) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        controllerHolder.value?.onMicrophoneResult(isGranted)
    }
    return remember(
        context,
        recognizer,
        permissionLauncher,
    ) {
        BooksVoiceSearchController(
            context = context,
            recognizer = recognizer,
            requestMicrophone = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
            onEvent = { event -> currentOnEvent(event) },
        ).also { controller -> controllerHolder.value = controller }
    }
}
