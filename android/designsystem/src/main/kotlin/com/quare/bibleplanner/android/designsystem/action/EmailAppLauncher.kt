package com.quare.bibleplanner.android.designsystem.action

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

/*
 * Why: a second tap before the email app (or the chat of openPage) shows up would open it twice. The guard lifts when the user comes back to the
 * app, or at once when the launch fails, so it never depends on how fast the app starts.
 */
class EmailAppLauncher internal constructor(
    private val context: Context,
) {
    private var isOpening = false

    // Why: false tells the screen to offer the address, since a tap that opens nothing looks broken.
    fun open(mailto: String): Boolean = openOnce(Intent(Intent.ACTION_SENDTO, Uri.parse(mailto)))

    // Why: for a message that starts on a web address, such as WhatsApp's, whose app or a browser opens it.
    fun openPage(url: String): Boolean = openOnce(Intent(Intent.ACTION_VIEW, Uri.parse(url)))

    internal fun onResumed() {
        isOpening = false
    }

    private fun openOnce(intent: Intent): Boolean {
        if (!isOpening) isOpening = launch(intent)
        return isOpening
    }

    private fun launch(intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        // Why: a work profile policy or a non-exported mail activity can refuse the launch, like no email app.
        false
    }
}

@Composable
fun rememberEmailAppLauncher(): EmailAppLauncher {
    val context = LocalContext.current
    val launcher = remember(context) { EmailAppLauncher(context) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { launcher.onResumed() }
    return launcher
}
