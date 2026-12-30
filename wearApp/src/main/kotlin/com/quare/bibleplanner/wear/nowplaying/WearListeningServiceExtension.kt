package com.quare.bibleplanner.wear.nowplaying

import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.wear.ongoing.OngoingActivity
import androidx.wear.ongoing.Status
import com.quare.bibleplanner.core.chapterlistening.data.service.ListeningServiceExtension
import com.quare.bibleplanner.wear.R

// Why: the icon on the watch face and the row in the recents, both of which open the player.
internal class WearListeningServiceExtension(
    private val context: Context,
) : ListeningServiceExtension {
    override fun createSessionActivity(): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        createOpenPlayerIntent(context),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    override fun extendPlayingNotification(
        notificationId: Int,
        title: String,
        builder: NotificationCompat.Builder,
    ) {
        builder.setCategory(NotificationCompat.CATEGORY_TRANSPORT)
        OngoingActivity
            .Builder(context, notificationId, builder)
            // Why: explicit, since Media3 only gives the notification its icon and its intent after this.
            .setStaticIcon(R.drawable.ic_ongoing_listening)
            .setTouchIntent(createSessionActivity())
            .setStatus(Status.forPart(Status.TextPart(title)))
            .build()
            .apply(context)
    }
}
