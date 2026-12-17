package com.quare.bibleplanner.core.sync.domain.model

/*
 * Why: the first pull after a sign-in brings the account's data into a device that has none of it, which takes a
 * while and lands a dataset at a time; the UI tells the user while it lasts. Routine pulls (app start, reconnects)
 * never leave IDLE.
 */
enum class InitialSyncStatus {
    IDLE,
    BRINGING_DATA,
    COMPLETED,
    FAILED,
}
