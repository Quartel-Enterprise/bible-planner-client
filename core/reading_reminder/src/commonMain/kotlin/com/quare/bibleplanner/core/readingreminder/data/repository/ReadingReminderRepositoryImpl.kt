package com.quare.bibleplanner.core.readingreminder.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.quare.bibleplanner.core.datastore.read
import com.quare.bibleplanner.core.datastore.write
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderSettingsModel
import com.quare.bibleplanner.core.readingreminder.domain.repository.ReadingReminderRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/*
 * Why: kept only on this device, never synced: the hour that suits a phone isn't the one that suits a tablet, and
 * two devices reminding of the same reading would be noise.
 */
internal class ReadingReminderRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
) : ReadingReminderRepository {
    private val enabledKey = booleanPreferencesKey("reading_reminder_enabled")
    private val secondOfDayKey = intPreferencesKey("reading_reminder_second_of_day")
    private val nextEpochDayKey = intPreferencesKey("reading_reminder_next_epoch_day")
    private val defaultTime = LocalTime(
        hour = 7,
        minute = 0,
    )

    override fun observeSettings(): Flow<ReadingReminderSettingsModel> = dataStore.data
        .map { preferences ->
            ReadingReminderSettingsModel(
                isEnabled = preferences[enabledKey] == true,
                time = preferences[secondOfDayKey]?.let(LocalTime::fromSecondOfDay) ?: defaultTime,
            )
        }.distinctUntilChanged()

    override suspend fun setEnabled(isEnabled: Boolean) {
        dataStore.write(
            key = enabledKey,
            value = isEnabled,
        )
    }

    override suspend fun setTime(time: LocalTime) {
        dataStore.write(
            key = secondOfDayKey,
            value = time.toSecondOfDay(),
        )
    }

    override suspend fun getNextDate(): LocalDate? = dataStore.read(nextEpochDayKey)?.let(LocalDate::fromEpochDays)

    override suspend fun setNextDate(date: LocalDate?) {
        dataStore.edit { preferences ->
            if (date == null) {
                preferences.remove(nextEpochDayKey)
            } else {
                preferences[nextEpochDayKey] = date.toEpochDays().toInt()
            }
        }
    }
}
