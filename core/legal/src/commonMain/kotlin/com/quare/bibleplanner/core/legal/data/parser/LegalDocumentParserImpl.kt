package com.quare.bibleplanner.core.legal.data.parser

import com.quare.bibleplanner.core.legal.domain.model.LegalBlock
import com.quare.bibleplanner.core.legal.domain.model.LegalDate
import com.quare.bibleplanner.core.legal.domain.model.LegalDocument
import com.quare.bibleplanner.core.legal.domain.model.LegalTableRow

internal class LegalDocumentParserImpl : LegalDocumentParser {
    private val frontMatterLine = Regex("([a-z_]+):(.*)")
    private val datePattern = Regex("""(\d{4})-(\d{2})-(\d{2})""")
    private val shortMonths = setOf(4, 6, 9, 11)

    override fun parse(markdown: String): LegalDocument? {
        // Why: an editor's byte order mark or a blank first line is no reason to lose the whole text.
        val lines = markdown
            .removePrefix(BYTE_ORDER_MARK)
            .replace("\r\n", "\n")
            .trim()
            .split("\n")
        if (lines.firstOrNull() != FRONT_MATTER_FENCE) return null
        val frontMatterEnd = lines.drop(1).indexOf(FRONT_MATTER_FENCE) + 1
        if (frontMatterEnd == 0) return null
        val frontMatter = lines
            .subList(1, frontMatterEnd)
            .mapNotNull { line -> frontMatterLine.matchEntire(line)?.destructured }
            // Why: YAML may quote a value ("title: \"Privacy: ours\""), which is still the same title and day.
            .associate { (key, value) -> key to value.trim().toUnquoted() }
        val title = frontMatter["title"]?.takeIf { it.isNotEmpty() } ?: return null
        val updated = frontMatter["updated"]?.let(::parseDate) ?: return null
        return LegalDocument(
            title = title,
            updated = updated,
            blocks = BlockReader(lines.drop(frontMatterEnd + 1)).read(),
        )
    }

    private fun String.toUnquoted(): String = removeSurrounding("\"").takeIf { it != this } ?: removeSurrounding("'")

    private fun parseDate(value: String): LegalDate? {
        val (year, month, day) = datePattern.matchEntire(value)?.destructured ?: return null
        return LegalDate(
            year = year.toInt(),
            month = month.toInt(),
            day = day.toInt(),
        ).takeIf(::isInCalendar)
    }

    private fun isInCalendar(date: LegalDate): Boolean {
        if (date.month !in 1..MONTHS) return false
        val days = getDaysIn(
            month = date.month,
            year = date.year,
        )
        return date.day in 1..days
    }

    // Why: a day its month doesn't have (February 31) is a typo each platform's calendar would read its own way.
    private fun getDaysIn(
        month: Int,
        year: Int,
    ): Int = when (month) {
        FEBRUARY -> if (isLeap(year)) LEAP_FEBRUARY_DAYS else FEBRUARY_DAYS
        in shortMonths -> SHORT_MONTH_DAYS
        else -> MAX_DAYS
    }

    private fun isLeap(year: Int): Boolean = year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)

    // Why: one pass over the text's lines, a blank one closing whatever block was open.
    private class BlockReader(
        private val lines: List<String>,
    ) {
        private val blockMarks = listOf(SECTION_MARK, HEADING_MARK, BULLET_MARK, TABLE_MARK, CALLOUT_MARK)
        private val sectionAnchor = Regex("""(.*?)\s*\{#([a-z0-9-]+)\}\s*""")
        private val tableRule = Regex(":?-{3,}:?")
        private var index = 0

        fun read(): List<LegalBlock> = buildList {
            while (index < lines.size) {
                val line = lines[index]
                when {
                    line.isBlank() -> index++
                    line.startsWith(SECTION_MARK) -> add(readSection(line))
                    line.startsWith(HEADING_MARK) -> add(readHeading(line))
                    line.startsWith(BULLET_MARK) -> add(readBullets())
                    line.startsWith(TABLE_MARK) -> add(readTable())
                    line.startsWith(CALLOUT_MARK) -> add(readCallout())
                    else -> add(readParagraph())
                }
            }
        }

        private fun readSection(line: String): LegalBlock.Section {
            index++
            val match = sectionAnchor.matchEntire(line.removePrefix(SECTION_MARK))
            return LegalBlock.Section(
                // Why: a section the site left without an anchor still shows; nothing links to it.
                anchor = match?.groupValues?.get(2).orEmpty(),
                title = LegalInlineParser.parse(match?.groupValues?.get(1) ?: line.removePrefix(SECTION_MARK)),
            )
        }

        private fun readHeading(line: String): LegalBlock.Heading {
            index++
            return LegalBlock.Heading(LegalInlineParser.parse(line.removePrefix(HEADING_MARK)))
        }

        private fun readParagraph(): LegalBlock.Paragraph {
            val text = takeLines(::isPlainText)
                .ifEmpty { listOf(lines[index++]) }
                .joinToString(separator = " ") { it.trim() }
            return LegalBlock.Paragraph(LegalInlineParser.parse(text))
        }

        // Why: an item may go on in the next line, and one nested in another reads as an item of the same list.
        private fun readBullets(): LegalBlock.Bullets {
            val items = mutableListOf<String>()
            takeLines { it.startsWith(BULLET_MARK) || isPlainText(it) }.map(String::trimStart).forEach { line ->
                if (line.startsWith(BULLET_MARK)) {
                    items += line.removePrefix(BULLET_MARK).trim()
                } else {
                    items[items.lastIndex] += " ${line.trimEnd()}"
                }
            }
            return LegalBlock.Bullets(items.map(LegalInlineParser::parse))
        }

        private fun isPlainText(line: String): Boolean = line.isNotBlank() && blockMarks.none(line::startsWith)

        private fun readTable(): LegalBlock {
            val rows = takeLines { it.startsWith(TABLE_MARK) }.map(::splitRow)
            val body = rows.drop(1).filterNot { cells -> cells.all { tableRule.matches(it) } }
            val header = rows.first()
            return LegalBlock.Table(
                header = header.map(LegalInlineParser::parse),
                rows = body.map { cells ->
                    // Why: every row with the header's cells, so the UIs never index past one.
                    LegalTableRow(
                        List(header.size) { cell -> LegalInlineParser.parse(cells.getOrNull(cell).orEmpty()) },
                    )
                },
            )
        }

        private fun splitRow(line: String): List<String> = line
            .trim()
            .removePrefix(TABLE_MARK)
            .removeSuffix(TABLE_MARK)
            .split(TABLE_MARK)
            .map { it.trim() }

        private fun readCallout(): LegalBlock.Callout {
            val quoted = takeLines { it.startsWith(CALLOUT_MARK) }
                .map { it.removePrefix(CALLOUT_MARK).removePrefix(" ") }
                .dropWhile { it.isBlank() }
            return LegalBlock.Callout(
                title = LegalInlineParser.parse(quoted.firstOrNull().orEmpty().toUnwrappedBold()),
                blocks = BlockReader(quoted.drop(1)).read(),
            )
        }

        // Why: a title drawn bold as a whole needs no bold of its own, but one with bold parts keeps them.
        private fun String.toUnwrappedBold(): String = removeSurrounding(BOLD_MARK).takeIf { BOLD_MARK !in it } ?: this

        private fun takeLines(matches: (String) -> Boolean): List<String> {
            val start = index
            while (index < lines.size && matches(lines[index])) index++
            return lines.subList(start, index)
        }
    }

    private companion object {
        const val BYTE_ORDER_MARK = "\uFEFF"
        const val FRONT_MATTER_FENCE = "---"
        const val SECTION_MARK = "## "
        const val HEADING_MARK = "### "
        const val BULLET_MARK = "- "
        const val TABLE_MARK = "|"
        const val CALLOUT_MARK = ">"
        const val BOLD_MARK = "**"
        const val MONTHS = 12
        const val MAX_DAYS = 31
        const val SHORT_MONTH_DAYS = 30
        const val FEBRUARY = 2
        const val FEBRUARY_DAYS = 28
        const val LEAP_FEBRUARY_DAYS = 29
    }
}
