package com.quare.bibleplanner.core.model.route

import kotlinx.serialization.Serializable

// Why: only a computer opens it (Platform.offersMobileApp), so the phones' native roots draw no entry for it.
@Serializable
object MobileAppNavRoute : NavRoute
