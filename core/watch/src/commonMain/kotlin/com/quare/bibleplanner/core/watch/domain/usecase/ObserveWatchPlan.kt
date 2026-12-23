package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.watch.domain.model.WatchPlanModel
import kotlinx.coroutines.flow.Flow

fun interface ObserveWatchPlan {
    operator fun invoke(): Flow<WatchPlanModel>
}
