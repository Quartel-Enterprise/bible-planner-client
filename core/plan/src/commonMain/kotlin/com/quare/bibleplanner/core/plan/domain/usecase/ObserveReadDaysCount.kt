package com.quare.bibleplanner.core.plan.domain.usecase

import kotlinx.coroutines.flow.Flow

fun interface ObserveReadDaysCount {
    operator fun invoke(): Flow<Int>
}
