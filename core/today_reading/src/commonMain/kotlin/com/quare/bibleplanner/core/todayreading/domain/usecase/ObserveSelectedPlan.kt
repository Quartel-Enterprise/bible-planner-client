package com.quare.bibleplanner.core.todayreading.domain.usecase

import com.quare.bibleplanner.core.todayreading.domain.model.SelectedPlanModel
import kotlinx.coroutines.flow.Flow

fun interface ObserveSelectedPlan {
    operator fun invoke(): Flow<SelectedPlanModel>
}
