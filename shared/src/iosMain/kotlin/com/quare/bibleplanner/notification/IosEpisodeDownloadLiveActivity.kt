package com.quare.bibleplanner.notification

// Why: not a fun interface, since it inherits the functions every kind of download has.
@Suppress("ktlint:quare:fun-interface-required")
interface IosEpisodeDownloadLiveActivity : IosDownloadLiveActivity {
    fun showStarted(episode: IosEpisodeDownloadModel)

    // Why: changes nothing for a download stopped since it started, whose last progress may still arrive.
    fun showProgress(
        episode: IosEpisodeDownloadModel,
        progress: Float,
    )

    fun dismissAll()
}
