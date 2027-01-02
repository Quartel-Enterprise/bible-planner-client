package com.quare.bibleplanner.android.designsystem.connection

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.quare.bibleplanner.android.designsystem.action.startFirstAvailableActivity
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause

// Why: the network answers this plain address with its own sign-in page; a secure one it could only break.
private const val CAPTIVE_PORTAL_URL = "http://connectivitycheck.gstatic.com/generate_204"

fun Context.openConnectionFix(cause: ConnectionFailureCause) {
    val fix = when (cause) {
        ConnectionFailureCause.OFFLINE -> Intent(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Settings.Panel.ACTION_INTERNET_CONNECTIVITY
            } else {
                Settings.ACTION_WIFI_SETTINGS
            },
        )

        ConnectionFailureCause.CAPTIVE_PORTAL -> Intent(Intent.ACTION_VIEW, Uri.parse(CAPTIVE_PORTAL_URL))

        ConnectionFailureCause.WRONG_CLOCK -> Intent(Settings.ACTION_DATE_SETTINGS)

        ConnectionFailureCause.SERVER,
        ConnectionFailureCause.UNCONFIRMED,
        ConnectionFailureCause.SLOW_NETWORK,
        -> return
    }
    val fallbacks = listOfNotNull(
        Intent(Settings.ACTION_WIFI_SETTINGS).takeIf { cause == ConnectionFailureCause.OFFLINE },
        Intent(Settings.ACTION_SETTINGS),
    )
    startFirstAvailableActivity(fix, *fallbacks.toTypedArray())
}
