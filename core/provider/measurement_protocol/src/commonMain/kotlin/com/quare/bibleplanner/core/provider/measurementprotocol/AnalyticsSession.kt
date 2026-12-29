package com.quare.bibleplanner.core.provider.measurementprotocol

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import kotlinx.coroutines.flow.first
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/*
 * Why: Firebase's SDKs tell GA4 the session of each event, and here nobody else does. As with theirs, one goes on when the
 * app is opened again soon and ends after 30 minutes with no event, or a window left open for days would be one session.
 */
internal class AnalyticsSession(
    private val dataStore: DataStore<Preferences>,
    platform: String,
) {
    private val startedAtKey = longPreferencesKey("${platform}_analytics_session_started_at")
    private val lastEventAtKey = longPreferencesKey("${platform}_analytics_session_last_event_at")
    private val timeout: Duration = 30.minutes

    // Why: a session that goes on is saved at most once a minute, or each event would write to the disk.
    private val savingInterval: Duration = 1.minutes
    private var isLoaded = false
    private var startedAt: Instant? = null
    private var lastEventAt: Instant? = null
    private var savedAt: Instant? = null

    // Why: GA4 only takes digits, and drops the session of any other id without a word.
    suspend fun loadIdFor(happenedAt: Instant): Long {
        if (!isLoaded) loadStored()
        val isOver = lastEventAt?.let { last -> happenedAt - last > timeout } ?: true
        val start = startedAt?.takeUnless { isOver } ?: happenedAt
        startedAt = start
        lastEventAt = happenedAt
        val isSaved = !isOver && savedAt?.let { saved -> happenedAt - saved < savingInterval } == true
        if (!isSaved) {
            save(
                start = start,
                lastEvent = happenedAt,
            )
        }
        return start.epochSeconds
    }

    private suspend fun loadStored() {
        val stored = dataStore.data.first()
        startedAt = stored[startedAtKey]?.let(Instant::fromEpochMilliseconds)
        lastEventAt = stored[lastEventAtKey]?.let(Instant::fromEpochMilliseconds)
        savedAt = lastEventAt
        isLoaded = true
    }

    private suspend fun save(
        start: Instant,
        lastEvent: Instant,
    ) {
        dataStore.edit { stored ->
            stored[startedAtKey] = start.toEpochMilliseconds()
            stored[lastEventAtKey] = lastEvent.toEpochMilliseconds()
        }
        savedAt = lastEvent
    }
}
