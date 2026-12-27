package com.quare.bibleplanner.core.provider.supabase

import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.decodeRecord
import io.github.jan.supabase.realtime.postgresChangeFlow
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.withContext
import kotlin.uuid.Uuid

private const val SCHEMA = "public"
const val USER_ID_COLUMN = "user_id"

/*
 * Why: removeChannel suspends, so a cancelled collector only reaches it under NonCancellable; otherwise the channel
 * leaks. Deletes come on their own unfiltered flow: Realtime strips an RLS table's deleted record to its primary key
 * (Postgres cannot check a policy on a gone row), so the user id filter would match none of them. A null [deleted]
 * subscribes to no deletes.
 *
 * Each collection has a topic of its own because supabase-kt hands out the existing channel for a topic it knows, and a
 * joined channel takes no more postgresChangeFlow. Subscribing waits for the connection, so it is inside the try: a
 * collector cancelled meanwhile would leave its channel behind, to be joined by the next reconnection.
 */
fun <T : Any> Realtime.observeUserRows(
    table: String,
    userId: String,
    userIdColumn: String,
    upserted: (PostgresAction) -> T?,
    deleted: ((PostgresAction.Delete) -> T?)?,
): Flow<T> = flow {
    val channel = channel("${table}_${userId}_${Uuid.random()}")
    val writes = channel
        .postgresChangeFlow<PostgresAction>(schema = SCHEMA) {
            this.table = table
            filter(
                column = userIdColumn,
                operator = FilterOperator.EQ,
                value = userId,
            )
        }.filter { action -> action !is PostgresAction.Delete }
        .mapNotNull { action -> upserted(action) }
    val deletions = deleted?.let { toChange ->
        channel
            .postgresChangeFlow<PostgresAction.Delete>(schema = SCHEMA) {
                this.table = table
            }.mapNotNull { action -> toChange(action) }
    }
    try {
        channel.subscribe()
        listOfNotNull(writes, deletions).merge().collect { change -> emit(change) }
    } finally {
        withContext(NonCancellable) {
            removeChannel(channel)
        }
    }
}

inline fun <reified T : Any> Realtime.observeUserUpserts(
    table: String,
    userId: String,
): Flow<T> = observeUserRows(
    table = table,
    userId = userId,
    userIdColumn = USER_ID_COLUMN,
    upserted = { action -> action.decodeUpsert<T>() },
    deleted = null,
)

inline fun <reified T : Any> PostgresAction.decodeUpsert(): T? = when (this) {
    is PostgresAction.Insert -> decodeRecord<T>()
    is PostgresAction.Update -> decodeRecord<T>()
    else -> null
}
