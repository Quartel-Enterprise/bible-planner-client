package com.quare.bibleplanner.core.books.domain.repository

import com.quare.bibleplanner.core.books.domain.model.VersionModel
import kotlinx.coroutines.flow.Flow

interface BibleVersionRepository {
    suspend fun getVersions(forceRefresh: Boolean): Result<List<VersionModel>>

    fun observeVersions(): Flow<List<VersionModel>>

    // Why: the list falls back to what the device has, so why the last request for it failed is told apart.
    fun observeLastFailure(): Flow<Throwable?>
}
