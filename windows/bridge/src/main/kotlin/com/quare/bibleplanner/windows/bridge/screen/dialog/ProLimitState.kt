package com.quare.bibleplanner.windows.bridge.screen.dialog

import com.quare.bibleplanner.core.model.route.PaywallTeaserReason
import kotlinx.serialization.Serializable

@Serializable
internal data class ProLimitState(
    val reason: PaywallTeaserReason,
)
