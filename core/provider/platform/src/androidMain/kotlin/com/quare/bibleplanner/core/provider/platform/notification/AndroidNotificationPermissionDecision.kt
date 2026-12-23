package com.quare.bibleplanner.core.provider.platform.notification

import android.content.Context
import java.io.File

/*
 * Why: Android answers a permission it never asked for and one refused for good the same way, so what tells them
 * apart is kept here. Out of the backups, since a new phone can ask again.
 */
internal class AndroidNotificationPermissionDecision(
    private val context: Context,
) {
    private val file: File
        get() = File(context.noBackupFilesDir, "notification_permission_decided")

    fun isKept(): Boolean = file.exists()

    fun keep() {
        file.createNewFile()
    }
}
