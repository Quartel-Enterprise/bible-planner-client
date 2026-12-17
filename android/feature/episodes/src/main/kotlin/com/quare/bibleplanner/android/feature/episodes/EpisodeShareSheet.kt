package com.quare.bibleplanner.android.feature.episodes

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent

/*
 * Why: the system share sheet with the episode's link, its title as the sheet's preview and the subject an email app
 * fills in. The plain link, without the position, as the canvas draws it for phones.
 */
internal fun Context.openEpisodeShareSheet(
    link: String,
    title: String,
): Boolean {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, link)
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TITLE, title)
    }
    return try {
        // Why: no user leave hint, which would put a playing episode into Picture-in-Picture behind the chooser.
        startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NO_USER_ACTION))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
