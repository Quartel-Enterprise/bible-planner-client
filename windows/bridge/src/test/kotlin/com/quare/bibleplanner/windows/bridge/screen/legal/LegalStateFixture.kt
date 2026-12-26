package com.quare.bibleplanner.windows.bridge.screen.legal

internal fun createSpan(
    text: String,
    isBold: Boolean = false,
    link: LegalLinkState? = null,
): LegalSpanState = LegalSpanState(
    text = text,
    isBold = isBold,
    link = link,
)

internal fun createBlock(
    kind: LegalBlockKind,
    text: List<LegalSpanState> = emptyList(),
    lines: List<List<LegalSpanState>> = emptyList(),
    blocks: List<LegalBlockState> = emptyList(),
    rows: List<List<List<LegalSpanState>>> = emptyList(),
): LegalBlockState = LegalBlockState(
    kind = kind,
    text = text,
    lines = lines,
    blocks = blocks,
    rows = rows,
)
