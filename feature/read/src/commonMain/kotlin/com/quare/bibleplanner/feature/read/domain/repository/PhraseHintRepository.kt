package com.quare.bibleplanner.feature.read.domain.repository

import kotlinx.coroutines.flow.Flow

// Why: kept on this device alone, since the gesture it teaches depends on the device.
interface PhraseHintRepository {
    fun observeIsPending(): Flow<Boolean>

    suspend fun setAsSeen()
}
