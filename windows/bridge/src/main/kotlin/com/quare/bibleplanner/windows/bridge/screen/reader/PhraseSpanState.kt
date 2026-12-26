package com.quare.bibleplanner.windows.bridge.screen.reader

import kotlinx.serialization.Serializable

// Why: what the selected phrase takes of a verse, as offsets into its text, the end left out.
@Serializable
internal data class PhraseSpanState(
    val start: Int,
    val end: Int,
)
