package com.quare.bibleplanner.android.feature.daystudy

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyGenerationError

internal fun DayStudyGenerationError.toConnectionFailureCause(): ConnectionFailureCause? = when (this) {
    DayStudyGenerationError.GENERIC -> null
    DayStudyGenerationError.OFFLINE -> ConnectionFailureCause.OFFLINE
    DayStudyGenerationError.SERVER -> ConnectionFailureCause.SERVER
    DayStudyGenerationError.UNCONFIRMED -> ConnectionFailureCause.UNCONFIRMED
    DayStudyGenerationError.SLOW_NETWORK -> ConnectionFailureCause.SLOW_NETWORK
    DayStudyGenerationError.CAPTIVE_PORTAL -> ConnectionFailureCause.CAPTIVE_PORTAL
    DayStudyGenerationError.WRONG_CLOCK -> ConnectionFailureCause.WRONG_CLOCK
}
