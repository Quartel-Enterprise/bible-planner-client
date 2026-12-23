package com.quare.bibleplanner.core.prostatus.domain.usecase

import kotlinx.coroutines.flow.Flow

fun interface ObserveIsProUser {
    operator fun invoke(): Flow<Boolean>
}
