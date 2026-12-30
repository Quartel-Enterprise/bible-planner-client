package com.quare.bibleplanner.core.inappupdate.domain.model

sealed interface UpdateAvailability {
    sealed interface Pending : UpdateAvailability

    // Why: Google Play tells a version by its code and never by its name, so only [versionId] exists on every store.
    data class Available(
        val versionId: String,
        val versionName: String?,
    ) : Pending {
        constructor(versionName: String) : this(
            versionId = versionName,
            versionName = versionName,
        )
    }

    data object Downloaded : Pending

    data object NotAvailable : UpdateAvailability

    data object CheckFailed : UpdateAvailability
}
