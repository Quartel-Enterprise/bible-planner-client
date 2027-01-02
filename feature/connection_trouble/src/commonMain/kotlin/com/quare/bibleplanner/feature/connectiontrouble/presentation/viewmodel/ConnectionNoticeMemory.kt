package com.quare.bibleplanner.feature.connectiontrouble.presentation.viewmodel

/*
 * Why: a ViewModel created again during the same outage or after the same lost session (Android's activity recreated, the SwiftUI or web root rebuilt)
 * would tell it again, so what was told outlives it.
 */
internal class ConnectionNoticeMemory {
    var hasTrackedTrouble: Boolean = false
    var hasToldTrouble: Boolean = false
    var hasToldSessionLoss: Boolean = false
}
