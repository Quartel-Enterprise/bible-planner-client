package com.quare.bibleplanner.core.provider.supabase

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Count
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.result.PostgrestResult
import io.ktor.http.HttpHeaders
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

// Why: primaryKey is a comma-separated list, so a remote store shares one constant between this and onConflict.
suspend inline fun <reified T : Any> SupabaseClient.fetchAllUserRows(
    table: String,
    userId: String,
    primaryKey: String,
): List<T> = fetchUserRowPages(
    table = table,
    userId = userId,
    keyColumns = primaryKey.split(",") - USER_ID_COLUMN,
).flatMap { page -> page.decodeList<T>() }

/*
 * Why: the server cuts an answer at a limit of its own, without an error, so no size is asked for or assumed: the count
 * it sends along says whether rows are missing, and a table that fits one answer costs one request.
 *
 * Each page starts after the last key received, not at an offset: a row added or removed meanwhile would shift the
 * offsets, and a row nobody touched would be skipped.
 *
 * A page that fails throws, and so does an empty one while rows were still due (without the session, the server answers
 * with no rows instead of an error): a part of the table must not pass for all of it.
 */
@PublishedApi
internal suspend fun SupabaseClient.fetchUserRowPages(
    table: String,
    userId: String,
    keyColumns: List<String>,
): List<PostgrestResult> {
    require(keyColumns.isNotEmpty()) { "The rows of $table need a key column besides $USER_ID_COLUMN" }
    val pages = mutableListOf<PostgrestResult>()
    var lastKey: Map<String, String>? = null
    var rowsDue = 0L
    while (true) {
        val page = fetchPage(
            table = table,
            userId = userId,
            keyColumns = keyColumns,
            afterKey = lastKey,
        )
        pages += page
        val rowsLeft = page.countRowsLeft()
        if (rowsLeft == 0L && rowsDue == 0L) return pages
        val rows = Json.parseToJsonElement(page.data).jsonArray
        if (rows.isEmpty()) {
            check((rowsLeft ?: 0L) == 0L && rowsDue == 0L) {
                "The server stopped sending the rows of $table before the last one"
            }
            return pages
        }
        if (rowsLeft == 0L) return pages
        val pageLastKey = rows.last().jsonObject.let { row ->
            keyColumns.associateWith { column -> row.getValue(column).jsonPrimitive.content }
        }
        check(pageLastKey != lastKey) { "The server sent the same rows of $table twice" }
        lastKey = pageLastKey
        rowsDue = rowsLeft ?: (rowsDue - rows.size).coerceAtLeast(0L)
    }
}

@OptIn(SupabaseExperimental::class)
private suspend fun SupabaseClient.fetchPage(
    table: String,
    userId: String,
    keyColumns: List<String>,
    afterKey: Map<String, String>?,
): PostgrestResult = from(table).select {
    count(Count.EXACT)
    filter { eq(USER_ID_COLUMN, userId) }
    afterKey?.let { key -> params["or"] = listOf("(${getConditionsAfter(key.toList())})") }
    keyColumns.forEach { column ->
        order(
            column = column,
            order = Order.ASCENDING,
        )
    }
}

/*
 * Why: PostgREST can't compare whole keys, so (a, b) > (1, 2) is spelled out as a > 1 or (a = 1 and b > 2). Written here
 * because supabase-kt's or and and escape the quotes and backslashes of a value without always quoting it, and PostgREST
 * only undoes the escape of a quoted one.
 */
private fun getConditionsAfter(key: List<Pair<String, String>>): String {
    val (column, value) = key.first()
    val quotedValue = "\"${value.replace("\\", "\\\\").replace("\"", "\\\"")}\""
    val greaterCondition = "$column.gt.$quotedValue"
    val followingColumns = key.drop(1)
    return if (followingColumns.isEmpty()) {
        greaterCondition
    } else {
        "$greaterCondition,and($column.eq.$quotedValue,or(${getConditionsAfter(followingColumns)}))"
    }
}

/*
 * Why: null when the count is unknown, since a proxy on the way may take the Content-Range header out. The range is read
 * here because supabase-kt's rangeOrNull throws on the one of an empty answer ("*" instead of "0-999").
 */
private fun PostgrestResult.countRowsLeft(): Long? = countOrNull()?.let { matchingRows ->
    val lastRow = headers[HttpHeaders.ContentRange]
        ?.substringBefore('/')
        ?.substringAfter('-')
        ?.toLongOrNull()
    matchingRows - (lastRow?.plus(1) ?: 0)
}
