package com.quare.bibleplanner.windows.bridge.screen.legal

import kotlinx.serialization.Serializable

/*
 * Why: one shape for every kind, so the app reads them without telling them apart first. text is a title's or a
 * paragraph's, lines the bullets, blocks what a callout holds, and rows a table's, its header the first one.
 */
@Serializable
internal data class LegalBlockState(
    val kind: LegalBlockKind,
    val text: List<LegalSpanState>,
    val lines: List<List<LegalSpanState>>,
    val blocks: List<LegalBlockState>,
    val rows: List<List<List<LegalSpanState>>>,
)
