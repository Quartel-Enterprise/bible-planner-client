package com.quare.bibleplanner.windows.bridge.screen.legal

import com.quare.bibleplanner.core.legal.domain.model.LegalBlock
import com.quare.bibleplanner.core.legal.domain.model.LegalLink
import com.quare.bibleplanner.core.legal.domain.model.LegalText
import com.quare.bibleplanner.feature.legal.presentation.model.LegalDocumentUiAction
import com.quare.bibleplanner.feature.legal.presentation.model.LegalDocumentUiEvent
import com.quare.bibleplanner.feature.legal.presentation.model.LegalDocumentUiState
import kotlinx.datetime.LocalDate

internal class LegalMapper {
    fun mapState(state: LegalDocumentUiState): LegalState = LegalState(
        page = state.page,
        title = state.document?.title,
        updated = state.document?.updated?.let { date ->
            LocalDate(
                year = date.year,
                month = date.month,
                day = date.day,
            )
        },
        blocks = state.document
            ?.blocks
            .orEmpty()
            .map(::mapBlock),
        focus = state.focusedBlockIndex,
        hasFailed = state.showsLoadFailed,
    )

    // Why: null for a link with nothing to open, which the bridge never sends.
    fun mapEventOrNull(event: LegalEvent): LegalDocumentUiEvent? = when (event) {
        is LegalEvent.OpenLink -> event.link.toLinkOrNull()?.let(LegalDocumentUiEvent::OnLinkClicked)
        LegalEvent.Retry -> LegalDocumentUiEvent.OnRetryClicked
        LegalEvent.Back -> LegalDocumentUiEvent.OnBackClicked
    }

    fun mapAction(action: LegalDocumentUiAction): LegalAction = when (action) {
        is LegalDocumentUiAction.OpenUrl -> LegalAction.OpenLink(action.url)
        is LegalDocumentUiAction.ScrollToSection -> LegalAction.ScrollTo(action.blockIndex)
    }

    private fun mapBlock(block: LegalBlock): LegalBlockState = when (block) {
        is LegalBlock.Section -> createBlock(
            kind = LegalBlockKind.Section,
            text = block.title.toSpans(),
        )

        is LegalBlock.Heading -> createBlock(
            kind = LegalBlockKind.Heading,
            text = block.text.toSpans(),
        )

        is LegalBlock.Paragraph -> createBlock(
            kind = LegalBlockKind.Paragraph,
            text = block.text.toSpans(),
        )

        is LegalBlock.Bullets -> createBlock(
            kind = LegalBlockKind.Bullets,
            lines = block.items.toLines(),
        )

        is LegalBlock.Callout -> createBlock(
            kind = LegalBlockKind.Callout,
            text = block.title.toSpans(),
            blocks = block.blocks.map(::mapBlock),
        )

        is LegalBlock.Table -> createBlock(
            kind = LegalBlockKind.Table,
            rows = listOf(block.header.toLines()) + block.rows.map { row -> row.cells.toLines() },
        )
    }

    private fun createBlock(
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

    private fun List<LegalText>.toLines(): List<List<LegalSpanState>> = map { text -> text.toSpans() }

    private fun LegalText.toSpans(): List<LegalSpanState> = spans.map { span ->
        LegalSpanState(
            text = span.text,
            isBold = span.isBold,
            link = span.link?.toState(),
        )
    }

    private fun LegalLink.toState(): LegalLinkState = when (this) {
        is LegalLink.External -> LegalLinkState(
            url = url,
            page = null,
            anchor = null,
        )

        is LegalLink.Section -> LegalLinkState(
            url = null,
            page = null,
            anchor = anchor,
        )

        is LegalLink.Page -> LegalLinkState(
            url = null,
            page = page,
            anchor = anchor,
        )
    }

    private fun LegalLinkState.toLinkOrNull(): LegalLink? = when {
        url != null -> LegalLink.External(url)

        page != null -> LegalLink.Page(
            page = page,
            anchor = anchor,
        )

        else -> anchor?.let(LegalLink::Section)
    }
}
