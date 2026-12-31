package com.quare.bibleplanner.core.covers.data.datasource

import com.quare.bibleplanner.core.covers.data.model.CoverFilesLocation
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

// Why: a version is many files, and on a slow connection its grant may end before the last one, so each asks here.
internal class CoverFilesLocator(
    private val source: CoverFilesSource,
    private val currentTimestampProvider: CurrentTimestampProvider,
) {
    private var latest: CoverFilesLocation? = null
    private var fetchedAt = 0L

    // Why: a clock set ahead makes a new grant look ended; it is good for this long, or every file would ask for one.
    private val usableFor: Duration = 1.minutes
    private val grantMargin: Duration = 1.minutes

    suspend fun fetchLatest(): CoverFilesLocation = source.fetchLatest().also { location ->
        latest = location
        fetchedAt = currentTimestampProvider.getCurrentTimestamp()
    }

    suspend fun getLocation(version: String): CoverFilesLocation {
        val location = latest?.takeIf { it.version == version && it.isOpen() } ?: fetchLatest()
        check(location.version == version) { "The covers moved to ${location.version} during the download" }
        return location
    }

    fun getOpenVersionOrNull(): String? = latest?.takeIf { it.isOpen() }?.version

    // Why: the grant may be what failed, so the next try asks for another one.
    fun forget() {
        latest = null
    }

    private fun CoverFilesLocation.isOpen(): Boolean {
        val now = currentTimestampProvider.getCurrentTimestamp()
        return expiresAtEpochMillis == null ||
            (expiresAtEpochMillis - now).milliseconds > grantMargin ||
            (now - fetchedAt).milliseconds in Duration.ZERO..usableFor
    }
}
