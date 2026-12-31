package com.quare.bibleplanner.core.covers.domain.usecase

import kotlinx.coroutines.flow.Flow

// Why: the person's switch on this device. The system's request for less motion is for each UI to add.
fun interface ObserveCoverAnimationsEnabled {
    operator fun invoke(): Flow<Boolean>
}
