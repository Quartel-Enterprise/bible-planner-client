package com.quare.bibleplanner.core.episodes

import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

/*
 * Why: before anything asks for a token. A release build proves itself with Play Integrity; a debug build isn't
 * signed by Play, so it uses the debug provider, whose token (logged once) is registered in the Firebase console.
 */
fun configureAppCheck(isDebug: Boolean) {
    val factory = if (isDebug) {
        DebugAppCheckProviderFactory.getInstance()
    } else {
        PlayIntegrityAppCheckProviderFactory.getInstance()
    }
    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(factory)
}
