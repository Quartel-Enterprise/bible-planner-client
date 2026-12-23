package com.quare.bibleplanner.core.installattribution.domain.usecase

import com.quare.bibleplanner.core.installattribution.domain.model.InstallCampaign

fun interface GetInstallCampaign {
    suspend operator fun invoke(): InstallCampaign?
}
