package com.quare.bibleplanner.windows.bridge.screen.legal

import kotlinx.serialization.Serializable

@Serializable
internal enum class LegalBlockKind {
    Section,
    Heading,
    Paragraph,
    Bullets,
    Callout,
    Table,
}
