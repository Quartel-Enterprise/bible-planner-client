package com.quare.bibleplanner.notification

import android.content.Context
import com.quare.bibleplanner.R
import com.quare.bibleplanner.withAppLanguage

internal class AndroidNotificationStringProvider(
    private val context: Context,
) : NotificationStringProvider {
    // Why: asked at each text, since the application's context has the phone's language and the app's may change.
    private val localizedContext: Context
        get() = context.withAppLanguage()

    override fun getPreparingTitle(versionName: String): String =
        localizedContext.getString(R.string.notification_preparing_title, versionName)

    override fun getPreparingProgress(percent: Int): String =
        localizedContext.getString(R.string.notification_preparing_progress, percent)

    override fun getPreparingStarting(): String = localizedContext.getString(R.string.notification_preparing_starting)

    override fun getCompleteTitle(versionName: String): String =
        localizedContext.getString(R.string.notification_complete_title, versionName)

    override fun getCompleteMessage(): String = localizedContext.getString(R.string.notification_complete_message)

    override fun getErrorTitle(versionName: String): String =
        localizedContext.getString(R.string.notification_error_title, versionName)

    override fun getErrorMessage(): String = localizedContext.getString(R.string.notification_error_message)

    override fun getPausedTitle(versionName: String): String =
        localizedContext.getString(R.string.notification_paused_title, versionName)

    override fun getPausedMessage(percent: Int): String =
        localizedContext.getString(R.string.notification_paused_message, percent)

    override fun getBibleDownloadChannelName(): String =
        localizedContext.getString(R.string.notification_bible_download_channel)

    override fun getEpisodeDownloadTitle(): String =
        localizedContext.getString(R.string.notification_episode_download_title)

    override fun getEpisodeDownloadChannelName(): String =
        localizedContext.getString(R.string.notification_episode_download_channel)
}
