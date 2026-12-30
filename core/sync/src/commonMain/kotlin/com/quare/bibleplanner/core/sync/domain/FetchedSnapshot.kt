package com.quare.bibleplanner.core.sync.domain

fun interface FetchedSnapshot {
    /*
     * Why: what is written inside one `runInTransaction` reaches the screens that observe the database as one change,
     * where a row at a time made them read it all again for every row. A request made inside it would hold every other
     * write, and what it saves anywhere else would stay when the transaction is undone.
     */
    suspend fun apply(runInTransaction: suspend (block: suspend () -> Unit) -> Unit)
}
