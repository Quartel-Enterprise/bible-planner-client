package com.quare.bibleplanner.windows.bridge.screen.account

import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import kotlinx.serialization.Serializable

// Why: keyword is what has to be typed, null until it loads, and store where a Pro subscription is cancelled.
@Serializable
internal data class DeleteAccountState(
    val status: DeleteAccountStatus,
    val keyword: String?,
    val isConfirmEnabled: Boolean,
    val isPro: Boolean,
    val store: PurchaseStore?,
)
