package com.quare.bibleplanner.core.provider.appcheck

import android.content.Context
import androidx.core.content.edit
import co.touchlab.kermit.Logger
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.AppCheckProviderFactory
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.quare.bibleplanner.core.utils.suspendRunCatching

private const val DEBUG_PROVIDER_FACTORY = "com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory"
private const val GET_INSTANCE = "getInstance"
private const val LOG_TAG = "AppCheck"
private const val DEBUG_SECRET_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"

/*
 * Why: before anything asks for a token. A release build proves itself with Play Integrity. A debug build isn't
 * signed by Play, so it uses the debug provider, whose token is registered in the Firebase console: the fixed
 * debugToken when the build has one, so a new emulator needs no new registration, else one made per install and
 * logged once. Only the app's debug build ships that library, so it's looked up by name and never reaches a release.
 */
fun configureAppCheck(
    isDebug: Boolean,
    debugToken: String?,
) {
    val debugProviderFactory = if (isDebug) findDebugProviderFactory() else null
    if (debugProviderFactory != null && !debugToken.isNullOrBlank()) storeDebugSecret(debugToken)
    val factory = debugProviderFactory ?: PlayIntegrityAppCheckProviderFactory.getInstance()
    val appCheck = FirebaseAppCheck.getInstance()
    appCheck.installAppCheckProviderFactory(factory)
    // Why: a token is fetched when a function call asks for one and cached, not refreshed in the background.
    appCheck.setTokenAutoRefreshEnabled(false)
}

// Why: a debug build that lacks the debug provider falls back to Play Integrity, which refuses it.
private fun findDebugProviderFactory(): AppCheckProviderFactory? = suspendRunCatching {
    Class.forName(DEBUG_PROVIDER_FACTORY).getMethod(GET_INSTANCE).invoke(null) as AppCheckProviderFactory
}.onFailure { failure ->
    Logger.withTag(LOG_TAG).w(failure) { "No App Check debug provider, falling back to Play Integrity" }
}.getOrNull()

// Why: where the debug provider keeps its secret (its StorageHelper), read before it makes one of its own.
private fun storeDebugSecret(debugToken: String) {
    val app = FirebaseApp.getInstance()
    app.applicationContext
        .getSharedPreferences(DEBUG_SECRET_STORE_PREFIX + app.persistenceKey, Context.MODE_PRIVATE)
        .edit { putString(DEBUG_SECRET_KEY, debugToken) }
}
