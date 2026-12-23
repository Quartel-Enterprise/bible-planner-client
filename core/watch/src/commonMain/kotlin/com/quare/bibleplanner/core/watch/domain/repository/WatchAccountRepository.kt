package com.quare.bibleplanner.core.watch.domain.repository

import com.quare.bibleplanner.core.watch.domain.model.WatchAccountState
import kotlinx.coroutines.flow.Flow

interface WatchAccountRepository {
    fun observeState(): Flow<WatchAccountState>

    suspend fun setState(state: WatchAccountState)

    suspend fun setConnected(userId: String)

    suspend fun getLastConnectedUserId(): String?
}
