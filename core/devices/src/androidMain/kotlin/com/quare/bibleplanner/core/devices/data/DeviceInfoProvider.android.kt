package com.quare.bibleplanner.core.devices.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.quare.bibleplanner.core.devices.domain.model.DeviceFormFactor
import com.quare.bibleplanner.core.utils.isRunningOnWatch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

internal actual class DeviceInfoProvider actual constructor() : KoinComponent {
    private val context: Context by inject()

    actual val deviceName: String
        get() = Build.MODEL?.takeIf { it.isNotBlank() }
            ?: Build.MANUFACTURER?.takeIf { it.isNotBlank() }
            ?: FALLBACK_NAME

    actual val platform: String
        get() = if (isRunningOnWatch) PLATFORM_WEAR_OS else PLATFORM_ANDROID

    actual val formFactor: DeviceFormFactor
        get() = when {
            isRunningOnWatch -> DeviceFormFactor.WATCH
            isTablet() -> DeviceFormFactor.TABLET
            else -> DeviceFormFactor.PHONE
        }

    // Why: an open foldable is as large as a tablet, but it is somebody's phone, with a watch of its own.
    private fun isTablet(): Boolean = context.resources.configuration.smallestScreenWidthDp >= TABLET_MIN_WIDTH_DP &&
        !context.packageManager.hasSystemFeature(PackageManager.FEATURE_SENSOR_HINGE_ANGLE)

    private companion object {
        const val TABLET_MIN_WIDTH_DP = 600
        const val PLATFORM_ANDROID = "android"
        const val PLATFORM_WEAR_OS = "wearos"
        const val FALLBACK_NAME = "Android"
    }
}
