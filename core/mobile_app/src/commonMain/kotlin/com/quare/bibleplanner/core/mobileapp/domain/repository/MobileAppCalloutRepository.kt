package com.quare.bibleplanner.core.mobileapp.domain.repository

import kotlinx.coroutines.flow.Flow

interface MobileAppCalloutRepository {
    fun observeIsDismissed(): Flow<Boolean>

    suspend fun dismiss()
}
