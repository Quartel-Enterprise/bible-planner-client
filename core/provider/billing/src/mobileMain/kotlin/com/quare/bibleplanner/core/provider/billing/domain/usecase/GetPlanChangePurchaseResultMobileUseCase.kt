package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackage
import com.quare.bibleplanner.core.provider.billing.mapper.ProPlanTypeMapper
import com.quare.bibleplanner.core.provider.billing.mapper.toBillingException
import com.quare.bibleplanner.core.provider.billing.mapper.toProEntitlement
import com.revenuecat.purchases.kmp.Purchases
import com.revenuecat.purchases.kmp.models.GoogleReplacementMode
import com.revenuecat.purchases.kmp.models.Package
import com.revenuecat.purchases.kmp.result.awaitPurchaseResult

/*
 * Why: on Google Play the new plan replaces the old one at once and is first charged on the old one's renewal date
 * (WITHOUT_PRORATION), so nothing is charged on the day and the app sees the change right away. The App Store ignores
 * the old product and moves the subscription within its group by itself.
 */
internal class GetPlanChangePurchaseResultMobileUseCase(
    private val purchases: Purchases,
    private val proPlanTypeMapper: ProPlanTypeMapper,
) : GetPlanChangePurchaseResultUseCase {
    override suspend fun invoke(
        storePackage: StorePackage,
        oldProductIdentifier: String,
    ): Result<ProPlanType?> {
        val safePackage = storePackage.originalObject as? Package
            ?: return Result.failure(IllegalArgumentException("Invalid package object"))
        return purchases
            .awaitPurchaseResult(
                packageToPurchase = safePackage,
                // Why: Google Play matches the old subscription by its ID, reported here with its base plan.
                oldProductId = oldProductIdentifier.substringBefore(PLAY_BASE_PLAN_SEPARATOR),
                replacementMode = GoogleReplacementMode.WITHOUT_PRORATION,
            ).fold(
                onSuccess = { purchase ->
                    Result.success(
                        purchase.customerInfo
                            .toProEntitlement()
                            ?.productIdentifier
                            ?.let(proPlanTypeMapper::map),
                    )
                },
                onFailure = { error -> Result.failure(error.toBillingException()) },
            )
    }

    private companion object {
        const val PLAY_BASE_PLAN_SEPARATOR = ':'
    }
}
