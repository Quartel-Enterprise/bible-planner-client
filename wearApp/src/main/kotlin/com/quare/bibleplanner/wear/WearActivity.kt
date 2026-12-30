package com.quare.bibleplanner.wear

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.quare.bibleplanner.core.devsignin.domain.usecase.SignInToTestAccountAtLaunch
import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.wear.nowplaying.isOpenPlayer
import org.koin.android.ext.android.inject

class WearActivity : ComponentActivity() {
    private val appForegroundStateHolder: AppForegroundStateHolder by inject()
    private val signInToTestAccountAtLaunch: SignInToTestAccountAtLaunch by inject()
    private var isPlayerRequested by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // Why: a recreated activity gets the intent that first opened it again, whose player may have been left since.
        if (savedInstanceState == null) {
            requestPlayer(intent)
            handleTestAccount(intent)
        }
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
        handleTestAccount(intent)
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

    // Why: `adb shell am start --es test_account pro` opens a debug build signed in; any other build ignores it.
    private fun handleTestAccount(intent: Intent) {
        // Why: the recents hand the first intent over again, and would sign in again a watch signed out since.
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        // Why: read first, so a launch without it, as every launch of a shipped app is, builds nothing of the sign-in.
        val accountName = intent.getStringExtra(EXTRA_TEST_ACCOUNT) ?: return
        signInToTestAccountAtLaunch(accountName)
    }

    private companion object {
        const val EXTRA_TEST_ACCOUNT = "test_account"
    }
}
