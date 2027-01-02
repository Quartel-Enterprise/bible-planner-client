package com.quare.bibleplanner.core.readingreminder.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.quare.bibleplanner.core.datastore.read
import com.quare.bibleplanner.core.datastore.write
import com.quare.bibleplanner.core.readingreminder.domain.repository.ReadingReminderOfferRepository

// Why: kept only on this device, never synced, like the reminder it offers.
internal class ReadingReminderOfferRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
) : ReadingReminderOfferRepository {
    private val answeredKey = booleanPreferencesKey("reading_reminder_offer_answered")

    override suspend fun isAnswered(): Boolean = dataStore.read(answeredKey) == true

    override suspend fun setAnswered() {
        dataStore.write(
            key = answeredKey,
            value = true,
        )
    }
}
