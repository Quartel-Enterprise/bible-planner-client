package com.quare.bibleplanner.core.installattribution.domain.usecase.impl

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.installattribution.data.mapper.InstallReferrerParser
import com.quare.bibleplanner.core.installattribution.domain.model.InstallCampaign
import com.quare.bibleplanner.core.installattribution.domain.repository.InstallAttributionRepository
import com.quare.bibleplanner.core.installattribution.domain.usecase.GetInstallCampaign
import com.quare.bibleplanner.core.installattribution.domain.usecase.ReadInstallReferrer
import com.quare.bibleplanner.core.utils.suspendRunCatching

internal class GetInstallCampaignUseCase(
    private val repository: InstallAttributionRepository,
    private val readInstallReferrer: ReadInstallReferrer,
    private val referrerParser: InstallReferrerParser,
) : GetInstallCampaign {
    override suspend fun invoke(): InstallCampaign? = suspendRunCatching {
        getStoreCampaign() ?: referrerParser.parseCampaign(repository.getInstallReferrer())
    }.onFailure { throwable ->
        Logger.w(
            tag = TAG,
            throwable = throwable,
            messageString = "Failed to get the install campaign",
        )
    }.getOrNull()

    /*
     * Why: Google Play forgets the referrer after 90 days, and someone may only sign in or subscribe later than that. It
     * is still asked first, since a reinstall gets back the kept referrer from the Android backup.
     */
    private suspend fun getStoreCampaign(): InstallCampaign? {
        val referrer = readInstallReferrer() ?: return null
        return referrerParser.parseCampaign(referrer)?.also { repository.saveInstallReferrer(referrer) }
    }

    private companion object {
        const val TAG = "GetInstallCampaign"
    }
}
