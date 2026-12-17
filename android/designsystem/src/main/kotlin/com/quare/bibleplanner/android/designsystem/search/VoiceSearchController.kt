package com.quare.bibleplanner.android.designsystem.search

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
import com.quare.bibleplanner.core.books.presentation.model.BookVoiceSearchFailure

// Why: a tab's side of voice search: asks for the microphone, runs the recognizer and opens the app settings.
class VoiceSearchController internal constructor(
    private val context: Context,
    private val recognizer: VoiceSearchRecognizer,
    private val requestMicrophone: () -> Unit,
    private val events: () -> VoiceSearchEvents,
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
            events().onFailure(BookVoiceSearchFailure.MicrophoneDenied)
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
fun rememberVoiceSearchController(events: VoiceSearchEvents): VoiceSearchController {
    val context = LocalContext.current
    val currentEvents by rememberUpdatedState(events)
    val recognizer = remember(context) {
        VoiceSearchRecognizer(
            context = context,
            events = { currentEvents },
        )
    }
    DisposableEffect(recognizer) {
        onDispose {
            /*
             * Why: the ViewModel outlives the screen (a rotation, a theme or language change), and its sheet would
             * keep "Listening…" with no recognizer behind it, so a session cut short closes it, untracked.
             */
            if (recognizer.isListening) currentEvents.onInterrupted()
            recognizer.stop()
        }
    }
    val controllerHolder = remember { mutableStateOf<VoiceSearchController?>(null) }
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
        VoiceSearchController(
            context = context,
            recognizer = recognizer,
            requestMicrophone = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
            events = { currentEvents },
        ).also { controller -> controllerHolder.value = controller }
    }
}
