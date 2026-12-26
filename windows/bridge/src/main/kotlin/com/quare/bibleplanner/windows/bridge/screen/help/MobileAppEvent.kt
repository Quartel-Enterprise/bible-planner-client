package com.quare.bibleplanner.windows.bridge.screen.help

import com.quare.bibleplanner.core.provider.platform.domain.model.RatingStore
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface MobileAppEvent {
    @Serializable
    @SerialName("openStore")
    data class OpenStore(
        val store: RatingStore,
    ) : MobileAppEvent

    @Serializable
    @SerialName("cancel")
    data object Cancel : MobileAppEvent
}
