package com.quare.bibleplanner.core.devices.data

import android.os.Build
import com.quare.bibleplanner.core.devices.domain.model.DeviceFormFactor
import com.quare.bibleplanner.core.utils.isRunningOnWatch

internal actual class DeviceInfoProvider actual constructor() {
    actual val deviceName: String
        get() = Build.MODEL?.takeIf { it.isNotBlank() }
            ?: Build.MANUFACTURER?.takeIf { it.isNotBlank() }
            ?: FALLBACK_NAME

    actual val platform: String
        get() = if (isRunningOnWatch) PLATFORM_WEAR_OS else PLATFORM_ANDROID

    actual val formFactor: DeviceFormFactor
        get() = if (isRunningOnWatch) DeviceFormFactor.WATCH else DeviceFormFactor.PHONE

    private companion object {
        const val PLATFORM_ANDROID = "android"
        const val PLATFORM_WEAR_OS = "wearos"
        const val FALLBACK_NAME = "Android"
    }
}
