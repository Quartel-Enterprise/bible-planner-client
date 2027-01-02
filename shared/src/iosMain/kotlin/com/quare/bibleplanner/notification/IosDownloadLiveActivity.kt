package com.quare.bibleplanner.notification

// Why: what every kind of download asks of its Live Activity; onShown runs once the change reached it.
interface IosDownloadLiveActivity {
    fun showPaused(
        downloadId: String,
        onShown: () -> Unit,
    )

    // Why: isKept leaves the result on the Lock Screen for a while, for a download nothing else tells the end of.
    fun showResult(
        downloadId: String,
        isSuccess: Boolean,
        isKept: Boolean,
        onShown: () -> Unit,
    )

    fun dismiss(
        downloadId: String,
        onShown: () -> Unit,
    )

    fun keepOnly(downloadIds: List<String>)
}
