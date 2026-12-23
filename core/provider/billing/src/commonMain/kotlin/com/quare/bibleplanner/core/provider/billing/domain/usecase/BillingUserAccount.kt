package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.installattribution.domain.model.InstallCampaign

interface BillingUserAccount {
    suspend fun logIn(userId: String)

    suspend fun logOut()

    fun setFirebaseAppInstanceId(firebaseAppInstanceId: String?)

    fun setInstallCampaign(campaign: InstallCampaign)
}
