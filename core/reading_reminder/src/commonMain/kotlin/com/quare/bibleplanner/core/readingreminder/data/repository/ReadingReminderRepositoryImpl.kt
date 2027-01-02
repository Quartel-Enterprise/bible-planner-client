package com.quare.bibleplanner.core.readingreminder.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.quare.bibleplanner.core.datastore.read
import com.quare.bibleplanner.core.datastore.write
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderSettingsModel
import com.quare.bibleplanner.core.readingreminder.domain.repository.ReadingReminderRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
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
    private val settledEpochDayKey = longPreferencesKey("reading_reminder_settled_epoch_day")
    private val changedAtKey = stringPreferencesKey("reading_reminder_changed_at")
    private val snoozedUntilKey = stringPreferencesKey("reading_reminder_snoozed_until")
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
        dataStore.edit { preferences ->
            preferences[enabledKey] = isEnabled
            // Why: turned off and on again within the hour, what was put off before doesn't come back.
            if (!isEnabled) preferences.remove(snoozedUntilKey)
        }
    }

    override suspend fun setTime(time: LocalTime) {
        dataStore.write(
            key = secondOfDayKey,
            value = time.toSecondOfDay(),
        )
    }

    override suspend fun getSettledDate(): LocalDate? = dataStore
        .read(settledEpochDayKey)
        ?.let(LocalDate::fromEpochDays)

    override suspend fun setSettledDate(date: LocalDate) {
        dataStore.write(
            key = settledEpochDayKey,
            value = date.toEpochDays(),
        )
    }

    override suspend fun getChangedAt(): LocalDateTime? = dataStore
        .read(changedAtKey)
        ?.let(LocalDateTime::parse)

    override suspend fun setChangedAt(dateTime: LocalDateTime) {
        dataStore.write(
            key = changedAtKey,
            value = dateTime.toString(),
        )
    }

    override suspend fun getSnoozedUntil(): LocalDateTime? = dataStore
        .read(snoozedUntilKey)
        ?.let(LocalDateTime::parse)

    override suspend fun setSnoozedUntil(dateTime: LocalDateTime?) {
        dataStore.edit { preferences ->
            if (dateTime == null) {
                preferences.remove(snoozedUntilKey)
            } else {
                preferences[snoozedUntilKey] = dateTime.toString()
            }
        }
    }
}
