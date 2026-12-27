package com.quare.bibleplanner.windows.bridge.reporting

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlin.random.Random
import kotlin.time.Clock

// Why: GA4 counts people by a random id each install makes for itself, which names no account.
internal class AnalyticsInstallId(
    private val dataStore: DataStore<Preferences>,
    private val clock: Clock,
) {
    private val key = stringPreferencesKey("windows_analytics_install_id")

    suspend fun get(): String {
        val preferences = dataStore.edit { stored ->
            if (stored[key] == null) stored[key] = createId()
        }
        return preferences[key].orEmpty()
    }

    // Why: the format GA4 asks for, two numbers, which its own web tag makes the same way.
    private fun createId(): String {
        val random = Random.nextInt(
            from = 1,
            until = Int.MAX_VALUE,
        )
        return "$random.${clock.now().epochSeconds}"
    }
}
