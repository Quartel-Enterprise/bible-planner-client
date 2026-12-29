package com.quare.bibleplanner.core.sync.domain

fun interface FetchedSnapshot {
    /*
     * Why: runs inside one database transaction, so it only writes to the database. A request made here would hold
     * every other write, and what it saves anywhere else would stay when the transaction is undone.
     */
    suspend fun apply()
}
