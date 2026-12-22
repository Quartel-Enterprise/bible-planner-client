package com.quare.bibleplanner.core.model.route

import kotlinx.serialization.Serializable

// Why: only a computer opens it (Platform.isMobileAppOffered); Android's entry for it leaves at once.
@Serializable
object MobileAppNavRoute : NavRoute
