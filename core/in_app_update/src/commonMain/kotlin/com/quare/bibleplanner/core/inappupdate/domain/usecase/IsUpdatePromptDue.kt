package com.quare.bibleplanner.core.inappupdate.domain.usecase

import com.quare.bibleplanner.core.inappupdate.domain.model.UpdateAvailability

fun interface IsUpdatePromptDue {
    suspend operator fun invoke(availability: UpdateAvailability.Available): Boolean
}
