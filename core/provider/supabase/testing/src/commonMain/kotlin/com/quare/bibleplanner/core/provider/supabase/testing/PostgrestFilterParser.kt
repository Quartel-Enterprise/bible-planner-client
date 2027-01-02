package com.quare.bibleplanner.core.provider.supabase.testing

/*
 * Reads the filters the app sends: column=eq.value, column=gt.value and the and/or groups, nested at will. As in
 * PostgREST, only a value inside a group may be quoted, and only as a whole: any other quote or backslash is part of the
 * text.
 */
internal object PostgrestFilterParser {
    fun parse(
        name: String,
        value: String,
    ): PostgrestFilter = if (name in groups) {
        parseGroup(
            name = name,
            content = value.removeSurrounding("(", ")"),
        )
    } else {
        parseComparison(
            column = name,
            operator = value.substringBefore("."),
            value = value.substringAfter("."),
        )
    }

    private fun parseGroup(
        name: String,
        content: String,
    ): PostgrestFilter {
        val members = splitMembers(content).map(::parseMember)
        return if (name == "or") {
            PostgrestFilter { row -> members.any { it.matches(row) } }
        } else {
            PostgrestFilter { row -> members.all { it.matches(row) } }
        }
    }

    private fun parseMember(member: String): PostgrestFilter {
        val group = groups.firstOrNull { member.startsWith("$it(") }
        return if (group == null) {
            val comparison = member.substringAfter(".")
            parseComparison(
                column = member.substringBefore("."),
                operator = comparison.substringBefore("."),
                value = unquote(comparison.substringAfter(".")),
            )
        } else {
            parse(
                name = group,
                value = member.removePrefix(group),
            )
        }
    }

    private fun parseComparison(
        column: String,
        operator: String,
        value: String,
    ): PostgrestFilter {
        val isMatch: (Int) -> Boolean = when (operator) {
            "eq" -> { order -> order == 0 }
            "gt" -> { order -> order > 0 }
            else -> error("The fake server doesn't know the operator $operator")
        }
        return PostgrestFilter { row ->
            isMatch(
                compareColumn(
                    row = row,
                    column = column,
                    value = value,
                ),
            )
        }
    }

    // Splits at the commas outside any parentheses and quotes.
    private fun splitMembers(content: String): List<String> {
        val members = mutableListOf(StringBuilder())
        var depth = 0
        var isQuoted = false
        var isEscaped = false
        content.forEach { char ->
            when {
                isEscaped -> isEscaped = false
                isQuoted && char == '\\' -> isEscaped = true
                isQuoted && char == '"' -> isQuoted = false
                char == '"' && members.last().endsWith('.') -> isQuoted = true
                !isQuoted && char == '(' -> depth++
                !isQuoted && char == ')' -> depth--
            }
            if (char == ',' && depth == 0 && !isQuoted) members += StringBuilder() else members.last().append(char)
        }
        return members.map(StringBuilder::toString)
    }

    private fun unquote(value: String): String = if (value.length > 1 && value.startsWith('"') && value.endsWith('"')) {
        value.substring(1, value.lastIndex).replace(Regex("""\\(.)"""), "$1")
    } else {
        value
    }

    private val groups = listOf("or", "and")
}
