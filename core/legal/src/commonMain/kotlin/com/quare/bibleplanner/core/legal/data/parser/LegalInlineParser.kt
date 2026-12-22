package com.quare.bibleplanner.core.legal.data.parser

import com.quare.bibleplanner.core.legal.domain.model.LegalLink
import com.quare.bibleplanner.core.legal.domain.model.LegalSpan
import com.quare.bibleplanner.core.legal.domain.model.LegalText
import com.quare.bibleplanner.core.model.legal.LegalPage

/*
 * Why: a line's **bold** and [links](address). A link whose address the app can't open (anything but https, mailto and the
 * legal texts' pages and sections) keeps its words without the link.
 */
internal object LegalInlineParser {
    // Why: every bracket escaped, since the web's regular expressions refuse a lone one the others accept.
    private val token = Regex("""\*\*(.+?)\*\*|\[([^\]]+)\]\(([^)\s]+)\)""")
    private val pageAddress = Regex("""/([a-z]+)(?:#([a-z0-9-]+))?""")
    private val sectionAddress = Regex("""#([a-z0-9-]+)""")
    private val site = Regex("""^https://(www\.)?bibleplanner\.app""")
    private const val BOLD_GROUP = 1
    private const val LINK_TEXT_GROUP = 2
    private const val LINK_ADDRESS_GROUP = 3

    fun parse(text: String): LegalText = LegalText(
        parseSpans(
            text = text,
            isBold = false,
            link = null,
        ),
    )

    private fun parseSpans(
        text: String,
        isBold: Boolean,
        link: LegalLink?,
    ): List<LegalSpan> = buildList {
        var rest = 0
        token.findAll(text).forEach { match ->
            addPlain(
                text = text.substring(rest, match.range.first),
                isBold = isBold,
                link = link,
            )
            val groups = match.groupValues
            if (groups[BOLD_GROUP].isNotEmpty()) {
                addAll(
                    parseSpans(
                        text = groups[BOLD_GROUP],
                        isBold = true,
                        link = link,
                    ),
                )
            } else {
                addAll(
                    parseSpans(
                        text = groups[LINK_TEXT_GROUP],
                        isBold = isBold,
                        link = link ?: toLink(groups[LINK_ADDRESS_GROUP]),
                    ),
                )
            }
            rest = match.range.last + 1
        }
        addPlain(
            text = text.substring(rest),
            isBold = isBold,
            link = link,
        )
    }

    private fun MutableList<LegalSpan>.addPlain(
        text: String,
        isBold: Boolean,
        link: LegalLink?,
    ) {
        if (text.isNotEmpty()) {
            add(
                LegalSpan(
                    text = text,
                    isBold = isBold,
                    link = link,
                ),
            )
        }
    }

    // Why: a legal page written by its full address is still a text the app draws.
    private fun toLink(address: String): LegalLink? = toSectionLink(address)
        ?: toPageLink(address.replaceFirst(site, ""))
        ?: address.takeIf { it.startsWith("https://") || it.startsWith("mailto:") }?.let(LegalLink::External)

    private fun toSectionLink(address: String): LegalLink.Section? =
        sectionAddress.matchEntire(address)?.let { match -> LegalLink.Section(match.groupValues[1]) }

    private fun toPageLink(address: String): LegalLink.Page? {
        val (slug, anchor) = pageAddress.matchEntire(address)?.destructured ?: return null
        val page = LegalPage.entries.firstOrNull { it.slug == slug } ?: return null
        return LegalLink.Page(
            page = page,
            anchor = anchor.takeIf { it.isNotEmpty() },
        )
    }
}
