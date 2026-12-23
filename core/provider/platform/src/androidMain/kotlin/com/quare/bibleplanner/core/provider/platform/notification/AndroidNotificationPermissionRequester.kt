package com.quare.bibleplanner.core.provider.platform.notification

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.quare.bibleplanner.core.provider.platform.CurrentActivityProvider
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class AndroidNotificationPermissionRequester(
    private val activityProvider: CurrentActivityProvider,
    private val permissionDecision: AndroidNotificationPermissionDecision,
) : NotificationPermissionRequester {
    override suspend fun canPrompt(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        val activity = activityProvider.activity ?: return false
        return ContextCompat.checkSelfPermission(
            activity,
            Manifest.permission.POST_NOTIFICATIONS,
        ) != PackageManager.PERMISSION_GRANTED
    }

    override suspend fun request(): NotificationPermissionPromptResult = withContext(Dispatchers.Main) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return@withContext NotificationPermissionPromptResult.DENIED
        }
        val activity = activityProvider.activity as? ComponentActivity
            ?: return@withContext NotificationPermissionPromptResult.DENIED
        val wasRefusedBefore = activity.isRationaleShown()
        val permissionResult = CompletableDeferred<Boolean>()
        val launcher = activity.activityResultRegistry.register(
            key = LAUNCHER_KEY,
            contract = ActivityResultContracts.RequestPermission(),
            callback = permissionResult::complete,
        )
        val isGranted = try {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            permissionResult.await()
        } finally {
            launcher.unregister()
        }
        val result = when {
            isGranted -> NotificationPermissionPromptResult.GRANTED
            activity.isRationaleShown() -> NotificationPermissionPromptResult.DENIED
            else -> NotificationPermissionPromptResult.PERMANENTLY_DENIED
        }
        // Why: a first prompt closed without an answer ends like one refused for good, but Android still shows it again.
        val isDecided = isGranted ||
            (wasRefusedBefore && result == NotificationPermissionPromptResult.PERMANENTLY_DENIED)
        if (isDecided) withContext(Dispatchers.IO) { permissionDecision.keep() }
        result
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun Activity.isRationaleShown(): Boolean =
        shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)

    private companion object {
        const val LAUNCHER_KEY = "notification_permission_request"
    }
}
