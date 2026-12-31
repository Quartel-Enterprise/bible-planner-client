package com.quare.bibleplanner.core.covers.domain.repository

import kotlinx.coroutines.flow.Flow

interface CoverSettingsRepository {
    fun observeAnimationsEnabled(): Flow<Boolean>

    suspend fun setAnimationsEnabled(isEnabled: Boolean)
}
