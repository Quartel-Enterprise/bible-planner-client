package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.installattribution.domain.model.InstallCampaign
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreBilling

internal class BillingUserAccountMac(
    private val macStoreBilling: MacStoreBilling,
) : BillingUserAccount {
    override suspend fun logIn(userId: String) {
        macStoreBilling.logIn(userId)
    }

    override suspend fun logOut() {
        macStoreBilling.logOut()
    }

    override fun setFirebaseAppInstanceId(firebaseAppInstanceId: String?) {
        macStoreBilling.setFirebaseAppInstanceId(firebaseAppInstanceId)
    }

    // Why: the App Store never tells the app which campaign an install came from.
    override fun setInstallCampaign(campaign: InstallCampaign) {}
}
