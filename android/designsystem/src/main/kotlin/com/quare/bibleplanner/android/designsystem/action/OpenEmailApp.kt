package com.quare.bibleplanner.android.designsystem.action

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

// Why: false tells the screen to offer the address, since a tap that opens nothing looks broken.
fun Context.openEmailApp(mailto: String): Boolean = try {
    startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse(mailto)))
    true
} catch (_: ActivityNotFoundException) {
    false
} catch (_: SecurityException) {
    // Why: a work profile policy or a non-exported mail activity can refuse the launch, like no email app.
    false
}
