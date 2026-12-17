package com.quare.bibleplanner.feature.syncstatus.presentation.viewmodel

/*
 * Why: the first sync's status is app-wide, so a ViewModel created again in the same sign-in (Android's activity
 * recreated, the SwiftUI or web root rebuilt) would replay FAILED; what was already told must outlive it.
 */
internal class SyncStatusMemory {
    var hasReportedFailure: Boolean = false
}
