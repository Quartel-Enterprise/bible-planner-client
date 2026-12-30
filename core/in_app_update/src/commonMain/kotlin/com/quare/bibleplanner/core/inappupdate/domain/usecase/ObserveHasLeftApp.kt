package com.quare.bibleplanner.core.inappupdate.domain.usecase

import kotlinx.coroutines.flow.Flow

fun interface ObserveHasLeftApp {
    operator fun invoke(): Flow<Boolean>
}
