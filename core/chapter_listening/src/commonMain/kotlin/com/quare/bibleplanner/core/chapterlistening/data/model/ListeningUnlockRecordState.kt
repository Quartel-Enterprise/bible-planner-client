package com.quare.bibleplanner.core.chapterlistening.data.model

internal enum class ListeningUnlockRecordState(
    val key: String,
) {
    // Why: only this device knows of it so far, and nothing played yet.
    UNLOCKED("device"),

    // Why: it played here, so it stays spent even while the account wasn't told about it.
    PLAYED("played"),

    // Why: no audio came, so it no longer counts, but a retry that gets the audio spends it again.
    GIVEN_BACK("given_back"),

    KNOWN_BY_ACCOUNT("account"),
}
