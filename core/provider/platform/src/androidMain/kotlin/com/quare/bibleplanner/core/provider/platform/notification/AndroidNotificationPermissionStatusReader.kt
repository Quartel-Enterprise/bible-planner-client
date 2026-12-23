package com.quare.bibleplanner.core.provider.platform.notification

import android.content.Context
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class AndroidNotificationPermissionStatusReader(
    private val context: Context,
    private val permissionDecision: AndroidNotificationPermissionDecision,
) : GetNotificationPermissionStatus {
    override suspend fun invoke(): NotificationPermissionStatus = withContext(Dispatchers.IO) {
        when {
            NotificationManagerCompat.from(context).areNotificationsEnabled() -> {
                // Why: once granted, turning notifications off is done in the settings, which the prompt can't undo.
                permissionDecision.keep()
                NotificationPermissionStatus.GRANTED
            }

            // Why: before Android 13 notifications start on and only the settings turn them off, with no prompt.
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU -> NotificationPermissionStatus.BLOCKED

            permissionDecision.isKept() -> NotificationPermissionStatus.BLOCKED

            else -> NotificationPermissionStatus.CAN_ASK
        }
    }
}
