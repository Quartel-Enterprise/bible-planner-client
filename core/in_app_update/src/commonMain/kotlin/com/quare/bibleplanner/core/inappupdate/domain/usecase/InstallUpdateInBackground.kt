package com.quare.bibleplanner.core.inappupdate.domain.usecase

// Why: it returns at once and keeps watching for as long as the process lives, so asking again changes nothing.
fun interface InstallUpdateInBackground {
    operator fun invoke()
}
