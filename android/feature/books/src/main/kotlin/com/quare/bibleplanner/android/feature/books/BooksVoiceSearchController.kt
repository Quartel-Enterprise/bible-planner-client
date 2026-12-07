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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.quare.bibleplanner.feature.books.presentation.model.BookVoiceSearchFailure
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiEvent
import java.util.Locale

// Why: the Books tab's side of voice search: asks for the microphone, runs the recognizer and opens the app settings.
internal class BooksVoiceSearchController(
    private val context: Context,
    private val recognizer: BooksVoiceRecognizer,
    private val requestMicrophone: () -> Unit,
) {
    val isAvailable: Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun start() {
        val isGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        if (isGranted) recognizer.start(languageTag = getAppLanguageTag()) else requestMicrophone()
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
             * keep "Listening…" with no recognizer behind it, so a session cut short is cancelled.
             */
            if (recognizer.isListening) currentOnEvent(BooksUiEvent.OnVoiceSearchCancel)
            recognizer.stop()
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        if (isGranted) {
            recognizer.start(languageTag = getAppLanguageTag())
        } else {
            currentOnEvent(BooksUiEvent.OnVoiceSearchFailure(BookVoiceSearchFailure.MicrophoneDenied))
        }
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
        )
    }
}

/*
 * Why: the recognizer listens in the language the book names are shown in, which AndroidLanguageProvider resolves
 * from Locale.getDefault the same way: Brazilian Portuguese, any Spanish, or English for every other language.
 */
private fun getAppLanguageTag(): String {
    val locale = Locale.getDefault()
    return when {
        locale.language == "pt" && locale.country == "BR" -> "pt-BR"
        locale.language.startsWith("es") -> locale.toLanguageTag()
        else -> "en-US"
    }
}
