package com.quare.bibleplanner.core.watch.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.chapterlistening.domain.repository.ChapterListeningUnlockRepository
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.core.watch.domain.repository.WatchProStatusRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

/*
 * Why: the subscription is bought on the phone and the store billing doesn't run on the watch, so the server's listening
 * status is what tells the account has Pro. The last answer is kept for the watch without a connection.
 */
internal class WatchProStatusRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
    private val unlockRepository: ChapterListeningUnlockRepository,
    private val currentTimestampProvider: CurrentTimestampProvider,
) : WatchProStatusRepository {
    private val proMaxAge: Duration = 1.hours

    // Why: someone who has just subscribed on the phone goes back to the watch right away.
    private val freeMaxAge: Duration = 1.minutes
    private val isProKey = booleanPreferencesKey(IS_PRO_KEY)
    private val checkedAtKey = longPreferencesKey(CHECKED_AT_KEY)

    // Why: the last answer shows at once, and the server's replaces it when it arrives.
    override fun observeIsPro(): Flow<Boolean> = channelFlow {
        launch { fetchIsPro() }
        dataStore.data
            .map { preferences -> preferences.isPro() }
            .distinctUntilChanged()
            .collect(::send)
    }

    // Why: the player asks it between two chapters, and waiting for the server there would be heard as silence.
    override suspend fun loadIsPro(): Boolean = dataStore.data.first().isPro()

    // Why: it renews the answer in the background, so a store that can't be read or written must not end the app.
    override suspend fun fetchIsPro(): Boolean = suspendRunCatching { fetchFreshIsPro() }
        .onFailure { throwable -> Logger.e(throwable) { "Could not renew what the watch knows about Pro" } }
        .getOrDefault(false)

    override suspend fun clear() {
        dataStore.edit { preferences ->
            preferences.remove(isProKey)
            preferences.remove(checkedAtKey)
        }
    }

    private suspend fun fetchFreshIsPro(): Boolean {
        val preferences = dataStore.data.first()
        if (preferences.isFresh()) return preferences.isPro()
        val isPro = unlockRepository.fetchAccountStatus()?.isUnlimited ?: return preferences.isPro()
        dataStore.edit { mutablePreferences ->
            mutablePreferences[isProKey] = isPro
            mutablePreferences[checkedAtKey] = currentTimestampProvider.getCurrentTimestamp()
        }
        return isPro
    }

    private fun Preferences.isPro(): Boolean = this[isProKey] == true

    private fun Preferences.isFresh(): Boolean {
        val checkedAt = this[checkedAtKey] ?: return false
        val age = (currentTimestampProvider.getCurrentTimestamp() - checkedAt).milliseconds
        // Why: a negative age means the clock moved back since the check, so the stored answer can't be trusted.
        return !age.isNegative() && age < if (isPro()) proMaxAge else freeMaxAge
    }

    private companion object {
        const val IS_PRO_KEY = "watch_is_pro"
        const val CHECKED_AT_KEY = "watch_is_pro_checked_at"
    }
}
