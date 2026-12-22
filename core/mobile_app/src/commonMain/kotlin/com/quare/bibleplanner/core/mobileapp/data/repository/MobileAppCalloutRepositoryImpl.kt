package com.quare.bibleplanner.core.mobileapp.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.quare.bibleplanner.core.datastore.write
import com.quare.bibleplanner.core.mobileapp.domain.repository.MobileAppCalloutRepository
import com.quare.bibleplanner.core.utils.orFalse
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Why: kept on the device only, so dismissing the callout on one computer leaves it on the others.
internal class MobileAppCalloutRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
) : MobileAppCalloutRepository {
    private val dismissedKey = booleanPreferencesKey("mobile_app_callout_dismissed")

    override fun observeIsDismissed(): Flow<Boolean> = dataStore.data.map { it[dismissedKey].orFalse() }

    override suspend fun dismiss() {
        dataStore.write(
            key = dismissedKey,
            value = true,
        )
    }
}
