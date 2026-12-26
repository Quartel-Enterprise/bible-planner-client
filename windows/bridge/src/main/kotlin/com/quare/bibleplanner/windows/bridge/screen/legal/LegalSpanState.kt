package com.quare.bibleplanner.windows.bridge.screen.legal

import kotlinx.serialization.Serializable

@Serializable
internal data class LegalSpanState(
    val text: String,
    val isBold: Boolean,
    val link: LegalLinkState?,
)
