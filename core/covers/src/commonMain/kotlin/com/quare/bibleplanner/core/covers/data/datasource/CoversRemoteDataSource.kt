package com.quare.bibleplanner.core.covers.data.datasource

import com.quare.bibleplanner.core.covers.data.model.CoverFilesLocation

internal interface CoversRemoteDataSource {
    suspend fun fetchText(
        location: CoverFilesLocation,
        path: String,
    ): String

    // Why: a pack holds a file per line, megabytes in all, so each one is handed over as it arrives.
    suspend fun fetchLines(
        location: CoverFilesLocation,
        path: String,
        onLine: suspend (String) -> Unit,
    )
}
