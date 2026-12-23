package com.quare.bibleplanner.wear

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import org.koin.android.ext.android.inject

class WearActivity : ComponentActivity() {
    private val appForegroundStateHolder: AppForegroundStateHolder by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setContent {
            WearAppRoot()
        }
    }

    override fun onStart() {
        super.onStart()
        appForegroundStateHolder.onForegrounded()
    }

    override fun onStop() {
        appForegroundStateHolder.onBackgrounded()
        super.onStop()
    }
}
