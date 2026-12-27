package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.Serializable

// Why: each kind sets the fields it draws. The rows and the items are only the ones already in view.
@Serializable
internal data class StageElementState(
    val kind: StageElementKind,
    val kicker: String?,
    val text: String?,
    val reference: String?,
    val rows: List<StageRowState>,
    val highlightedColumns: List<Int>,
    val items: List<StageItemState>,
)
