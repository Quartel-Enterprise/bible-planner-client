package com.quare.bibleplanner.core.watch.fake

// What was stored when a sync was scheduled, since a sync before the change would not carry it.
internal data class ScheduledSync(
    val versionId: String,
    val isSyncEnabled: Boolean,
)
