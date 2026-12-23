package com.quare.bibleplanner.core.sync.domain.model

// Why: a background job retries a FAILED sync, but has nothing to retry while nobody is signed in.
enum class SyncOnceResult {
    COMPLETED,
    FAILED,
    NOT_SIGNED_IN,
}
