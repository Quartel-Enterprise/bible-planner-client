package com.quare.bibleplanner.core.covers.data.datasource

import com.quare.bibleplanner.core.covers.data.model.CoverFilesLocation

/*
 * Why: the one place that knows how the published files are reached, so opening them to everybody, with no grant, would
 * change only what implements this. Throws when there is no way to them: offline, or without an App Check token.
 */
internal fun interface CoverFilesSource {
    suspend fun fetchLatest(): CoverFilesLocation
}
