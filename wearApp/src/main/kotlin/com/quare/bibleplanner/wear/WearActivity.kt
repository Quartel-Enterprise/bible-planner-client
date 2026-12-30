package com.quare.bibleplanner.wear

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.wear.nowplaying.isOpenPlayer
import org.koin.android.ext.android.inject

class WearActivity : ComponentActivity() {
    private val appForegroundStateHolder: AppForegroundStateHolder by inject()
    private var isPlayerRequested by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // Why: a recreated activity gets the intent that first opened it again, whose player may have been left since.
        if (savedInstanceState == null) requestPlayer(intent)
        setContent {
            WearAppRoot(
                isPlayerRequested = isPlayerRequested,
                onPlayerRequestHandled = { isPlayerRequested = false },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        requestPlayer(intent)
    }

    override fun onStart() {
        super.onStart()
        appForegroundStateHolder.onForegrounded()
    }

    override fun onStop() {
        appForegroundStateHolder.onBackgrounded()
        super.onStop()
    }

    private fun requestPlayer(intent: Intent) {
        if (intent.isOpenPlayer()) isPlayerRequested = true
    }
}
