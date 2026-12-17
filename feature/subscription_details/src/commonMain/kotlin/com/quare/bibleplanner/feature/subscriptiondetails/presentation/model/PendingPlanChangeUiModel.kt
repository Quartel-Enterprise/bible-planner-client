package com.quare.bibleplanner.feature.subscriptiondetails.presentation.model

import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import kotlinx.datetime.LocalDateTime

data class PendingPlanChangeUiModel(
    val targetPlan: ProPlanType,
    val effectiveDate: LocalDateTime,
)
