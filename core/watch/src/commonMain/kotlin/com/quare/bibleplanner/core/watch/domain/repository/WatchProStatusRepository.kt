package com.quare.bibleplanner.core.watch.domain.repository

import kotlinx.coroutines.flow.Flow

interface WatchProStatusRepository {
    fun observeIsPro(): Flow<Boolean>

    suspend fun loadIsPro(): Boolean

    suspend fun fetchIsPro(): Boolean

    suspend fun clear()
}
