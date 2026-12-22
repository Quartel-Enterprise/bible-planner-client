package com.quare.bibleplanner.core.mobileapp.domain.usecase

import kotlinx.coroutines.flow.Flow

fun interface ObserveMobileAppCalloutVisible {
    operator fun invoke(): Flow<Boolean>
}
