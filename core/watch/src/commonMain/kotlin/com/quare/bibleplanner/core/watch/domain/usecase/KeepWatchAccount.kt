package com.quare.bibleplanner.core.watch.domain.usecase

/*
 * Why: the session may end with no screen open (signed out on the phone or in Connected devices, the account deleted),
 * so this runs for as long as the process does, and compares with what was saved to catch an end it didn't see.
 */
fun interface KeepWatchAccount {
    suspend operator fun invoke()
}
