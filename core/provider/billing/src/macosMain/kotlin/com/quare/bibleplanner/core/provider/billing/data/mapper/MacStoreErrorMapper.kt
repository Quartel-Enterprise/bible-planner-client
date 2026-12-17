package com.quare.bibleplanner.core.provider.billing.data.mapper

import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreError
import com.quare.bibleplanner.core.provider.billing.data.storekit.MacStoreErrorCode
import com.quare.bibleplanner.core.provider.billing.domain.model.BillingException

internal class MacStoreErrorMapper {
    fun map(error: MacStoreError): BillingException = when (error.code) {
        MacStoreErrorCode.PURCHASE_CANCELLED -> BillingException.UserCancelled()
        MacStoreErrorCode.NETWORK -> BillingException.NetworkError()
        MacStoreErrorCode.PAYMENT_PENDING -> BillingException.PaymentPending()
        MacStoreErrorCode.OTHER -> BillingException.Unknown(error.message)
    }
}
