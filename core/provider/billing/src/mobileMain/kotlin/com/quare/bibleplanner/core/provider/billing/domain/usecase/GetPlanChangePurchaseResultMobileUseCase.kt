package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackage
import com.quare.bibleplanner.core.provider.billing.domain.model.store.StorePackageType
import com.quare.bibleplanner.core.provider.billing.mapper.ProPlanTypeMapper
import com.quare.bibleplanner.core.provider.billing.mapper.toBillingException
import com.quare.bibleplanner.core.provider.billing.mapper.toProEntitlement
import com.revenuecat.purchases.kmp.Purchases
import com.revenuecat.purchases.kmp.models.GoogleReplacementMode
import com.revenuecat.purchases.kmp.models.Package
import com.revenuecat.purchases.kmp.result.awaitPurchaseResult

/*
 * Why: on Google Play both plans are base plans of one subscription, which only accepts CHARGE_FULL_PRICE and
 * WITHOUT_PRORATION. Moving to the annual plan charges its full price today and adds the unused monthly days to the
 * year (CHARGE_FULL_PRICE, Play's way of paying the difference now); moving to the monthly plan charges nothing today
 * and bills it from the old renewal date (WITHOUT_PRORATION). Either way the app sees the change right away. The App
 * Store ignores both arguments and moves the subscription within its group by itself.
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
                replacementMode = if (storePackage.type == StorePackageType.ANNUAL) {
                    GoogleReplacementMode.CHARGE_FULL_PRICE
                } else {
                    GoogleReplacementMode.WITHOUT_PRORATION
                },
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
