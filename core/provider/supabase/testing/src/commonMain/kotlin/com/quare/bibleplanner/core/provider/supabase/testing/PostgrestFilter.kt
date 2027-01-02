package com.quare.bibleplanner.core.provider.supabase.testing

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive

internal fun interface PostgrestFilter {
    fun matches(row: JsonObject): Boolean
}

internal fun JsonObject.getText(column: String): String = getValue(column).jsonPrimitive.content

// Why: numbers compare as numbers, as in an integer column: as text, chapter 10 would come before chapter 2.
internal fun compareColumn(
    row: JsonObject,
    column: String,
    value: String,
): Int {
    val cell = row.getValue(column).jsonPrimitive
    return if (cell.isString) cell.content.compareTo(value) else cell.content.toLong().compareTo(value.toLong())
}
