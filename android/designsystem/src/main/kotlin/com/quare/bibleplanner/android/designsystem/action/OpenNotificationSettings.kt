package com.quare.bibleplanner.android.designsystem.action

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

fun Context.openNotificationSettings() {
    val notificationSettings = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
    }
    val appDetails = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null),
    )
    // Why: some OEM builds and work profiles have no app notification settings screen, or neither screen.
    startFirstAvailableActivity(notificationSettings, appDetails)
}
