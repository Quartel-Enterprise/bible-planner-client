package com.quare.bibleplanner.nativeui.root

import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarController
import com.quare.bibleplanner.core.presentation.snackbar.resolveText
import com.quare.bibleplanner.nativeui.NativeOverlayCardHost
import com.quare.bibleplanner.nativeui.NativeScreen
import com.quare.bibleplanner.nativeui.NativeScreenFactory
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.map
import org.koin.mp.KoinPlatform

// Why: a message of the root's snackbar, its text already in the in-app language.
class NativeSnackbarMessage internal constructor(
    val text: String,
    val isDismissible: Boolean,
)

/*
 * Why: what AndroidRootNavDisplay draws over the screens besides the back stack, for the SwiftUI root: the snackbar every
 * screen shows its messages on (AppSnackbarController, which outlives the screen that sends to it), the card that
 * follows the day studies generating in the background, and the mini player of the chapter playing. Swift keeps one
 * for the root's lifetime and disposes it with the root. The in-app update download the Compose root also shows never
 * starts on iOS, which updates through the App Store.
 */
class NativeRootOverlays(
    screenFactory: NativeScreenFactory,
    onCardLayoutChange: () -> Unit,
) {
    private val scope = MainScope()

    // Why: tells Swift whether the card shows and how tall it is, so the root hosts its view at that height only.
    val cardHost = NativeOverlayCardHost(onChange = onCardLayoutChange)

    val card: NativeScreen = screenFactory.createDayStudyBackgroundGenerationScreen(cardHost)

    // Why: listening goes on once the reader closes, so its mini player floats over every page but a reader's.
    val miniPlayerHost = NativeOverlayCardHost(onChange = onCardLayoutChange)

    val miniPlayer: NativeScreen = screenFactory.createListeningMiniPlayerScreen(miniPlayerHost)

    /*
     * Why: a shared Compose screen (the login sheet) still sends a string resource, which is read here as it shows,
     * as AndroidRootNavDisplay reads it; SwiftUI screens send the text they resolved.
     */
    val snackbarWatcher: FlowWatcher<NativeSnackbarMessage> = FlowWatcher(
        flow = KoinPlatform.getKoin().get<AppSnackbarController>().messages.map { message ->
            NativeSnackbarMessage(
                text = message.resolveText(),
                isDismissible = message.isDismissible,
            )
        },
        scope = scope,
    )

    fun dispose() {
        scope.cancel()
        card.dispose()
        miniPlayer.dispose()
    }
}
