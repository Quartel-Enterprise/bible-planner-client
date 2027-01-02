package com.quare.bibleplanner.notification

// Why: not a fun interface, since it inherits the functions every kind of download has.
@Suppress("ktlint:quare:fun-interface-required")
interface IosEpisodeDownloadLiveActivity : IosDownloadLiveActivity {
    fun showProgress(
        episode: IosEpisodeDownloadModel,
        progress: Float,
    )
}
