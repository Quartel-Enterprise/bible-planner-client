package com.quare.bibleplanner.notification

// Why: not a fun interface, since it inherits the functions every kind of download has.
@Suppress("ktlint:quare:fun-interface-required")
interface IosBibleDownloadLiveActivity : IosDownloadLiveActivity {
    fun showProgress(
        versionId: String,
        versionName: String,
        progress: Float,
    )
}
