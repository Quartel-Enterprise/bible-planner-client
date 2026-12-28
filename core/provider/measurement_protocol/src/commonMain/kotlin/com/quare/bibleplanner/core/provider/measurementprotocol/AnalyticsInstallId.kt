package com.quare.bibleplanner.core.provider.measurementprotocol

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
    platform: String,
) {
    private val key = stringPreferencesKey("${platform}_analytics_install_id")

    // Why: it never changes once stored, so only the first event of a run goes to the disk for it.
    private var loadedId: String? = null

    suspend fun load(): String = loadedId ?: loadStoredOrNewId().also { id -> loadedId = id }

    private suspend fun loadStoredOrNewId(): String {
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
