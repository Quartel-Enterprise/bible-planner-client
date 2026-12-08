package com.quare.bibleplanner.core.episodes

import co.touchlab.kermit.Logger
import com.google.firebase.appcheck.AppCheckProviderFactory
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.quare.bibleplanner.core.utils.suspendRunCatching

private const val DEBUG_PROVIDER_FACTORY = "com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory"
private const val GET_INSTANCE = "getInstance"
private const val LOG_TAG = "AppCheck"

/*
 * Why: before anything asks for a token. A release build proves itself with Play Integrity. A debug build isn't
 * signed by Play, so it uses the debug provider, whose token (logged once) is registered in the Firebase console;
 * only the app's debug build ships that library, so it's looked up by name and never reaches a release build.
 */
fun configureAppCheck(isDebug: Boolean) {
    val debugProviderFactory = if (isDebug) findDebugProviderFactory() else null
    val factory = debugProviderFactory ?: PlayIntegrityAppCheckProviderFactory.getInstance()
    val appCheck = FirebaseAppCheck.getInstance()
    appCheck.installAppCheckProviderFactory(factory)
    // Why: only episodes need a token, so it's fetched when one is asked for, not refreshed for every user from launch.
    appCheck.setTokenAutoRefreshEnabled(false)
}

// Why: a debug build that lacks the debug provider falls back to Play Integrity, which refuses it.
private fun findDebugProviderFactory(): AppCheckProviderFactory? = suspendRunCatching {
    Class.forName(DEBUG_PROVIDER_FACTORY).getMethod(GET_INSTANCE).invoke(null) as AppCheckProviderFactory
}.onFailure { failure ->
    Logger.withTag(LOG_TAG).w(failure) { "No App Check debug provider, falling back to Play Integrity" }
}.getOrNull()
