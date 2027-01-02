package com.quare.bibleplanner.windows.bridge.screen.connection

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface ConnectionAction {
    @Serializable
    @SerialName("fixed")
    data class Fixed(
        val watch: Int,
    ) : ConnectionAction
}
